package com.mobtrading.net;

import com.mobtrading.MobTradingMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: outcome of a trade attempt plus refreshed stock values. */
public record ResultPayload(int code, List<Integer> stocks) implements CustomPacketPayload {
	public static final int OK = 0;
	public static final int MISSING = 1;
	public static final int FULL = 2;
	public static final int SOLD_OUT = 3;
	public static final int INVALID = 4;

	public static final CustomPacketPayload.Type<ResultPayload> TYPE = new CustomPacketPayload.Type<>(
			Identifier.fromNamespaceAndPath(MobTradingMod.MOD_ID, "result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ResultPayload> CODEC =
			CustomPacketPayload.codec(ResultPayload::write, ResultPayload::read);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(code);
		buf.writeVarInt(stocks.size());
		for (int stock : stocks) buf.writeInt(stock);
	}

	private static ResultPayload read(RegistryFriendlyByteBuf buf) {
		int code = buf.readVarInt();
		int n = buf.readVarInt();
		List<Integer> stocks = new ArrayList<>();
		for (int i = 0; i < n; i++) stocks.add(buf.readInt());
		return new ResultPayload(code, stocks);
	}
}
