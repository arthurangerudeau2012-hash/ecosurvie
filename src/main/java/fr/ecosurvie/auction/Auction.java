package fr.ecosurvie.auction;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import fr.ecosurvie.EcoSurvie;
import fr.ecosurvie.config.Config;
import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.gui.Gui;
import fr.ecosurvie.storage.Store;
import fr.ecosurvie.util.ItemUtil;
import fr.ecosurvie.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Hotel des ventes entre joueurs. Tout se passe sur le thread serveur (pas de risque de dupe). */
public final class Auction {
	public static class Listing {
		public String id;
		public String seller;
		public String sellerName;
		public long price; // centimes
		public long created;
		public long expires;
		public JsonElement item; // ItemStack serialise avec ItemStack.CODEC (conserve enchantements, nom, lore, contenu...)
		public transient ItemStack cache;
	}

	public static class Data {
		public List<Listing> listings = new ArrayList<>();
		/** Items expires, par vendeur (uuid) : recuperables avec /ah expired. */
		public Map<String, List<JsonElement>> expired = new HashMap<>();
	}

	public enum Sort {
		RECENT("Plus recent"), CHEAP("Prix croissant"), EXPENSIVE("Prix decroissant");

		public final String label;

		Sort(String label) {
			this.label = label;
		}

		public Sort next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	private static final int PAGE = 45;
	private static Data data = new Data();

	private Auction() {
	}

	public static void load() {
		data = Store.load("auction.json", Data.class, Data::new);
		if (data.listings == null) data.listings = new ArrayList<>();
		if (data.expired == null) data.expired = new HashMap<>();
	}

	public static void save() {
		Store.save("auction.json", data);
	}

	// ---------- (de)serialisation des items ----------

	private static RegistryOps<JsonElement> ops() {
		return RegistryOps.create(JsonOps.INSTANCE, EcoSurvie.server.registryAccess());
	}

	private static JsonElement encode(ItemStack s) {
		return ItemStack.CODEC.encodeStart(ops(), s).result().orElse(null);
	}

	private static ItemStack decode(JsonElement j) {
		try {
			return ItemStack.CODEC.parse(ops(), j).result().orElse(ItemStack.EMPTY);
		} catch (Exception e) {
			return ItemStack.EMPTY;
		}
	}

	private static ItemStack stack(Listing l) {
		if (l.cache == null) {
			l.cache = decode(l.item);
		}
		return l.cache;
	}

	// ---------- mise en vente ----------

