package fr.ecosurvie.shop;

import fr.ecosurvie.EcoSurvie;
import fr.ecosurvie.storage.Store;
import fr.ecosurvie.util.ItemUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Donnees de la boutique (shop.json) et prix de vente (sellprices.json). */
public final class Shop {
	public static class Entry {
		public String id;
		public double price;
		public transient Item item;
	}

	public static class Category {
		public String id;
		public String name;
		public String icon;
		public String color = "gold";
		public List<Entry> items = new ArrayList<>();
		public transient Item iconItem;

		public ChatFormatting format() {
			ChatFormatting f = color == null ? null : ChatFormatting.getByName(color);
			return f == null ? ChatFormatting.GOLD : f;
		}
	}

	public static class ShopFile {
		public List<Category> categories = new ArrayList<>();
	}

	public static class SellFile {
		public Map<String, Double> prices = new LinkedHashMap<>();
	}

	public static ShopFile shop = new ShopFile();
	public static SellFile sell = new SellFile();

	private Shop() {
	}

	public static void load() {
		shop = Store.load("shop.json", ShopFile.class, DefaultShop::shop);
		if (shop.categories == null) shop.categories = new ArrayList<>();
		final ShopFile loaded = shop;
		sell = Store.load("sellprices.json", SellFile.class, () -> DefaultShop.sell(loaded));
		if (sell.prices == null) sell.prices = new LinkedHashMap<>();

		// Resolution des items : les identifiants inconnus sont ignores avec un avertissement.
		Iterator<Category> ci = shop.categories.iterator();
		while (ci.hasNext()) {
			Category c = ci.next();
			c.iconItem = ItemUtil.find(c.icon == null ? "" : c.icon);
			if (c.iconItem == null) {
				EcoSurvie.LOG.warn("[shop.json] Icone inconnue pour la categorie {} : {}", c.id, c.icon);
				c.iconItem = ItemUtil.find("minecraft:chest");
			}
			Iterator<Entry> ei = c.items.iterator();
			while (ei.hasNext()) {
				Entry e = ei.next();
				e.item = e.id == null ? null : ItemUtil.find(e.id);
				if (e.item == null || e.price < 0) {
					EcoSurvie.LOG.warn("[shop.json] Item inconnu ou prix invalide ignore : {}", e.id);
					ei.remove();
				}
			}
			if (c.items.isEmpty()) {
				ci.remove();
			}
		}
		sell.prices.entrySet().removeIf(e -> {
			boolean bad = ItemUtil.find(e.getKey()) == null || e.getValue() == null || e.getValue() < 0;
			if (bad) {
				EcoSurvie.LOG.warn("[sellprices.json] Entree ignoree : {}", e.getKey());
			}
			return bad;
		});
		int n = shop.categories.stream().mapToInt(c -> c.items.size()).sum();
		EcoSurvie.LOG.info("Boutique chargee : {} categories, {} articles, {} items vendables.", shop.categories.size(), n, sell.prices.size());
	}

	public static Double sellPrice(Item item) {
		return sell.prices.get(ItemUtil.id(item));
	}
}
