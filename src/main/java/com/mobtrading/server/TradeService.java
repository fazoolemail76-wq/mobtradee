package com.mobtrading.server;

import com.mobtrading.config.ModConfig;
import com.mobtrading.net.ActionPayload;
import com.mobtrading.net.OpenPayload;
import com.mobtrading.net.ResultPayload;
import com.mobtrading.trade.Cost;
import com.mobtrading.trade.Special;
import com.mobtrading.trade.TradeDef;
import com.mobtrading.trade.TradeView;
import com.mobtrading.trade.Trades;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Server-authoritative trading. All state lives on the server thread (Fabric runs packet receivers
 * there), so two players - or one player spamming packets - can never interleave a transaction.
 * The inventory is edited on a copy and committed only if payment AND reward both succeed.
 */
public final class TradeService {
	private TradeService() {}

	private static final int MAIN_SLOTS = 36; // hotbar + main inventory only (never armour/offhand)
	private static final double MAX_DIST_SQR = 8.0 * 8.0;
	private static final int COOLDOWN_TICKS = 3;

	private record Session(int entityId, String mobId) {}

	private static final Map<UUID, Session> SESSIONS = new HashMap<>();
	private static final Map<UUID, Long> LAST_TRADE = new HashMap<>();
	/** player -> (stock key -> trades used this refresh period) */
	private static final Map<UUID, Map<String, Integer>> USED = new HashMap<>();
	private static long stockEpoch = -1;

	public static void forget(UUID id) {
		SESSIONS.remove(id);
		LAST_TRADE.remove(id);
	}

	public static void clearAll() {
		SESSIONS.clear();
		LAST_TRADE.clear();
		USED.clear();
		stockEpoch = -1;
	}

	// ------------------------------------------------------------------ opening

	public static void openFor(ServerPlayer player, LivingEntity entity) {
		if (!entity.isAlive() || player.isSpectator()) return;
		String mobId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
		ModConfig cfg = ModConfig.get();
		if (!Trades.has(mobId)) {
			player.displayClientMessage(Component.translatable("message.mobtrading.no_trades"), true);
			return;
		}
		if (!cfg.isEnabled(mobId)) {
			player.displayClientMessage(Component.translatable("message.mobtrading.disabled"), true);
			return;
		}
		refreshEpoch(player);
		SESSIONS.put(player.getUUID(), new Session(entity.getId(), mobId));
		ServerPlayNetworking.send(player, new OpenPayload(entity.getId(), mobId, views(mobId), stocks(player, mobId)));
	}

	private static List<TradeView> views(String mobId) {
		ModConfig cfg = ModConfig.get();
		List<TradeView> views = new ArrayList<>();
		for (TradeDef def : Trades.get(mobId)) {
			List<Cost> costs = new ArrayList<>();
			for (Cost cost : def.costs()) {
				costs.add(new Cost(cost.options(), cfg.price(mobId, cost.count())));
			}
			views.add(new TradeView(costs, def.output().copy(), def.special().ordinal()));
		}
		return views;
	}

	// ------------------------------------------------------------------ stock

	private static void refreshEpoch(ServerPlayer player) {
		int period = Math.max(200, ModConfig.get().stockRefreshTicks);
		long epoch = player.level().getGameTime() / period;
		if (epoch != stockEpoch) {
			stockEpoch = epoch;
			USED.clear();
		}
	}

	private static List<Integer> stocks(ServerPlayer player, String mobId) {
		ModConfig cfg = ModConfig.get();
		Map<String, Integer> used = USED.getOrDefault(player.getUUID(), Map.of());
		List<Integer> out = new ArrayList<>();
		int n = Trades.get(mobId).size();
		for (int i = 0; i < n; i++) {
			int limit = cfg.stockLimit(mobId, i);
			out.add(limit == 0 ? -1 : Math.max(0, limit - used.getOrDefault(ModConfig.stockKey(mobId, i), 0)));
		}
		return out;
	}

	// ------------------------------------------------------------------ actions

