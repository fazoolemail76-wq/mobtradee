package com.mobtrading;

import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

public final class ModItems {
	private ModItems() {}

	public static final ResourceKey<Item> WAND_KEY = ResourceKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath(MobTradingMod.MOD_ID, "mob_trading_wand"));

	/** Plain item: no durability, no attack damage, stack size 1. */
	public static final Item WAND = Registry.register(BuiltInRegistries.ITEM, WAND_KEY,
			new Item(new Item.Properties()
					.setId(WAND_KEY)
					.stacksTo(1)
					.rarity(Rarity.RARE)
					.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
					.component(DataComponents.LORE, new ItemLore(List.of(
							Component.translatable("item.mobtrading.mob_trading_wand.lore1").withStyle(ChatFormatting.AQUA),
							Component.translatable("item.mobtrading.mob_trading_wand.lore2").withStyle(ChatFormatting.DARK_PURPLE))))));

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(WAND));
	}

	public static boolean holdingWand(Player player) {
		return player.getMainHandItem().is(WAND) || player.getOffhandItem().is(WAND);
	}
}
