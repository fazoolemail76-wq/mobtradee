package com.mobtrading.net;

import com.mobtrading.MobTradingMod;
import com.mobtrading.trade.Cost;
import com.mobtrading.trade.TradeView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Server -> client: open the trading screen. stocks: -1 = unlimited, otherwise remaining. */
public record OpenPayload(int entityId, String mobId, List<TradeView> trades, List<Integer> stocks)
		implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenPayload> TYPE = new CustomPacketPayload.Type<>(
			Identifier.fromNamespaceAndPath(MobTradingMod.MOD_ID, "open"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC =
			CustomPacketPayload.codec(OpenPayload::write, OpenPayload::read);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(entityId);
		buf.writeUtf(mobId);
		buf.writeVarInt(trades.size());
		for (TradeView view : trades) {
			buf.writeVarInt(view.costs().size());
			for (Cost cost : view.costs()) {
				buf.writeVarInt(cost.count());
				buf.writeVarInt(cost.options().size());
				for (Item item : cost.options()) {
					buf.writeUtf(BuiltInRegistries.ITEM.getKey(item).toString());
				}
			}
			ItemStack.STREAM_CODEC.encode(buf, view.output());
			buf.writeVarInt(view.special());
		}
		buf.writeVarInt(stocks.size());
		for (int stock : stocks) buf.writeInt(stock);
	}

	private static OpenPayload read(RegistryFriendlyByteBuf buf) {
		int entityId = buf.readVarInt();
		String mobId = buf.readUtf();
		int tradeCount = buf.readVarInt();
		List<TradeView> trades = new ArrayList<>();
		for (int i = 0; i < tradeCount; i++) {
			int costCount = buf.readVarInt();
			List<Cost> costs = new ArrayList<>();
			for (int j = 0; j < costCount; j++) {
				int count = buf.readVarInt();
				int optionCount = buf.readVarInt();
				List<Item> options = new ArrayList<>();
				for (int k = 0; k < optionCount; k++) {
					options.add(BuiltInRegistries.ITEM.getValue(Identifier.parse(buf.readUtf())));
				}
				costs.add(new Cost(options, count));
			}
			ItemStack output = ItemStack.STREAM_CODEC.decode(buf);
			int special = buf.readVarInt();
			trades.add(new TradeView(costs, output, special));
		}
		int stockCount = buf.readVarInt();
		List<Integer> stocks = new ArrayList<>();
		for (int i = 0; i < stockCount; i++) stocks.add(buf.readInt());
		return new OpenPayload(entityId, mobId, trades, stocks);
	}
}