	public static void handleAction(ServerPlayer player, int index) {
		UUID id = player.getUUID();
		Session session = SESSIONS.get(id);
		if (session == null) return; // client claims a screen the server never opened: ignore
		if (index == ActionPayload.CLOSE) {
			SESSIONS.remove(id);
			return;
		}

		ModConfig cfg = ModConfig.get();
		Entity entity = player.level().getEntity(session.entityId());
		if (entity == null || !entity.isAlive() || player.isSpectator()
				|| player.distanceToSqr(entity) > MAX_DIST_SQR || !cfg.isEnabled(session.mobId())) {
			SESSIONS.remove(id);
			ServerPlayNetworking.send(player, new ResultPayload(ResultPayload.INVALID, List.of()));
			return;
		}

		List<TradeDef> trades = Trades.get(session.mobId());
		if (index < 0 || index >= trades.size()) return;

		long now = player.level().getGameTime();
		Long last = LAST_TRADE.get(id);
		if (last != null && now - last < COOLDOWN_TICKS) return;
		LAST_TRADE.put(id, now);

		refreshEpoch(player);
		String mobId = session.mobId();
		String key = ModConfig.stockKey(mobId, index);
		int limit = cfg.stockLimit(mobId, index);
		int used = USED.getOrDefault(id, Map.of()).getOrDefault(key, 0);

		int code;
		if (limit > 0 && used >= limit) {
			code = ResultPayload.SOLD_OUT;
		} else {
			code = attempt(player, trades.get(index), mobId);
		}

		if (code == ResultPayload.OK) {
			if (limit > 0) {
				USED.computeIfAbsent(id, k -> new HashMap<>()).merge(key, 1, Integer::sum);
			}
			effects(player, entity, cfg);
		}
		ServerPlayNetworking.send(player, new ResultPayload(code, stocks(player, mobId)));
	}

	private static void effects(ServerPlayer player, Entity entity, ModConfig cfg) {
		if (cfg.soundEnabled) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1.0F, 1.1F);
		}
		if (cfg.particlesEnabled && player.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, entity.getX(),
					entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
		}
	}

	// ------------------------------------------------------------------ transaction

	/** Returns a ResultPayload code. The real inventory is only modified on OK. */
	private static int attempt(ServerPlayer player, TradeDef def, String mobId) {
		ModConfig cfg = ModConfig.get();
		ItemStack[] inv = new ItemStack[MAIN_SLOTS];
		for (int i = 0; i < MAIN_SLOTS; i++) {
			inv[i] = player.getInventory().getItem(i).copy();
		}

		int carpetIndex = -1;
		for (Cost cost : def.costs()) {
			int need = cfg.price(mobId, cost.count());
			if (need <= 0) return ResultPayload.INVALID; // never allow free or negative payment
			List<Item> options = cost.options();
			if (def.special() == Special.WOOL_TO_CARPET) {
				Item chosen = null;
				for (Item wool : options) {
					if (count(inv, List.of(wool)) >= need) {
						chosen = wool;
						break;
					}
				}
				if (chosen == null) return ResultPayload.MISSING;
				carpetIndex = Trades.WOOLS.indexOf(chosen);
				options = List.of(chosen);
			}
			if (count(inv, options) < need) return ResultPayload.MISSING;
			take(inv, options, need);
		}

		ItemStack reward = def.output().copy();
		if (def.special() == Special.RANDOM_WOOL) {
			reward = new ItemStack(Trades.WOOLS.get(player.getRandom().nextInt(Trades.WOOLS.size())), reward.getCount());
		} else if (def.special() == Special.WOOL_TO_CARPET && carpetIndex >= 0) {
			reward = new ItemStack(Trades.CARPETS.get(carpetIndex), reward.getCount());
		}
		if (reward.isEmpty() || !insert(inv, reward)) return ResultPayload.FULL;

		// Commit: payment removed and reward added in one step.
		for (int i = 0; i < MAIN_SLOTS; i++) {
			player.getInventory().setItem(i, inv[i]);
		}
		player.getInventory().setChanged();
		return ResultPayload.OK;
	}

	private static int count(ItemStack[] inv, List<Item> options) {
		int total = 0;
		for (ItemStack stack : inv) {
			if (!stack.isEmpty() && matches(stack, options)) total += stack.getCount();
		}
		return total;
	}

	private static void take(ItemStack[] inv, List<Item> options, int need) {
		for (int i = 0; i < inv.length && need > 0; i++) {
			ItemStack stack = inv[i];
			if (stack.isEmpty() || !matches(stack, options)) continue;
			int n = Math.min(need, stack.getCount());
			stack.shrink(n);
			need -= n;
			if (stack.isEmpty()) inv[i] = ItemStack.EMPTY;
		}
	}

	private static boolean matches(ItemStack stack, List<Item> options) {
		for (Item item : options) {
			if (stack.is(item)) return true;
		}
		return false;
	}

	private static boolean insert(ItemStack[] inv, ItemStack stack) {
		int left = stack.getCount();
		for (int i = 0; i < inv.length; i++) {
			ItemStack slot = inv[i];
			if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)
					&& slot.getCount() < slot.getMaxStackSize()) {
				int moved = Math.min(left, slot.getMaxStackSize() - slot.getCount());
				slot.grow(moved);
				left -= moved;
				if (left == 0) return true;
			}
		}
		for (int i = 0; i < inv.length; i++) {
			if (inv[i].isEmpty()) {
				int moved = Math.min(left, stack.getMaxStackSize());
				inv[i] = stack.copyWithCount(moved);
				left -= moved;
				if (left == 0) return true;
			}
		}
		return false;
	}
}
