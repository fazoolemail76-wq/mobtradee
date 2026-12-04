package com.mobtrading.client;

import com.mobtrading.net.ActionPayload;
import com.mobtrading.net.OpenPayload;
import com.mobtrading.net.ResultPayload;
import com.mobtrading.trade.Cost;
import com.mobtrading.trade.Special;
import com.mobtrading.trade.TradeView;
import com.mobtrading.trade.Trades;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Vanilla-inspired trading screen. Purely a view: the server validates every trade. */
public class TradeScreen extends Screen {
	private static final int W = 290, H = 146;
	private static final int ROW_W = 172, ROW_H = 28, ROW_GAP = 2;

	private final OpenPayload data;
	private final int[] stocks;
	private final ItemStack mobIcon;
	private int selected = 0;
	private int successTicks = 0;
	private int statusTicks = 0;
	private Component status = Component.empty();
	private int statusColor = 0xFF404040;
	private int left, top;

	public TradeScreen(OpenPayload data) {
		super(Component.translatable("gui.mobtrading.title",
				BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(data.mobId())).getDescription()));
		this.data = data;
		this.stocks = new int[data.trades().size()];
		for (int i = 0; i < stocks.length; i++) stocks[i] = data.stocks().get(i);
		Item egg = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(data.mobId() + "_spawn_egg"));
		this.mobIcon = new ItemStack(egg);
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (successTicks > 0) successTicks--;
		if (statusTicks > 0) statusTicks--;
	}

	@Override
	public void removed() {
		super.removed();
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.CLOSE));
		}
	}

	// ---------------------------------------------------------------- server replies

	public void onResult(ResultPayload result) {
		if (result.code() == ResultPayload.INVALID) {
			onClose();
			return;
		}
		List<Integer> s = result.stocks();
		for (int i = 0; i < stocks.length && i < s.size(); i++) stocks[i] = s.get(i);
		switch (result.code()) {
			case ResultPayload.OK -> {
				successTicks = 20;
				setStatus("gui.mobtrading.success", 0xFF00AA00);
			}
			case ResultPayload.FULL -> setStatus("gui.mobtrading.inventory_full", 0xFFAA0000);
			case ResultPayload.SOLD_OUT -> setStatus("gui.mobtrading.out_of_stock", 0xFFAA0000);
			default -> setStatus("gui.mobtrading.missing", 0xFFAA0000);
		}
	}

	private void setStatus(String key, int color) {
		status = Component.translatable(key);
		statusColor = color;
		statusTicks = 60;
	}

	// ---------------------------------------------------------------- helpers

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static int cycle(int size) {
		return (int) ((System.currentTimeMillis() / 1000L) % Math.max(1, size));
	}

	private ItemStack costStack(TradeView view, Cost cost) {
		List<Item> options = cost.options();
		return new ItemStack(options.get(cycle(options.size())), cost.count());
	}

	private ItemStack rewardStack(TradeView view) {
		ItemStack out = view.output().copy();
		if (view.special() == Special.RANDOM_WOOL.ordinal()) {
			return new ItemStack(Trades.WOOLS.get(cycle(Trades.WOOLS.size())), out.getCount());
		}
		if (view.special() == Special.WOOL_TO_CARPET.ordinal()) {
			return new ItemStack(Trades.CARPETS.get(cycle(Trades.CARPETS.size())), out.getCount());
		}
		return out;
	}

	private int have(List<Item> options) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return 0;
		int total = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack stack = mc.player.getInventory().getItem(i);
			for (Item item : options) {
				if (stack.is(item)) {
					total += stack.getCount();
					break;
				}
			}
		}
		return total;
	}

	private boolean affordable(TradeView view) {
		for (Cost cost : view.costs()) {
			if (view.special() == Special.WOOL_TO_CARPET.ordinal()) {
				boolean any = false;
				for (Item wool : cost.options()) {
					if (have(List.of(wool)) >= cost.count()) {
						any = true;
						break;
					}
				}
				if (!any) return false;
			} else if (have(cost.options()) < cost.count()) {
				return false;
			}
		}
		return true;
	}

	private boolean canTrade(int index) {
		return index >= 0 && index < stocks.length && stocks[index] != 0 && affordable(data.trades().get(index));
	}

	private int rowY(int i) {
		return top + 26 + i * (ROW_H + ROW_GAP);
	}

	private int detailX() {
		return left + 184;
	}

	private boolean overButton(double mx, double my) {
		return in(mx, my, detailX() + 4, top + 116, 92, 20);
	}

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = event.x(), my = event.y();
			for (int i = 0; i < data.trades().size(); i++) {
				if (in(mx, my, left + 6, rowY(i), ROW_W, ROW_H)) {
					boolean again = selected == i && doubleClick;
					selected = i;
					click();
					if (again) requestTrade();
					return true;
				}
			}
			if (overButton(mx, my) && canTrade(selected)) {
				click();
				requestTrade();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}

	private void requestTrade() {
		if (canTrade(selected)) {
			ClientPlayNetworking.send(new ActionPayload(selected));
		}
	}

	// ---------------------------------------------------------------- rendering

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
		super.extractRenderState(g, mx, my, partialTick);
		ItemStack hoverStack = null;
		int hoverX = 0, hoverY = 0;

		Draw.panel(g, left, top, W, H);
		Draw.text(g, font, title, left + 8, top + 8, 0xFF404040, false);
		Draw.slot(g, left + W - 26, top + 4);
		Draw.item(g, font, mobIcon, left + W - 25, top + 5);

		// ---- offer list ----
		for (int i = 0; i < data.trades().size(); i++) {
			TradeView view = data.trades().get(i);
			int rx = left + 6, ry = rowY(i);
			boolean hover = in(mx, my, rx, ry, ROW_W, ROW_H);
			boolean soldOut = stocks[i] == 0;
			boolean ok = canTrade(i);

			int bg = i == selected ? 0xFFA9A0E8 : hover ? 0xFFD8D8EE : 0xFFB0B0B0;
			Draw.fill(g, rx, ry, rx + ROW_W, ry + ROW_H, 0xFF373737);
			Draw.fill(g, rx + 1, ry + 1, rx + ROW_W - 1, ry + ROW_H - 1, bg);
			if (i == selected) {
				Draw.fill(g, rx, ry, rx + ROW_W, ry + 1, 0xFF33E6FF);
				Draw.fill(g, rx, ry + ROW_H - 1, rx + ROW_W, ry + ROW_H, 0xFF33E6FF);
			}

			int ix = rx + 5;
			for (Cost cost : view.costs()) {
				ItemStack stack = costStack(view, cost);
				Draw.item(g, font, stack, ix, ry + 6);
				if (in(mx, my, ix, ry + 6, 16, 16)) {
					hoverStack = stack;
					hoverX = mx;
					hoverY = my;
				}
				ix += 22;
			}
			Draw.arrow(g, rx + 52, ry + 10, ok ? 0xFF404040 : 0xFFAA0000);

			ItemStack reward = rewardStack(view);
			Draw.item(g, font, reward, rx + 76, ry + 6);
			if (in(mx, my, rx + 76, ry + 6, 16, 16)) {
				hoverStack = reward;
				hoverX = mx;
				hoverY = my;
			}
			if (successTicks > 0 && i == selected) {
				int a = (successTicks * 12) << 24;
				Draw.fill(g, rx + 74, ry + 4, rx + 94, ry + 6, 0xFF55FF55);
				Draw.fill(g, rx + 74, ry + 22, rx + 94, ry + 24, 0xFF55FF55);
				Draw.fill(g, rx + 2, ry + 2, rx + ROW_W - 2, ry + ROW_H - 2, (a & 0xFF000000) | 0x0055FF55);
			}

			if (stocks[i] >= 0) {
				Component s = soldOut ? Component.translatable("gui.mobtrading.sold_out")
						: Component.translatable("gui.mobtrading.stock", stocks[i]);
				Draw.text(g, font, s, rx + 100, ry + 10, soldOut ? 0xFFAA0000 : 0xFF404040, false);
			}
			if (!ok) {
				Draw.fill(g, rx + 1, ry + 1, rx + ROW_W - 1, ry + ROW_H - 1, 0x55303030);
			}
		}

		// ---- detail panel ----
		int px = detailX(), py = top + 26;
		Draw.fill(g, px, py, px + 100, py + 84 + 4, 0xFF8B8B8B);
		Draw.fill(g, px + 1, py + 1, px + 99, py + 87, 0xFFB5B5B5);
		if (selected >= 0 && selected < data.trades().size()) {
			TradeView view = data.trades().get(selected);
			Draw.text(g, font, Component.translatable("gui.mobtrading.you_pay"), px + 4, py + 4, 0xFF404040, false);
			int sx = px + 4;
			for (Cost cost : view.costs()) {
				Draw.slot(g, sx, py + 14);
				ItemStack stack = costStack(view, cost);
				Draw.item(g, font, stack, sx + 1, py + 15);
				if (in(mx, my, sx, py + 14, 18, 18)) {
					hoverStack = stack;
					hoverX = mx;
					hoverY = my;
				}
				sx += 22;
			}
			Draw.text(g, font, Component.translatable("gui.mobtrading.you_get"), px + 4, py + 38, 0xFF404040, false);
			Draw.slot(g, px + 4, py + 48);
			ItemStack reward = rewardStack(view);
			Draw.item(g, font, reward, px + 5, py + 49);
			if (in(mx, my, px + 4, py + 48, 18, 18)) {
				hoverStack = reward;
				hoverX = mx;
				hoverY = my;
			}
			if (successTicks > 0) {
				Draw.fill(g, px + 3, py + 47, px + 23, py + 48, 0xFF55FF55);
				Draw.fill(g, px + 3, py + 66, px + 23, py + 67, 0xFF55FF55);
				int t = 20 - successTicks;
				Draw.fill(g, px + 26 + t, py + 50 - t / 2, px + 28 + t, py + 52 - t / 2, 0xFFFFD700);
				Draw.fill(g, px + 26 + t / 2, py + 62 + t / 3, px + 28 + t / 2, py + 64 + t / 3, 0xFF33E6FF);
			}
			if (view.special() == Special.RANDOM_WOOL.ordinal()) {
				Draw.text(g, font, Component.translatable("gui.mobtrading.random_wool"), px + 26, py + 54, 0xFF6B2FB0, false);
			} else if (view.special() == Special.WOOL_TO_CARPET.ordinal()) {
				Draw.text(g, font, Component.translatable("gui.mobtrading.matching_carpet"), px + 26, py + 54, 0xFF6B2FB0, false);
			}
		}

		// status line
		Component line;
		int color;
		if (statusTicks > 0) {
			line = status;
			color = statusColor;
		} else if (stocks.length > selected && stocks[selected] == 0) {
			line = Component.translatable("gui.mobtrading.sold_out");
			color = 0xFFAA0000;
		} else if (canTrade(selected)) {
			line = Component.translatable("gui.mobtrading.ready");
			color = 0xFF00AA00;
		} else {
			line = Component.translatable("gui.mobtrading.need_more");
			color = 0xFFAA0000;
		}
		Draw.text(g, font, line, px + 4, top + 102, color, false);

		// trade button
		boolean enabled = canTrade(selected);
		boolean overBtn = overButton(mx, my);
		int bx = px + 4, by = top + 116;
		Draw.fill(g, bx, by, bx + 92, by + 20, 0xFF000000);
		Draw.fill(g, bx + 1, by + 1, bx + 91, by + 19, enabled ? (overBtn ? 0xFF8F7FE0 : 0xFF7060C0) : 0xFF555555);
		Draw.fill(g, bx + 1, by + 1, bx + 91, by + 2, enabled ? 0xFFB8A8FF : 0xFF777777);
		Component label = Component.translatable("gui.mobtrading.trade");
		Draw.text(g, font, label, bx + (92 - font.width(label)) / 2, by + 6, enabled ? 0xFFFFFFFF : 0xFFA0A0A0, true);

		if (hoverStack != null) {
			Draw.tooltip(g, font, hoverStack, hoverX, hoverY);
		}
	}
}
