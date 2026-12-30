package com.brolikefrfr.skyblockrngs.client.pricing;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Tier;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Prices from three public lists. The requests hold no player data, the player can turn them off, and all work
 * happens away from the game's threads.
 */
public final class Prices {
	public static final Prices INSTANCE = new Prices();
	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
	private static final String LOWEST_BIN = "https://lb.tricked.pro/lowestbins";
	/** What items really sold for lately, by the same IDs as the item list. */
	private static final String SOLD = "https://sky.coflnet.com/api/prices/neu";
	private static final int SAMPLES = 48;

	private record Bazaar(double sellOffer, double instantSell) {
	}

	private final Map<String, Double> lowestBin = new ConcurrentHashMap<>();
	private final Map<String, Bazaar> bazaar = new ConcurrentHashMap<>();
	private final Map<String, Double> sold = new ConcurrentHashMap<>();
	private Map<String, Double> bundled;
	private final Map<String, Deque<Double>> samples = new ConcurrentHashMap<>();
	private HttpClient client;
	private long lastRequest;
	private volatile String status = "Prices are off.";

	/** Starts a refresh when prices are on and older than the chosen time. Returns immediately. */
	public void tick(long now) {
		Values settings = Config.get().settings;

		if (!settings.on(Settings.PRICES) || lastRequest != 0 && now - lastRequest < settings.integer(Settings.PRICE_REFRESH) * 60_000L) {
			return;
		}

		lastRequest = now;
		status = "Loading prices...";

		if (client == null) {
			client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
		}

		download(BAZAAR, this::readBazaar);
		download(LOWEST_BIN, this::readLowestBin);
		download(SOLD, this::readSold);
	}

