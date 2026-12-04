package com.mobtrading.trade;

import java.util.List;
import net.minecraft.world.item.Item;

/** A payment line: any of {@code options} (summed together) in the given count. */
public record Cost(List<Item> options, int count) {}
