package com.mobtrading.net;

import com.mobtrading.MobTradingMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: index >= 0 requests that trade; CLOSE tells the server the screen was closed. */
public record ActionPayload(int index) implements CustomPacketPayload {
	public static final int CLOSE = -1;

	public static final CustomPacketPayload.Type<ActionPayload> TYPE = new CustomPacketPayload.Type<>(
			Identifier.fromNamespaceAndPath(MobTradingMod.MOD_ID, "action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC =
			CustomPacketPayload.codec(ActionPayload::write, ActionPayload::read);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeInt(index);
	}

	private static ActionPayload read(RegistryFriendlyByteBuf buf) {
		return new ActionPayload(buf.readInt());
	}
}
