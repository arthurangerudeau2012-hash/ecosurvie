package fr.ecosurvie.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/**
 * Menu coffre 100% cote serveur (le client voit un simple coffre vanilla).
 * TOUS les clics sont annules (anti-dupe) : on ne fait que transmettre le clic a un handler.
 */
public class Gui extends ChestMenu {
	@FunctionalInterface
	public interface Click {
		void on(ServerPlayer player, int slot, int button, ClickType type);
	}

	private final Container box;
	private final Click click;

	private Gui(int id, Inventory inv, Container box, int rows, Click click) {
		super(rows >= 6 ? MenuType.GENERIC_9x6 : MenuType.GENERIC_9x3, id, inv, box, rows >= 6 ? 6 : 3);
		this.box = box;
		this.click = click;
	}

	public static void open(ServerPlayer p, Component title, int rows, Container box, Click click) {
		p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Gui(id, inv, box, rows, click), title));
	}

	@Override
	public void clicked(int slotId, int button, ClickType type, Player player) {
		if (player instanceof ServerPlayer sp) {
			if (slotId >= 0 && slotId < box.getContainerSize() && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) {
				click.on(sp, slotId, button, type);
			}
			// Rien n'est jamais deplace cote serveur : on resynchronise le client (annule les clics/drags/shift-clics).
			if (sp.containerMenu == this) {
				sendAllDataToRemote();
			}
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
