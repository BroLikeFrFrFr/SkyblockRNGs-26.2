package com.brolikefrfr.skyblockrngs.client.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;

class LooksTest {
	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everyLookIsARealItem() {
		List<String> wrong = Looks.all().values().stream().filter(i -> !BuiltInRegistries.ITEM.containsKey(Identifier.parse(i.model())) || i.model().equals("minecraft:air"))
				.map(i -> i.name() + " uses " + i.model()).toList();
		assertTrue(wrong.isEmpty(), () -> wrong.size() + ": " + wrong);
		assertTrue(Looks.all().size() > 4000);
		assertTrue(Looks.all().values().stream().allMatch(i -> i.skin() == null || i.skin().matches("[0-9a-f]{50,64}")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"Primordial Shard", "Revenant Shard", "Sphinx Shards", "Spooky Fragment", "Leech Supreme Fragment", "Fire Protection VI", "Rampart Leggings"})
	void itemsThatAreNotInTheListHaveALook(String name) {
		assertNotNull(Looks.find(name), name);
	}

	@Test
	void shardsLookLikeTheirMob() {
		assertTrue(Looks.all().values().stream().filter(i -> i.name().endsWith(" Shard")).count() > 300);
		assertEquals("minecraft:sunflower", Looks.find("Flora Shard").model());
		assertNull(Looks.find("Something New"));
	}
}