	public static void sell(ServerPlayer p, double price, Integer qty) {
		Config cfg = Config.get();
		ItemStack hand = p.getMainHandItem();
		if (hand.isEmpty()) {
			Msg.err(p, "Tu dois tenir l'item a vendre dans ta main.");
			return;
		}
		if (price < 0.01 || price > cfg.ahMaxPrice) {
			Msg.err(p, "Le prix doit etre entre 0.01 et " + Economy.fmt(Economy.cents(cfg.ahMaxPrice)) + ".");
			return;
		}
		int amount = qty == null ? hand.getCount() : qty;
		if (amount < 1 || amount > hand.getCount()) {
			Msg.err(p, "Quantite invalide (tu en as " + hand.getCount() + " en main).");
			return;
		}
		String me = p.getUUID().toString();
		long mine = data.listings.stream().filter(l -> l.seller.equals(me)).count();
		if (mine >= cfg.ahMaxListings) {
			Msg.err(p, "Tu as deja " + mine + " annonces (maximum " + cfg.ahMaxListings + "). Annule-en avec /ah mylistings.");
			return;
		}
		ItemStack part = hand.copyWithCount(amount);
		JsonElement json = encode(part);
		if (json == null) {
			Msg.err(p, "Impossible de mettre cet item en vente.");
			return;
		}
		hand.shrink(amount);
		if (hand.isEmpty()) {
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
		Listing l = new Listing();
		l.id = UUID.randomUUID().toString();
		l.seller = me;
		l.sellerName = p.getGameProfile().name();
		l.price = Economy.cents(price);
		l.created = System.currentTimeMillis();
		l.expires = l.created + cfg.ahDurationHours * 3_600_000L;
		l.item = json;
		l.cache = part;
		data.listings.add(l);
		Msg.ok(p, "Annonce creee : " + amount + "x " + ItemUtil.nameOf(part) + " pour " + Economy.fmt(l.price)
				+ " (dure " + cfg.ahDurationHours + "h).");
		Economy.record(p.getUUID(), "AH mise en vente : " + amount + "x " + ItemUtil.nameOf(part) + " a " + Economy.fmt(l.price));
	}

	// ---------- achat / annulation ----------

	private static Listing find(String id) {
		for (Listing l : data.listings) {
			if (l.id.equals(id)) {
				return l;
			}
		}
		return null;
	}

	public static void buy(ServerPlayer p, String id) {
		Listing l = find(id);
		if (l == null) {
			Msg.err(p, "Cette annonce n'existe plus (deja vendue ou annulee).");
			return;
		}
		if (l.seller.equals(p.getUUID().toString())) {
			Msg.err(p, "C'est ta propre annonce ! Utilise /ah mylistings pour l'annuler.");
			return;
		}
		ItemStack st = stack(l);
		if (st.isEmpty()) {
			Msg.err(p, "Cette annonce est corrompue.");
			return;
		}
		if (Economy.bal(p.getUUID()) < l.price) {
			Msg.err(p, "Pas assez d'argent : il te faut " + Economy.fmt(l.price) + ".");
			ItemUtil.sound(p, SoundEvents.VILLAGER_NO);
			return;
		}
		// 1) l'annonce est retiree AVANT toute remise d'item (anti-dupe)
		data.listings.remove(l);
		// 2) transfert de l'argent
		Economy.take(p.getUUID(), l.price);
		UUID seller = UUID.fromString(l.seller);
		Economy.add(seller, l.price);
		// 3) remise de l'item
		ItemStack give = st.copy();
		String name = ItemUtil.nameOf(give);
		int count = give.getCount();
		ItemUtil.give(p, give);

		Msg.ok(p, "Achete : " + count + "x " + name + " pour " + Economy.fmt(l.price) + ".");
		ItemUtil.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP);
		Economy.record(p.getUUID(), "AH achat : " + count + "x " + name + " (-" + Economy.fmt(l.price) + ") a " + l.sellerName);
		Economy.record(seller, "AH vente : " + count + "x " + name + " (+" + Economy.fmt(l.price) + ") a " + p.getGameProfile().name());

		ServerPlayer sp = EcoSurvie.server.getPlayerList().getPlayer(seller);
		if (sp != null) {
			Msg.ok(sp, p.getGameProfile().name() + " t'a achete " + count + "x " + name + " : +" + Economy.fmt(l.price) + " !");
			ItemUtil.sound(sp, SoundEvents.PLAYER_LEVELUP);
		} else {
			Economy.addPending(seller, l.price);
		}
	}

	public static void cancel(ServerPlayer p, String id) {
		Listing l = find(id);
		if (l == null || !l.seller.equals(p.getUUID().toString())) {
			Msg.err(p, "Annonce introuvable.");
			return;
		}
		data.listings.remove(l);
		ItemStack s = stack(l);
		if (!s.isEmpty()) {
			ItemUtil.give(p, s.copy());
		}
		Msg.ok(p, "Annonce annulee, l'item t'a ete rendu.");
	}

	public static void claimExpired(ServerPlayer p) {
		List<JsonElement> list = data.expired.remove(p.getUUID().toString());
		if (list == null || list.isEmpty()) {
			Msg.info(p, "Tu n'as aucun item expire a recuperer.");
			return;
		}
		int n = 0;
		for (JsonElement j : list) {
			ItemStack s = decode(j);
			if (!s.isEmpty()) {
				n += s.getCount();
				ItemUtil.give(p, s);
			}
		}
		Msg.ok(p, "Tu as recupere " + n + " item(s) expire(s).");
	}

	private static int expiredCount(UUID id) {
		List<JsonElement> l = data.expired.get(id.toString());
		return l == null ? 0 : l.size();
	}

	// ---------- evenements ----------

