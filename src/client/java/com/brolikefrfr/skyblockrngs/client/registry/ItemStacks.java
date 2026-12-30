package com.brolikefrfr.skyblockrngs.client.registry;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Builds items that look the way they do in SkyBlock, and reads SkyBlock IDs from real items.
 *
 * <p>Hypixel's own resource pack is used when it is loaded. Otherwise heads use their real texture from
 * Mojang's texture server, and the remaining items use the vanilla item that SkyBlock is based on.
 */
public final class ItemStacks {
	private record Cached(ItemStack stack, boolean pack) {
	}

	private static final String TEXTURE_URL = "http://textures.minecraft.net/texture/";
	private static final Map<String, Cached> CACHE = new HashMap<>();

	private ItemStacks() {
	}

	/** A shared stack for {@code item}. It must not be changed. */
	public static ItemStack of(RngItem item) {
		boolean pack = item.packModel() != null && modelLoaded(Identifier.parse(item.packModel()));
		Cached cached = CACHE.get(item.id());

		if (cached == null || cached.pack != pack) {
			cached = new Cached(create(item, pack), pack);
			CACHE.put(item.id(), cached);
		}

		return cached.stack;
	}

	/** Used for drops that are not in the list and were not found in the inventory. A star means that nothing is known about the name. */
	public static ItemStack named(String name) {
		RngItem look = Looks.find(name);
		return look != null ? of(look) : new ItemStack(Items.NETHER_STAR);
	}

	public static boolean modelLoaded(Identifier model) {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft != null && !(minecraft.getModelManager().getItemModel(model) instanceof MissingItemModel);
	}

	static ItemStack create(RngItem item, boolean pack) {
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item.model())));
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(item.name()));

		if (item.skin() != null) {
			stack.set(DataComponents.PROFILE, profile(item.skin()));
		}

		if (item.leather() >= 0) {
			stack.set(DataComponents.DYED_COLOR, new DyedItemColor(item.leather()));
		}

		if (item.glint()) {
			stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}

		if (pack) {
			stack.set(DataComponents.ITEM_MODEL, Identifier.parse(item.packModel()));
		}

		return stack;
	}

	private static ResolvableProfile profile(String hash) {
		String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + TEXTURE_URL + hash + "\"}}}";
		String value = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
		PropertyMap properties = new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", value)));
		return ResolvableProfile.createResolved(new GameProfile(UUID.nameUUIDFromBytes(hash.getBytes(StandardCharsets.UTF_8)), "SkyblockRNGs", properties));
	}

	/** Loads the head texture of {@code stack}. @return whether it is ready to be shown */
	public static boolean prepare(ItemStack stack) {
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		return profile == null || Minecraft.getInstance().playerSkinRenderCache().lookup(profile).isDone();
	}

	/** The registry-style SkyBlock ID of a real item, or null when it is not a SkyBlock item. */
	public static String skyblockId(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);

		if (data == null || data.isEmpty()) {
			return null;
		}

		CompoundTag tag = data.copyTag();
		return skyblockId(tag.getCompound("ExtraAttributes").orElse(tag));
	}

	/** Whether the rarity of a real item was raised with a Recombobulator 3000. */
	public static boolean recombobulated(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);

		if (data == null) {
			return false;
		}

		CompoundTag tag = data.copyTag();
		return tag.getCompound("ExtraAttributes").orElse(tag).getIntOr("rarity_upgrades", 0) > 0;
	}

	static String skyblockId(CompoundTag tag) {
		String id = tag.getString("id").orElse("");

		return switch (id) {
			case "" -> null;
			case "ENCHANTED_BOOK" -> single(tag.getCompoundOrEmpty("enchantments"), "");
			case "RUNE", "UNIQUE_RUNE" -> single(tag.getCompoundOrEmpty("runes"), "_RUNE");
			case "PET" -> petId(tag.getString("petInfo").orElse(""));
			default -> id;
		};
	}

	/** Books with several enchantments are combined books, never drops. */
	private static String single(CompoundTag levels, String suffix) {
		if (levels.keySet().size() != 1) {
			return null;
		}

		String key = levels.keySet().iterator().next();
		return key.toUpperCase(Locale.ROOT) + suffix + ";" + levels.getIntOr(key, 0);
	}

	private static String petId(String info) {
		try {
			JsonObject json = JsonParser.parseString(info).getAsJsonObject();
			return json.get("type").getAsString() + ";" + Tier.valueOf(json.get("tier").getAsString()).ordinal();
		} catch (RuntimeException e) {
			return null;
		}
	}
}
