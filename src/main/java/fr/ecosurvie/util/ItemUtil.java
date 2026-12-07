package fr.ecosurvie.util;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

public final class ItemUtil {
	private ItemUtil() {
	}

	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	/** Retourne l'item correspondant a l'identifiant ("minecraft:stone") ou null s'il n'existe pas. */
	public static Item find(String id) {
		try {
			Item it = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null);
			return it == Items.AIR ? null : it;
		} catch (Exception e) {
			return null;
		}
	}

	/** Texte sans italique (par defaut le nom/lore des items est en italique). */
	public static Component plain(String text, ChatFormatting color) {
		return Component.literal(text).withStyle(st -> st.applyFormat(color).withItalic(false));
	}

	public static ItemStack icon(Item item, int count, String name, ChatFormatting color, List<Component> lore) {
		ItemStack s = new ItemStack(item, count);
		s.set(DataComponents.CUSTOM_NAME, plain(name, color));
		if (lore != null && !lore.isEmpty()) {
			s.set(DataComponents.LORE, new ItemLore(lore));
		}
		return s;
	}

	public static ItemStack filler() {
		return icon(Items.GRAY_STAINED_GLASS_PANE, 1, " ", ChatFormatting.GRAY, null);
	}

	public static List<Component> lore(Component... lines) {
		return new ArrayList<>(List.of(lines));
	}

	/** Donne l'item au joueur ; s'il n'y a plus de place, il tombe au sol a cote de lui. */
	public static void give(ServerPlayer p, ItemStack s) {
		p.getInventory().placeItemBackInInventory(s);
	}

	public static void sound(ServerPlayer p, SoundEvent e) {
		p.playNotifySound(e, SoundSource.PLAYERS, 0.8f, 1.0f);
	}

	public static String nameOf(ItemStack s) {
		return s.getHoverName().getString();
	}
}