	public static void tick(MinecraftServer server) {
		long now = System.currentTimeMillis();
		Iterator<Listing> it = data.listings.iterator();
		while (it.hasNext()) {
			Listing l = it.next();
			if (l.expires <= now) {
				it.remove();
				data.expired.computeIfAbsent(l.seller, k -> new ArrayList<>()).add(l.item);
				ServerPlayer sp = server.getPlayerList().getPlayer(UUID.fromString(l.seller));
				if (sp != null) {
					Msg.info(sp, "Une de tes annonces a expire. Recupere l'item avec /ah expired.");
				}
			}
		}
	}

	public static void onJoin(ServerPlayer p) {
		int n = expiredCount(p.getUUID());
		if (n > 0) {
			Msg.info(p, "Tu as " + n + " annonce(s) expiree(s) : recupere-les avec /ah expired.");
		}
	}

	// ---------- menus ----------

	private static String timeLeft(Listing l) {
		long ms = Math.max(0, l.expires - System.currentTimeMillis());
		long h = ms / 3_600_000L;
		long m = (ms / 60_000L) % 60;
		return h > 0 ? h + "h " + m + "min" : m + "min";
	}

	private static ItemStack display(Listing l, String footer) {
		ItemStack s = stack(l).copy();
		List<Component> lore = new ArrayList<>();
		ItemLore old = s.get(DataComponents.LORE);
		if (old != null) {
			lore.addAll(old.lines());
		}
		lore.add(ItemUtil.plain(" ", ChatFormatting.GRAY));
		lore.add(ItemUtil.plain("Vendeur : " + l.sellerName, ChatFormatting.YELLOW));
		lore.add(ItemUtil.plain("Prix : " + Economy.fmt(l.price), ChatFormatting.GOLD));
		lore.add(ItemUtil.plain("Temps restant : " + timeLeft(l), ChatFormatting.GRAY));
		if (!footer.isEmpty()) {
			lore.add(ItemUtil.plain(footer, ChatFormatting.GREEN));
		}
		s.set(DataComponents.LORE, new ItemLore(lore));
		return s;
	}

