package com.mobtrading.trade;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** What the client is told about a trade (prices already scaled by the server config). */
public record TradeView(List<Cost> costs, ItemStack output, int special) {}
