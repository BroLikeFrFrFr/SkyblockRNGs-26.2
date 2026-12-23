package com.brolikefrfr.skyblockrngs.client.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.google.gson.JsonParser;

class PricesTest {
	@Test
	void formats() {
		assertEquals("950", Prices.format(950, false));
		assertEquals("1.23k", Prices.format(1234, false));
		assertEquals("1M", Prices.format(999_999, false));
		assertEquals("92.5M", Prices.format(92_500_000, false));
		assertEquals("850M", Prices.format(850_000_000, false));
		assertEquals("1.2B", Prices.format(1_200_000_000, false));
		assertEquals("1,234,567", Prices.format(1_234_567, true));
		assertEquals("15M", OptionRow.coins(15_000_000));
		assertEquals("1234567", OptionRow.coins(1_234_567));
		assertEquals(20_000_000, OptionRow.amount("20m"));
		assertEquals(1_500_000_000, OptionRow.amount("1.5B"));
		assertEquals(1_250_000, OptionRow.amount("1,250,000"));
	}

	@Test
	void usesTheKeysOfThePriceLists() {
		assertEquals("ENCHANTMENT_ULTIMATE_CHIMERA_1", Prices.bazaarKey(Registry.find("chimera")));
		assertEquals("ENCHANTED_BOOK-ULTIMATE_CHIMERA-1", Prices.auctionKey(Registry.find("chimera")));
		assertEquals("PET-SCATHA-COMMON", Prices.auctionKey(Registry.find("common_scatha")));
		assertEquals("RUNE-COUTURE-1", Prices.auctionKey(Registry.find("couture_rune")));
		assertEquals("WARDEN_HEART", Prices.auctionKey(Registry.find("warden_heart")));
	}

	@Test
	void readsLists(@TempDir Path folder) {
		Config config = new Config(folder);
		config.load();
		Config.use(config);
		Prices prices = new Prices();
		prices.readLowestBin(JsonParser.parseString("{\"WARDEN_HEART\":90000000,\"BAD\":\"x\"}").getAsJsonObject());
		prices.readBazaar(JsonParser.parseString(
				"{\"products\":{\"ENCHANTMENT_ULTIMATE_CHIMERA_1\":{\"quick_status\":{\"buyPrice\":100,\"sellPrice\":80}}}}").getAsJsonObject());
		config.settings.set(Settings.PRICES, false);
		assertNull(prices.price(Registry.find("warden_heart")));
		config.settings.set(Settings.PRICES, true);
		assertEquals(90_000_000, prices.price(Registry.find("warden_heart")));
		assertEquals(100, prices.price(Registry.find("chimera")));
		config.settings.set(Settings.PRICE_METHOD, "Bazaar instant sell");
		assertEquals(80, prices.price(Registry.find("chimera")));
		assertNull(prices.price(Registry.find("warden_heart")));
		config.settings.set(Settings.PRICE_METHOD, "Median");
		assertEquals(90_000_000, prices.price(Registry.find("warden_heart")));
		config.settings.unset(Settings.PRICE_METHOD);
		prices.readSold(JsonParser.parseString("{\"WARDEN_HEART\":50000000}").getAsJsonObject());
		assertEquals(55_000_000, prices.price(Registry.find("warden_heart")), 1, "an overpriced listing");
	}

	@Test
	void smartPricesIgnoreSillyListings() {
		assertEquals(110, Prices.smart(900d, 100d), 0.001);
		assertEquals(80, Prices.smart(1d, 100d), 0.001);
		assertEquals(95, Prices.smart(95d, 100d), 0.001);
		assertEquals(7, Prices.smart(7d, null));
		assertEquals(7, Prices.smart(null, 7d));
		assertNull(Prices.smart(null, null));
	}

	@Test
	void knowsTheUsualValueWithoutLivePrices(@TempDir Path folder) {
		Config config = new Config(folder);
		config.load();
		Config.use(config);
		assertNull(new Prices().price(Registry.find("celeste_dye")));
		assertTrue(new Prices().worth(Registry.find("celeste_dye")) > 100_000_000);
	}
}
