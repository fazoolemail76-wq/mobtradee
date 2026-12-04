package com.mobtrading.trade;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** defaultStock: 0 = unlimited, otherwise trades per player per refresh when limited stock is on. */
public record TradeDef(List<Cost> costs, ItemStack output, Special special, int defaultStock) {}