	public static void open(ServerPlayer p, int page, Sort sort, String query) {
		List<Listing> view = new ArrayList<>();
		String q = query == null ? null : query.toLowerCase(Locale.ROOT);
		for (Listing l : data.listings) {
			ItemStack s = stack(l);
			if (s.isEmpty()) {
				continue;
			}
			if (q != null && !ItemUtil.nameOf(s).toLowerCase(Locale.ROOT).contains(q)
					&& !ItemUtil.id(s.getItem()).toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			view.add(l);
		}
		switch (sort) {
			case CHEAP -> view.sort(Comparator.comparingLong((Listing l) -> l.price));
			case EXPENSIVE -> view.sort(Comparator.comparingLong((Listing l) -> l.price).reversed());
			default -> view.sort(Comparator.comparingLong((Listing l) -> l.created).reversed());
		}
		int pages = Math.max(1, (int) Math.ceil(view.size() / (double) PAGE));
		final int pg = Math.max(0, Math.min(page, pages - 1));
		String me = p.getUUID().toString();

		SimpleContainer c = new SimpleContainer(54);
		for (int i = 45; i < 54; i++) {
			c.setItem(i, ItemUtil.filler());
		}
		for (int i = 0; i < PAGE; i++) {
			int idx = pg * PAGE + i;
			if (idx < view.size()) {
				Listing l = view.get(idx);
				c.setItem(i, display(l, l.seller.equals(me) ? "(Ton annonce)" : "Clic pour acheter"));
			}
		}
		if (pg > 0) {
			c.setItem(45, ItemUtil.icon(Items.ARROW, 1, "Page precedente", ChatFormatting.YELLOW, null));
		}
		if (pg < pages - 1) {
			c.setItem(53, ItemUtil.icon(Items.ARROW, 1, "Page suivante", ChatFormatting.YELLOW, null));
		}
		c.setItem(46, ItemUtil.icon(Items.HOPPER, 1, "Tri : " + sort.label, ChatFormatting.AQUA,
				ItemUtil.lore(ItemUtil.plain("Clique pour changer", ChatFormatting.GRAY))));
		c.setItem(47, ItemUtil.icon(Items.CHEST, 1, "Mes annonces", ChatFormatting.GOLD, null));
		c.setItem(48, ItemUtil.icon(Items.COMPASS, 1, q == null ? "Recherche : /ah search <mot>" : "Recherche : " + query,
				ChatFormatting.GREEN, q == null ? null : ItemUtil.lore(ItemUtil.plain("Clique pour effacer", ChatFormatting.GRAY))));
		c.setItem(49, ItemUtil.icon(Items.GOLD_INGOT, 1, "Ton solde : " + Economy.fmt(Economy.bal(p.getUUID())), ChatFormatting.GOLD, null));
		int exp = expiredCount(p.getUUID());
		c.setItem(50, ItemUtil.icon(Items.ENDER_CHEST, 1, "Items expires : " + exp, ChatFormatting.LIGHT_PURPLE,
				exp > 0 ? ItemUtil.lore(ItemUtil.plain("Clique pour les recuperer", ChatFormatting.GRAY)) : null));

		Gui.open(p, Component.literal("Hotel des ventes (" + (pg + 1) + "/" + pages + ")"), 6, c, (pl, slot, btn, type) -> {
			if (slot < PAGE) {
				int idx = pg * PAGE + slot;
				if (idx >= view.size()) {
					return;
				}
				Listing l = view.get(idx);
				if (l.seller.equals(pl.getUUID().toString())) {
					Msg.info(pl, "C'est ton annonce : ouvre \"Mes annonces\" pour l'annuler.");
					return;
				}
				confirm(pl, l, () -> open(pl, pg, sort, query));
			} else if (slot == 45 && pg > 0) {
				open(pl, pg - 1, sort, query);
			} else if (slot == 53 && pg < pages - 1) {
				open(pl, pg + 1, sort, query);
			} else if (slot == 46) {
				open(pl, 0, sort.next(), query);
			} else if (slot == 47) {
				myListings(pl);
			} else if (slot == 48 && q != null) {
				open(pl, 0, sort, null);
			} else if (slot == 50 && exp > 0) {
				claimExpired(pl);
				open(pl, pg, sort, query);
			}
		});
	}

	private static void confirm(ServerPlayer p, Listing l, Runnable back) {
		SimpleContainer c = new SimpleContainer(27);
		for (int i = 0; i < 27; i++) {
			c.setItem(i, ItemUtil.filler());
		}
		c.setItem(13, display(l, ""));
		c.setItem(11, ItemUtil.icon(Items.LIME_STAINED_GLASS_PANE, 1, "ACHETER pour " + Economy.fmt(l.price), ChatFormatting.GREEN, null));
		c.setItem(15, ItemUtil.icon(Items.RED_STAINED_GLASS_PANE, 1, "Annuler", ChatFormatting.RED, null));
		Gui.open(p, Component.literal("Confirmer l'achat ?"), 3, c, (pl, slot, btn, type) -> {
			if (slot == 11) {
				buy(pl, l.id);
				back.run();
			} else if (slot == 15) {
				back.run();
			}
		});
	}

	public static void myListings(ServerPlayer p) {
		String me = p.getUUID().toString();
		List<Listing> mine = new ArrayList<>();
		for (Listing l : data.listings) {
			if (l.seller.equals(me) && !stack(l).isEmpty()) {
				mine.add(l);
			}
		}
		SimpleContainer c = new SimpleContainer(54);
		for (int i = 45; i < 54; i++) {
			c.setItem(i, ItemUtil.filler());
		}
		for (int i = 0; i < mine.size() && i < PAGE; i++) {
			c.setItem(i, display(mine.get(i), "Clic pour ANNULER l'annonce"));
		}
		c.setItem(49, ItemUtil.icon(Items.BARRIER, 1, "Retour", ChatFormatting.RED, null));
		Gui.open(p, Component.literal("Mes annonces (" + mine.size() + "/" + Config.get().ahMaxListings + ")"), 6, c, (pl, slot, btn, type) -> {
			if (slot < PAGE && slot < mine.size()) {
				cancel(pl, mine.get(slot).id);
				myListings(pl);
			} else if (slot == 49) {
				open(pl, 0, Sort.RECENT, null);
			}
		});
	}
}
