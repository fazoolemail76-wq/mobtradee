package com.mobtrading.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mobtrading.MobTradingMod;
import com.mobtrading.trade.TradeDef;
import com.mobtrading.trade.Trades;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Server-owner configuration: config/mobtrading.json */
public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance = new ModConfig();

	public boolean soundEnabled = true;
	public boolean particlesEnabled = true;
	/** When false every trade is unlimited. */
	public boolean limitedStockEnabled = true;
	/** Game ticks between stock refreshes (24000 = one in-game day, minimum 200). */
	public int stockRefreshTicks = 24000;
	/** Multiplies every payment amount (minimum payment is 1). */
	public double priceMultiplier = 1.0;
	public Map<String, Boolean> enabledMobs = new LinkedHashMap<>();
	public Map<String, Double> mobPriceMultipliers = new LinkedHashMap<>();
	/** Key "mob:tradeIndex" -> stock per player per refresh. 0 = unlimited. */
	public Map<String, Integer> stockLimits = new LinkedHashMap<>();

	public static ModConfig get() {
		return instance;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("mobtrading.json");
		ModConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				loaded = GSON.fromJson(reader, ModConfig.class);
			} catch (Exception e) {
				MobTradingMod.LOGGER.error("Could not read {}, using defaults.", path, e);
			}
		}
		instance = loaded != null ? loaded : new ModConfig();
		instance.fillDefaults();
		try (Writer writer = Files.newBufferedWriter(path)) {
			GSON.toJson(instance, writer);
		} catch (IOException e) {
			MobTradingMod.LOGGER.error("Could not write {}", path, e);
		}
	}

	private void fillDefaults() {
		if (enabledMobs == null) enabledMobs = new LinkedHashMap<>();
		if (mobPriceMultipliers == null) mobPriceMultipliers = new LinkedHashMap<>();
		if (stockLimits == null) stockLimits = new LinkedHashMap<>();
		if (stockRefreshTicks < 200) stockRefreshTicks = 200;
		if (priceMultiplier <= 0) priceMultiplier = 1.0;
		for (String mob : Trades.mobIds()) {
			enabledMobs.putIfAbsent(mob, true);
			mobPriceMultipliers.putIfAbsent(mob, 1.0);
			List<TradeDef> trades = Trades.get(mob);
			for (int i = 0; i < trades.size(); i++) {
				stockLimits.putIfAbsent(stockKey(mob, i), trades.get(i).defaultStock());
			}
		}
	}

	public static String stockKey(String mob, int index) {
		return mob + ":" + index;
	}

	public boolean isEnabled(String mob) {
		return enabledMobs.getOrDefault(mob, true);
	}

	/** Effective payment count after the configured multipliers. */
	public int price(String mob, int base) {
		double mult = priceMultiplier * mobPriceMultipliers.getOrDefault(mob, 1.0);
		return Math.max(1, Math.min(512, (int) Math.round(base * mult)));
	}

	/** Stock limit per player per refresh; 0 means unlimited. */
	public int stockLimit(String mob, int index) {
		if (!limitedStockEnabled) return 0;
		return Math.max(0, stockLimits.getOrDefault(stockKey(mob, index), 0));
	}
}
