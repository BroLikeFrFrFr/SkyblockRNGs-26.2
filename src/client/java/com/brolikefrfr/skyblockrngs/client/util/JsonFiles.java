package com.brolikefrfr.skyblockrngs.client.util;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/** Reads and writes JSON files without ever leaving a half-written one behind. */
public final class JsonFiles {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
	private static final int KEEP_BACKUPS = 5;

	private JsonFiles() {
	}

	/** @return the object, an empty one when the file is missing, or null when it is damaged */
	public static JsonObject read(Path file) {
		if (!Files.exists(file)) {
			return new JsonObject();
		}

		try {
			return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException | JsonParseException | IllegalStateException e) {
			SkyblockRNGs.LOGGER.warn("Could not read {}", file.getFileName(), e);
			return null;
		}
	}

	/** Writes to a temporary file first. Unchanged files are left alone. */
	public static boolean write(Path file, JsonElement json) {
		return write(file, GSON.toJson(json));
	}

	public static boolean write(Path file, String text) {
		Path temp = file.resolveSibling(file.getFileName() + ".tmp");

		try {
			if (Files.exists(file) && Files.readString(file).equals(text)) {
				return true;
			}

			Files.createDirectories(file.getParent());
			Files.writeString(temp, text);

			try {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			}

			return true;
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.error("Could not save {}", file.getFileName(), e);
			return false;
		}
	}

	/** Copies {@code file} into {@code backups}, keeping the newest few. */
	public static void backup(Path file, Path backups) {
		if (!Files.exists(file)) {
			return;
		}

		String name = file.getFileName().toString();

		try {
			Files.createDirectories(backups);
			Files.copy(file, backups.resolve(name + "." + STAMP.format(LocalDateTime.now())), StandardCopyOption.REPLACE_EXISTING);

			try (Stream<Path> files = Files.list(backups)) {
				List<Path> old = files.filter(p -> p.getFileName().toString().startsWith(name + ".")).sorted().toList();

				for (int i = 0; i < old.size() - KEEP_BACKUPS; i++) {
					Files.delete(old.get(i));
				}
			}
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.warn("Could not back up {}", name, e);
		}
	}
}
