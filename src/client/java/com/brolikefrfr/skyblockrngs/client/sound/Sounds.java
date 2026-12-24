package com.brolikefrfr.skyblockrngs.client.sound;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;

import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Plays game sounds and the player's own .ogg files. */
public final class Sounds {
	public static final String CUSTOM = "custom:";
	private static final long MAX_SIZE = 10 * 1024 * 1024;
	/** Short list offered first in the menu; every other game sound can be typed or searched. */
	public static final List<String> SUGGESTED = List.of("minecraft:ui.toast.challenge_complete", "minecraft:item.totem.use", "minecraft:entity.player.levelup",
			"minecraft:entity.experience_orb.pickup", "minecraft:entity.firework_rocket.large_blast", "minecraft:entity.firework_rocket.twinkle",
			"minecraft:block.amethyst_block.chime", "minecraft:block.beacon.activate", "minecraft:block.note_block.pling", "minecraft:block.note_block.bell",
			"minecraft:block.note_block.chime", "minecraft:entity.ender_dragon.growl", "minecraft:block.enchantment_table.use", "minecraft:block.bell.use",
			"minecraft:entity.wither.spawn", "minecraft:item.trident.thunder");
	private static List<String> custom;

	private Sounds() {
	}

	/** Valid custom sounds, as "custom:name.ogg". */
	public static List<String> custom() {
		if (custom == null) {
			refresh();
		}

		return custom;
	}

	/** Reads the sounds folder again. */
	public static void refresh() {
		Path folder = folder();

		if (!Files.isDirectory(folder)) {
			custom = List.of();
			return;
		}

		try (Stream<Path> files = Files.list(folder)) {
			custom = files.filter(Sounds::usable).map(p -> CUSTOM + p.getFileName()).sorted().toList();
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.warn("Could not list custom sounds", e);
			custom = List.of();
		}
	}

	private static Path folder() {
		return Config.get().folder.resolve("sounds");
	}

	private static boolean usable(Path file) {
		if (!file.getFileName().toString().matches("[\\w .-]+\\.ogg") || !Files.isRegularFile(file)) {
			return false;
		}

		try {
			if (Files.size(file) > MAX_SIZE) {
				throw new IOException("larger than 10 MB");
			}

			open(file).close();
			return true;
		} catch (IOException | RuntimeException e) {
			SkyblockRNGs.LOGGER.warn("{} is not a usable Ogg Vorbis sound: {}", file.getFileName(), e.getMessage());
			return false;
		}
	}

	private static JOrbisAudioStream open(Path file) throws IOException {
		InputStream in = new BufferedInputStream(Files.newInputStream(file));

		try {
			return new JOrbisAudioStream(in);
		} catch (IOException | RuntimeException e) {
			in.close();
			throw e;
		}
	}

	public static boolean exists(String id) {
		if (id.startsWith(CUSTOM)) {
			return custom().contains(id);
		}

		Identifier sound = Identifier.tryParse(id);
		return sound != null && BuiltInRegistries.SOUND_EVENT.containsKey(sound);
	}

	/** Plays the sound of a style. Missing sounds stay silent. */
	public static void play(Values style) {
		RandomSource random = RandomSource.create();
		float variation = style.num(StyleOptions.SOUND_VARIATION);
		float pitch = Math.max(0.5f, Math.min(2, style.num(StyleOptions.SOUND_PITCH) + (random.nextFloat() * 2 - 1) * variation));
		play(style.str(StyleOptions.SOUND_ID), style.num(StyleOptions.SOUND_VOLUME), pitch);
	}

	/** @return whether the sound exists */
	public static boolean play(String id, float volume, float pitch) {
		float loudness = volume * Config.get().settings.num(Settings.MASTER_VOLUME);

		if (!exists(id)) {
			SkyblockRNGs.LOGGER.warn("Unknown sound {}", id);
			return false;
		}

		if (loudness > 0) {
			Minecraft.getInstance().getSoundManager().play(id.startsWith(CUSTOM) ? new CustomSound(folder().resolve(id.substring(CUSTOM.length())), loudness, pitch)
					: new SimpleSoundInstance(Identifier.parse(id), SoundSource.MASTER, loudness, pitch, RandomSource.create(), false, 0,
							SoundInstance.Attenuation.NONE, 0, 0, 0, true));
		}

		return true;
	}

	/** Uses the streamed entry in sounds.json, because the game skips sounds without one. The file replaces its empty audio. */
	private static final class CustomSound extends AbstractSoundInstance implements FabricSoundInstance {
		private final Path file;
		/** What is left above the full volume of the game. */
		private final float boost;

		private CustomSound(Path file, float volume, float pitch) {
			super(Identifier.fromNamespaceAndPath(SkyblockRNGs.MOD_ID, "custom"), SoundSource.MASTER, RandomSource.create());
			this.file = file;
			this.volume = Math.min(1, volume);
			boost = Math.max(1, volume);
			this.pitch = pitch;
			relative = true;
			attenuation = Attenuation.NONE;
		}

		@Override
		public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary library, Identifier id, boolean repeat) {
			return CompletableFuture.supplyAsync(() -> {
				try {
					AudioStream stream = open(file);
					return boost > 1 ? new LouderStream(stream, boost) : stream;
				} catch (IOException e) {
					throw new CompletionException(e);
				}
			});
		}
	}
}
