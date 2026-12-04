package com.mobtrading.trade;

import static net.minecraft.world.item.Items.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** The complete catalogue: 20 mobs x 2 trades. Keys are entity type paths (e.g. "cow"). */
public final class Trades {
	private Trades() {}

	public static final List<Item> WOOLS = List.of(WHITE_WOOL, ORANGE_WOOL, MAGENTA_WOOL, LIGHT_BLUE_WOOL,
			YELLOW_WOOL, LIME_WOOL, PINK_WOOL, GRAY_WOOL, LIGHT_GRAY_WOOL, CYAN_WOOL, PURPLE_WOOL, BLUE_WOOL,
			BROWN_WOOL, GREEN_WOOL, RED_WOOL, BLACK_WOOL);
	public static final List<Item> CARPETS = List.of(WHITE_CARPET, ORANGE_CARPET, MAGENTA_CARPET, LIGHT_BLUE_CARPET,
			YELLOW_CARPET, LIME_CARPET, PINK_CARPET, GRAY_CARPET, LIGHT_GRAY_CARPET, CYAN_CARPET, PURPLE_CARPET,
			BLUE_CARPET, BROWN_CARPET, GREEN_CARPET, RED_CARPET, BLACK_CARPET);
	public static final List<Item> FLOWERS = List.of(DANDELION, POPPY, BLUE_ORCHID, ALLIUM, AZURE_BLUET, RED_TULIP,
			ORANGE_TULIP, WHITE_TULIP, PINK_TULIP, OXEYE_DAISY, CORNFLOWER, LILY_OF_THE_VALLEY);

	private static final Map<String, List<TradeDef>> CATALOGUE = new LinkedHashMap<>();

	private static Cost c(Item item, int n) {
		return new Cost(List.of(item), n);
	}

	private static ItemStack s(Item item, int n) {
		return new ItemStack(item, n);
	}

	private static TradeDef t(ItemStack out, int stock, Cost... costs) {
		return new TradeDef(List.of(costs), out, Special.NONE, stock);
	}

	private static void add(String mob, TradeDef a, TradeDef b) {
		CATALOGUE.put(mob, List.of(a, b));
	}

	public static void init() {
		if (!CATALOGUE.isEmpty()) return;

		// ---- Passive ----
		add("cow",
				t(s(LEATHER, 1), 0, c(WHEAT, 2)),
				t(s(MILK_BUCKET, 1), 0, c(BUCKET, 1)));
		add("pig",
				t(s(COOKED_PORKCHOP, 1), 0, c(CARROT, 2)),
				t(s(COOKED_PORKCHOP, 1), 0, c(POTATO, 2)));
		add("sheep",
				new TradeDef(List.of(c(WHEAT, 1)), s(WHITE_WOOL, 1), Special.RANDOM_WOOL, 0),
				new TradeDef(List.of(new Cost(WOOLS, 2)), s(WHITE_CARPET, 1), Special.WOOL_TO_CARPET, 0));
		add("chicken",
				t(s(EGG, 1), 0, c(WHEAT_SEEDS, 2)),
				t(s(FEATHER, 1), 0, c(WHEAT_SEEDS, 3)));
		add("rabbit",
				t(s(RABBIT_HIDE, 1), 0, c(CARROT, 2)),
				t(s(RABBIT_FOOT, 1), 8, c(CARROT, 8)));
		add("horse",
				t(s(LEATHER, 1), 0, c(WHEAT, 4)),
				t(s(SADDLE, 1), 4, c(GOLDEN_CARROT, 1)));
		add("bee",
				t(s(HONEYCOMB, 1), 0, new Cost(FLOWERS, 2)),
				t(s(HONEY_BOTTLE, 1), 0, c(GLASS_BOTTLE, 1), new Cost(FLOWERS, 3)));
		add("wolf",
				t(s(ARROW, 2), 0, c(BONE, 1)),
				t(s(LEATHER, 1), 0, c(COOKED_BEEF, 2)));

		// ---- Neutral ----
		add("enderman",
				t(s(OBSIDIAN, 2), 0, c(ENDER_PEARL, 1)),
				t(s(CRYING_OBSIDIAN, 1), 6, c(ENDER_PEARL, 2)));
		add("piglin",
				t(s(GRAVEL, 4), 0, c(GOLD_INGOT, 1)),
				t(s(CRYING_OBSIDIAN, 1), 6, c(GOLD_INGOT, 2)));

		// ---- Hostile ----
		add("creeper",
				t(s(TNT, 1), 16, c(GUNPOWDER, 4), c(SAND, 4)),
				t(s(FIREWORK_ROCKET, 1), 0, c(GUNPOWDER, 2), c(PAPER, 1)));
		add("zombie",
				t(s(EMERALD, 1), 8, c(ROTTEN_FLESH, 8)),
				t(s(IRON_INGOT, 1), 0, c(ROTTEN_FLESH, 4)));
		add("skeleton",
				t(s(ARROW, 4), 0, c(BONE, 2)),
				t(s(BOW, 1), 8, c(BONE, 8)));
		add("spider",
				t(s(LEAD, 1), 0, c(STRING, 3)),
				t(s(COBWEB, 1), 0, c(STRING, 4)));
		add("slime",
				t(s(SLIME_BLOCK, 1), 16, c(SLIME_BALL, 9)),
				t(s(MAGMA_CREAM, 1), 0, c(SLIME_BALL, 2), c(BLAZE_POWDER, 1)));
		add("witch",
				t(s(GLOWSTONE_DUST, 1), 0, c(REDSTONE, 2)),
				t(PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS), 10, c(GLASS_BOTTLE, 1), c(SUGAR, 4)));
		add("blaze",
				t(s(BLAZE_POWDER, 2), 0, c(BLAZE_ROD, 1)),
				t(s(MAGMA_CREAM, 1), 16, c(BLAZE_ROD, 2), c(SLIME_BALL, 1)));
		add("ghast",
				t(s(GOLD_INGOT, 2), 8, c(GHAST_TEAR, 1)),
				t(s(ENDER_PEARL, 1), 4, c(GHAST_TEAR, 2)));
		add("phantom",
				t(s(LEATHER, 1), 0, c(PHANTOM_MEMBRANE, 2)),
				t(PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING), 6, c(PHANTOM_MEMBRANE, 4)));
		add("drowned",
				t(s(PRISMARINE_SHARD, 4), 0, c(COPPER_INGOT, 2)),
				t(s(NAUTILUS_SHELL, 1), 4, c(COPPER_INGOT, 4)));
	}

	public static List<TradeDef> get(String mob) {
		return CATALOGUE.getOrDefault(mob, List.of());
	}

	public static boolean has(String mob) {
		return CATALOGUE.containsKey(mob);
	}

	public static Set<String> mobIds() {
		return CATALOGUE.keySet();
	}

	public static int mobCount() {
		return CATALOGUE.size();
	}

	public static int tradeCount() {
		return CATALOGUE.values().stream().mapToInt(List::size).sum();
	}
}