	private void download(String url, Consumer<JsonObject> reader) {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build();
		client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
			if (response.statusCode() != 200) {
				throw new IllegalStateException("status " + response.statusCode());
			}

			reader.accept(JsonParser.parseString(response.body()).getAsJsonObject());
			status = lowestBin.size() + " lowest BIN, " + sold.size() + " recent sale and " + bazaar.size() + " Bazaar prices loaded.";
		}).exceptionally(error -> {
			SkyblockRNGs.LOGGER.warn("Could not load prices from {}: {}", URI.create(url).getHost(), error.getMessage());
			status = "Some prices could not be loaded. The last known ones are used.";
			return null;
		});
	}

	void readLowestBin(JsonObject json) {
		json.entrySet().forEach(e -> {
			if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
				lowestBin.put(e.getKey(), e.getValue().getAsDouble());
				sample(e.getKey(), e.getValue().getAsDouble());
			}
		});
	}

	void readSold(JsonObject json) {
		json.entrySet().forEach(e -> {
			if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber() && e.getValue().getAsDouble() > 0) {
				sold.put(e.getKey(), e.getValue().getAsDouble());
			}
		});
	}

	void readBazaar(JsonObject json) {
		json.getAsJsonObject("products").entrySet().forEach(e -> {
			JsonObject quick = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
			double sellOffer = quick.get("buyPrice").getAsDouble();
			double instantSell = quick.get("sellPrice").getAsDouble();

			if (sellOffer > 0 || instantSell > 0) {
				bazaar.put(e.getKey(), new Bazaar(sellOffer, instantSell));
				sample(e.getKey(), sellOffer);
			}
		});
	}

	private void sample(String key, double price) {
		Deque<Double> list = samples.computeIfAbsent(key, k -> new ArrayDeque<>());

		synchronized (list) {
			list.addLast(price);

			if (list.size() > SAMPLES) {
				list.removeFirst();
			}
		}
	}

	public String status() {
		return Config.get().settings.on(Settings.PRICES) ? status : "Prices are off.";
	}

	/** Value of the whole drop, or null when it is not known. */
	public Double total(Drop drop) {
		Double each = drop.item() == null ? null : price(drop.item());
		return each == null ? null : each * drop.quantity();
	}

	/** Like {@link #total}, but always knows the usual value of listed items. Only used to tell cheap drops apart. */
	public Double worth(Drop drop) {
		Double each = drop.item() == null ? null : worth(drop.item());
		return each == null ? null : each * drop.quantity();
	}

	public Double worth(RngItem item) {
		Double live = price(item);
		return live != null ? live : bundled().get(item.skyblockId());
	}

	/** Prices from the day this version was made, for the time before live prices are loaded. */
	private synchronized Map<String, Double> bundled() {
		if (bundled == null) {
			bundled = new ConcurrentHashMap<>();

			try (InputStream in = Prices.class.getResourceAsStream("/assets/skyblockrngs/prices.json")) {
				JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
						.forEach(e -> bundled.put(e.getKey(), e.getValue().getAsDouble()));
			} catch (IOException | RuntimeException e) {
				SkyblockRNGs.LOGGER.warn("Could not read the bundled prices", e);
			}
		}

		return bundled;
	}

	/** Price of one item, or null when prices are off or it is not known. */
	public Double price(RngItem item) {
		Values settings = Config.get().settings;

		if (!settings.on(Settings.PRICES)) {
			return null;
		}

		Bazaar onBazaar = bazaar.get(bazaarKey(item));
		String auctionKey = auctionKey(item);
		Double bin = lowestBin.get(auctionKey);
		return switch (settings.str(Settings.PRICE_METHOD)) {
			case "Recent sales" -> sold.get(item.skyblockId());
			case "Lowest BIN" -> bin;
			case "Bazaar sell offer" -> onBazaar == null ? null : onBazaar.sellOffer;
			case "Bazaar instant sell" -> onBazaar == null ? null : onBazaar.instantSell;
			case "Average", "Median" -> summary(onBazaar != null ? bazaarKey(item) : auctionKey, settings.str(Settings.PRICE_METHOD).equals("Median"));
			default -> onBazaar != null ? (Double) market(onBazaar) : smart(bin, sold.get(item.skyblockId()));
		};
	}

	/** What one item costs to buy right now, by its SkyBlock ID, or null when prices are off or it is not known. */
	public Double price(String id) {
		if (!Config.get().settings.on(Settings.PRICES)) {
			return null;
		}

		Bazaar onBazaar = bazaar.get(id);
		return onBazaar != null ? (Double) market(onBazaar) : smart(lowestBin.get(id), sold.get(id));
	}

	/** Whether an item is traded on the Bazaar. Without the list of it, everything may be. */
	public boolean onBazaar(String id) {
		return bazaar.isEmpty() || bazaar.containsKey(id);
	}

	/** A sell offer, but never far above what buyers pay right now: a few silly offers can make up the whole list. */
	private static double market(Bazaar b) {
		return b.sellOffer > 0 && b.instantSell > 0 ? Math.min(b.sellOffer, b.instantSell * 1.25) : Math.max(b.sellOffer, b.instantSell);
	}

	/**
	 * The lowest BIN follows the market quickly, but one person decides it. It is kept close to what the item really
	 * sold for: at most a tenth above and a fifth below.
	 */
	static Double smart(Double bin, Double sold) {
		return bin == null || sold == null ? bin == null ? sold : bin : (Double) Math.max(sold * 0.8, Math.min(sold * 1.1, bin));
	}

	private Double summary(String key, boolean median) {
		Deque<Double> list = samples.get(key);

		if (list == null) {
			return null;
		}

		synchronized (list) {
			double[] sorted = list.stream().mapToDouble(Double::doubleValue).sorted().toArray();
			return median ? sorted[sorted.length / 2] : java.util.Arrays.stream(sorted).average().orElse(0);
		}
	}

	static String bazaarKey(RngItem item) {
		return item.kind() == RngItem.Kind.BOOK ? "ENCHANTMENT_" + item.skyblockId().replace(';', '_') : item.skyblockId();
	}

	static String auctionKey(RngItem item) {
		String[] parts = item.skyblockId().split(";");
		return switch (item.kind()) {
			case BOOK -> "ENCHANTED_BOOK-" + parts[0] + "-" + parts[1];
			case PET -> "PET-" + parts[0] + "-" + Tier.values()[Integer.parseInt(parts[1])];
			case RUNE -> "RUNE-" + parts[0].replaceFirst("_RUNE$", "") + "-" + parts[1];
			default -> item.skyblockId();
		};
	}

	/** 1,234,567 or 1.23M. */
	public static String format(double coins, boolean full) {
		double value = Math.abs(coins);

		if (full || value < 1000) {
			return String.format(Locale.ROOT, "%,.0f", coins);
		}

		String[] units = {"k", "M", "B", "T"};
		int unit = -1;

		while (value >= 999.5 && unit < units.length - 1) {
			value /= 1000;
			unit++;
		}

		String text = String.format(Locale.ROOT, value >= 100 ? "%.0f" : value >= 10 ? "%.1f" : "%.2f", value);
		return (coins < 0 ? "-" : "") + (text.contains(".") ? text.replaceFirst("\\.?0+$", "") : text) + units[unit];
	}
}
