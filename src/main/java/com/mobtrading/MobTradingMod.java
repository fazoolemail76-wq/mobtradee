package com.mobtrading;

import com.mobtrading.config.ModConfig;
import com.mobtrading.net.ActionPayload;
import com.mobtrading.net.OpenPayload;
import com.mobtrading.net.ResultPayload;
import com.mobtrading.server.TradeService;
import com.mobtrading.trade.Trades;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobTradingMod implements ModInitializer {
	public static final String MOD_ID = "mobtrading";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Trades.init();
		ModConfig.load();
		ModItems.init();

		// Network payloads (UNVERIFIED names: playS2C/playC2S may be clientboundPlay/serverboundPlay in 26.1)
		PayloadTypeRegistry.playS2C().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ResultPayload.TYPE, ResultPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
				(payload, context) -> TradeService.handleAction(context.player(), payload.index()));

		// Right-click a living entity with the wand in EITHER hand: open trades, never interact normally.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!ModItems.holdingWand(player) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (!(entity instanceof LivingEntity living)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				TradeService.openFor(serverPlayer, living);
			}
			return InteractionResult.SUCCESS;
		});

		// The wand must never attack or damage a mob.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
				player.getMainHandItem().is(ModItems.WAND) ? InteractionResult.FAIL : InteractionResult.PASS);

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				TradeService.forget(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TradeService.clearAll());

		LOGGER.info("Mob Trading loaded: {} mobs, {} trades.", Trades.mobCount(), Trades.tradeCount());
	}
}
