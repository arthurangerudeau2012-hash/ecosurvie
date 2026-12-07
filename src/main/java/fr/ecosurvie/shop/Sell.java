package fr.ecosurvie.shop;

import fr.ecosurvie.config.Config;
import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.util.ItemUtil;
import fr.ecosurvie.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Logique de /sell, /sell hand, /sell all et du menu de depot. */
public final class Sell {
	private Sell() {
	}

	/** Prix unitaire en centimes, ou -1 si l'item ne peut pas etre vendu (enchante, renomme, abime, etc.). */
	public static long unitCents(ItemStack s) {
		if (s.isEmpty() || s.isEnchanted() || s.isDamaged() || s.has(DataComponents.CUSTOM_NAME)
				|| s.has(DataComponents.LORE) || s.has(DataComponents.CONTAINER)) {
			return -1;
		}
		Double p = Shop.sellPrice(s.getItem());
		return p == null ? -1 : Economy.cents(p);
	}

	public static void hand(ServerPlayer p) {
		ItemStack s = p.getMainHandItem();
		long u = unitCents(s);
		if (u < 0) {
			Msg.err(p, s.isEmpty() ? "Tu n'as rien en main." : "Cet item n'est pas vendable (ou il est enchante / renomme / abime).");
			ItemUtil.sound(p, SoundEvents.VILLAGER_NO);
			return;
		}
		Map<String, Integer> sold = new LinkedHashMap<>();
		sold.put(ItemUtil.nameOf(s), s.getCount());
		long total = u * s.getCount();
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		finish(p, sold, total);
	}

	public static void all(ServerPlayer p) {
		Inventory inv = p.getInventory();
		Map<String, Integer> sold = new LinkedHashMap<>();
		long total = 0;
		int from = Config.get().sellAllSkipHotbar ? 9 : 0;
		for (int i = from; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			long u = unitCents(s);
			if (u < 0) {
				continue;
			}
			total += u * s.getCount();
			sold.merge(ItemUtil.nameOf(s), s.getCount(), Integer::sum);
			inv.setItem(i, ItemStack.EMPTY);
		}
		finish(p, sold, total);
	}

	/** Verse l'argent et affiche le recapitulatif. */
	private static void finish(ServerPlayer p, Map<String, Integer> sold, long total) {
		if (sold.isEmpty() || total <= 0) {
			Msg.err(p, "Rien de vendable dans ton inventaire.");
			ItemUtil.sound(p, SoundEvents.VILLAGER_NO);
			return;
		}
		Economy.add(p.getUUID(), total);
		StringBuilder sb = new StringBuilder();
		int shown = 0;
		int count = 0;
		for (Map.Entry<String, Integer> e : sold.entrySet()) {
			count += e.getValue();
			if (shown < 4) {
				if (shown > 0) sb.append(", ");
				sb.append(e.getValue()).append("x ").append(e.getKey());
				shown++;
			}
		}
		if (sold.size() > shown) {
			sb.append(" et ").append(sold.size() - shown).append(" autre(s)");
		}
		Msg.ok(p, "Vendu : " + sb + "  ->  +" + Economy.fmt(total));
		Msg.bar(p, "+" + Economy.fmt(total), ChatFormatting.GREEN);
		Economy.record(p.getUUID(), "Vente : " + count + " items (+" + Economy.fmt(total) + ")");
		ItemUtil.sound(p, SoundEvents.PLAYER_LEVELUP);
	}

	// ---------- menu de depot ----------

	public static void openDeposit(ServerPlayer p) {
		SimpleContainer box = new SimpleContainer(54);
		p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new DepositMenu(id, inv, box),
				Component.literal("Vente - depose tes items puis ferme")));
	}

	/** A la fermeture : les items vendables sont vendus, les autres sont rendus. */
	private static final class DepositMenu extends ChestMenu {
		private final Container box;

		DepositMenu(int id, Inventory inv, Container box) {
			super(MenuType.GENERIC_9x6, id, inv, box, 6);
			this.box = box;
		}

		@Override
		public void removed(Player player) {
			super.removed(player);
			if (!(player instanceof ServerPlayer sp)) {
				return;
			}
			Map<String, Integer> sold = new LinkedHashMap<>();
			long total = 0;
			int returned = 0;
			for (int i = 0; i < box.getContainerSize(); i++) {
				ItemStack s = box.getItem(i);
				if (s.isEmpty()) {
					continue;
				}
				box.setItem(i, ItemStack.EMPTY);
				long u = unitCents(s);
				if (u < 0) {
					returned += s.getCount();
					ItemUtil.give(sp, s);
				} else {
					total += u * s.getCount();
					sold.merge(ItemUtil.nameOf(s), s.getCount(), Integer::sum);
				}
			}
			if (returned > 0) {
				Msg.info(sp, "Les items non vendables t'ont ete rendus.");
			}
			if (!sold.isEmpty()) {
				finish(sp, sold, total);
			}
		}
	}
}
