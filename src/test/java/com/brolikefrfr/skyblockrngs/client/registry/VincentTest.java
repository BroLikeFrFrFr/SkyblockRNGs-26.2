package com.brolikefrfr.skyblockrngs.client.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VincentTest {
	/** What he really picked, recorded on the wiki: year, both doubled dyes in any order, tripled dye. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			489|Matcha|Celadon|Flame
			490|Mocha|Pelt|Brick Red
			491|Cyclamen|Holly|Celadon
			492|Dung|Jade|Carmine
			493|Matcha|Nyanza|Dark Purple
			494|Pelt|Tentacle|Necron
			495|Celeste|Cyclamen|Midnight
			496|Jade|Carmine|Sangria
			497|Nadeshiko|Matcha|Livid
			498|Necron|Wild Strawberry|Dung
			499|Holly|Byzantium|Bone
			500|Pearlescent|Wild Strawberry|Fossil
			501|Matcha|Iceberg|Byzantium
			502|Tentacle|Carmine|Fossil
			503|Nadeshiko|Livid|Celadon
			504|Archfiend|Tentacle|Jade
			505|Nyanza|Livid|Mythological
			506|Emerald|Sangria|Wild Strawberry
			507|Byzantium|Aquamarine|Celadon
			508|Pelt|Sangria|Emerald
			509|Midnight|Dark Purple|Iceberg
			510|Brass|Tentacle|Emerald
			511|Celadon|Livid|Mythological
			512|Pelt|Mocha|Brass
			513|Nyanza|Nadeshiko|Byzantium
			514|Carmine|Frostbitten|Brick Red
			515|Aquamarine|Matcha|Secret
			516|Carmine|Sangria|Treasure
			517|Byzantium|Flame|Bone
			518|Treasure|Periwinkle|Pearlescent
			519|Dark Purple|Flame|Nyanza
			520|Sangria|Necron|Brick Red
			521|Nyanza|Mango|Livid
			522|Necron|Tentacle|Pearlescent
			523|Cyclamen|Bone|Celeste
			524|Wild Strawberry|Archfiend|Mocha
			525|Mythological|Matcha|Livid
			526|Emerald|Pelt|Pearlescent
			527|Livid|Iceberg|Bone
			528|Pearlescent|Necron|Fossil
			529|Bone|Midnight|Flame
			530|Necron|Treasure|Pearlescent
			531|Mango|Mythological|Cyclamen
			532|Treasure|Fossil|Frostbitten
			533|Midnight|Cyclamen|Celadon
			534|Brass|Emerald|Frostbitten
			""")
	void matchesRealYears(int year, String doubled, String alsoDoubled, String tripled) {
		Vincent.Picks picks = Vincent.picks(year);
		assertEquals(Set.of(doubled + " Dye", alsoDoubled + " Dye"), Set.of(picks.doubled().name(), picks.alsoDoubled().name()));
		assertEquals(tripled + " Dye", picks.tripled().name());
	}

	@Test
	void everyYearHasThreeListedDyes() {
		for (int year = Vincent.FIRST_YEAR; year <= Vincent.LAST_YEAR; year++) {
			Vincent.Picks picks = Vincent.picks(year);
			assertNotNull(picks.doubled(), "year " + year);
			assertNotNull(picks.alsoDoubled(), "year " + year);
			assertNotNull(picks.tripled(), "year " + year);
			assertEquals(3, Set.of(picks.doubled(), picks.alsoDoubled(), picks.tripled()).size());
		}
	}

	@Test
	void years() {
		assertEquals(1, Vincent.year(1_560_275_700_000L));
		assertEquals(534, Vincent.year(java.time.Instant.parse("2026-12-26T12:00:00Z").toEpochMilli()));

		for (int year : new int[] {1, 489, 534, 1000, 9999}) {
			assertEquals(year, Vincent.year(Vincent.begins(year)));
			assertEquals(year - 1, Vincent.year(Vincent.begins(year) - 1));
		}
	}
}
