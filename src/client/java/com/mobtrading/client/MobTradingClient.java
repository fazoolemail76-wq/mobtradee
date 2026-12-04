package com.mobtrading.client;

import com.mobtrading.net.OpenPayload;
import com.mobtrading.net.ResultPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class MobTradingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(OpenPayload.TYPE, (payload, context) -> {
			Minecraft mc = Minecraft.getInstance();
			// Never stack trading screens.
			if (mc.screen instanceof TradeScreen) return;
			mc.setScreen(new TradeScreen(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(ResultPayload.TYPE, (payload, context) -> {
			if (Minecraft.getInstance().screen instanceof TradeScreen screen) {
				screen.onResult(payload);
			}
		});
	}
}
