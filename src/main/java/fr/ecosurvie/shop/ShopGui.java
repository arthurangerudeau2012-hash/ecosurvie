package fr.ecosurvie.shop;

import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.gui.Gui;
import fr.ecosurvie.util.ItemUtil;
import fr.ecosurvie.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Menus de /shop : menu principal -> categorie (pagination) -> achat par clic. */
public final class ShopGui {
	private static final int PAGE = 45;

	private ShopGui() {
	}

	private static ItemStack balanceIcon(ServerPlayer p) {
		return ItemUtil.icon(Items.GOLD_INGOT, 1, "Ton solde : " + Economy.fmt(Economy.bal(p.getUUID())), ChatFormatting.GOLD, null);
	}

	public static void openMain(ServerPlayer p) {
		List<Shop.Category> cats = Shop.shop.categories;
		SimpleContainer c = new SimpleContainer(27);
		for (int i = 0; i < 27; i++) {
			c.setItem(i, ItemUtil.filler());
		}
		int start = cats.size() <= 7 ? 10 : 9;
		for (int i = 0; i < cats.size() && i < 9; i++) {
			Shop.Category cat = cats.get(i);
			c.setItem(start + i, ItemUtil.icon(cat.iconItem, 1, cat.name, cat.format(), ItemUtil.lore(
					ItemUtil.plain(cat.items.size() + " articles", ChatFormatting.GRAY),
					ItemUtil.plain("Clique pour ouvrir", ChatFormatting.GREEN))));
		}
		c.setItem(22, balanceIcon(p));
		Gui.open(p, Component.literal("Boutique"), 3, c, (pl, slot, btn, type) -> {
			int idx = slot - start;
			if (idx >= 0 && idx < cats.size() && idx < 9) {
				openCategory(pl, idx, 0);
			}
		});
	}

	public static void openCategory(ServerPlayer p, int catIndex, int page) {
		if (catIndex < 0 || catIndex >= Shop.shop.categories.size()) {
			openMain(p);
			return;
		}
		Shop.Category cat = Shop.shop.categories.get(catIndex);
		int pages = Math.max(1, (int) Math.ceil(cat.items.size() / (double) PAGE));
		final int pg = Math.max(0, Math.min(page, pages - 1));

		SimpleContainer c = new SimpleContainer(54);
		for (int i = 45; i < 54; i++) {
			c.setItem(i, ItemUtil.filler());
		}
		for (int i = 0; i < PAGE; i++) {
			int idx = pg * PAGE + i;
			if (idx < cat.items.size()) {
				c.setItem(i, shopIcon(cat.items.get(idx)));
			}
		}
		if (pg > 0) {
			c.setItem(45, ItemUtil.icon(Items.ARROW, 1, "Page precedente", ChatFormatting.YELLOW, null));
		}
		if (pg < pages - 1) {
			c.setItem(53, ItemUtil.icon(Items.ARROW, 1, "Page suivante", ChatFormatting.YELLOW, null));
		}
		c.setItem(47, balanceIcon(p));
		c.setItem(49, ItemUtil.icon(Items.BARRIER, 1, "Retour", ChatFormatting.RED, null));

		Gui.open(p, Component.literal("Boutique - " + cat.name + " (" + (pg + 1) + "/" + pages + ")"), 6, c, (pl, slot, btn, type) -> {
			if (slot < PAGE) {
				int idx = pg * PAGE + slot;
				if (idx >= cat.items.size()) {
					return;
				}
				int q = type == ClickType.QUICK_MOVE ? 64 : (btn == 1 ? 16 : 1);
				buy(pl, cat.items.get(idx), q);
				c.setItem(47, balanceIcon(pl));
			} else if (slot == 45 && pg > 0) {
				openCategory(pl, catIndex, pg - 1);
			} else if (slot == 53 && pg < pages - 1) {
				openCategory(pl, catIndex, pg + 1);
			} else if (slot == 49) {
				openMain(pl);
			}
		});
	}

	private static ItemStack shopIcon(Shop.Entry e) {
		ItemStack s = new ItemStack(e.item);
		List<Component> lore = new ArrayList<>();
		lore.add(ItemUtil.plain("Achat : " + Economy.fmt(Economy.cents(e.price)), ChatFormatting.GOLD));
		Double sp = Shop.sellPrice(e.item);
		lore.add(ItemUtil.plain(sp == null ? "Vente : non vendable" : "Vente : " + Economy.fmt(Economy.cents(sp)), ChatFormatting.GRAY));
		lore.add(ItemUtil.plain(" ", ChatFormatting.GRAY));
		lore.add(ItemUtil.plain("Clic gauche : x1", ChatFormatting.GREEN));
		lore.add(ItemUtil.plain("Clic droit : x16", ChatFormatting.GREEN));
		lore.add(ItemUtil.plain("Shift + clic : x64", ChatFormatting.GREEN));
		s.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
		return s;
	}

	private static void buy(ServerPlayer p, Shop.Entry e, int wanted) {
		int q = Math.max(1, Math.min(wanted, new ItemStack(e.item).getMaxStackSize()));
		long total = Math.round(e.price * q * 100.0);
		if (!Economy.take(p.getUUID(), total)) {
			Msg.err(p, "Pas assez d'argent : il te faut " + Economy.fmt(total) + ".");
			ItemUtil.sound(p, SoundEvents.VILLAGER_NO);
			return;
		}
		ItemStack given = new ItemStack(e.item, q);
		String name = ItemUtil.nameOf(given);
		ItemUtil.give(p, given);
		Economy.record(p.getUUID(), "Achat shop : " + q + "x " + name + " (-" + Economy.fmt(total) + ")");
		Msg.bar(p, "-" + Economy.fmt(total) + "  (" + q + "x " + name + ")", ChatFormatting.GOLD);
		ItemUtil.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP);
	}
}
