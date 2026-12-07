package fr.ecosurvie.economy;

import fr.ecosurvie.config.Config;
import fr.ecosurvie.storage.Store;
import fr.ecosurvie.util.Msg;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Soldes (en centimes, pour eviter les erreurs de virgule), noms connus, historique et gains en attente. */
public final class Economy {
	public static class Data {
		public Map<String, Long> balances = new HashMap<>();
		public Map<String, String> names = new HashMap<>();
		public Map<String, List<String>> history = new HashMap<>();
		/** Argent recu pendant que le joueur etait hors-ligne (ventes /ah). */
		public Map<String, Long> pending = new HashMap<>();
	}

	private static Data data = new Data();
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");

	private Economy() {
	}

	public static void load() {
		data = Store.load("economy.json", Data.class, Data::new);
		if (data.balances == null) data.balances = new HashMap<>();
		if (data.names == null) data.names = new HashMap<>();
		if (data.history == null) data.history = new HashMap<>();
		if (data.pending == null) data.pending = new HashMap<>();
	}

	public static void save() {
		Store.save("economy.json", data);
	}

	// ---------- outils ----------

	public static long cents(double amount) {
		return Math.round(amount * 100.0);
	}

	public static String fmt(long cents) {
		String s = String.format(Locale.US, "%,.2f", cents / 100.0);
		if (s.endsWith(".00")) {
			s = s.substring(0, s.length() - 3);
		}
		return s + Config.get().currencySymbol;
	}

	// ---------- comptes ----------

	/** A appeler a la connexion : cree le compte, memorise le nom, previent des gains hors-ligne. */
	public static void onJoin(ServerPlayer p) {
		String id = p.getUUID().toString();
		data.names.put(id, p.getGameProfile().name());
		if (!data.balances.containsKey(id)) {
			data.balances.put(id, cents(Config.get().startingMoney));
		}
		Long pend = data.pending.remove(id);
		if (pend != null && pend > 0) {
			Msg.ok(p, "Pendant ton absence, tu as gagne " + fmt(pend) + " grace a tes ventes a l'/ah !");
		}
	}

	public static long bal(UUID id) {
		return data.balances.getOrDefault(id.toString(), cents(Config.get().startingMoney));
	}

	public static void set(UUID id, long cents) {
		data.balances.put(id.toString(), Math.max(0, cents));
	}

	public static void add(UUID id, long cents) {
		set(id, bal(id) + cents);
	}

	/** Retire l'argent si le solde suffit. */
	public static boolean take(UUID id, long cents) {
		long b = bal(id);
		if (cents < 0 || b < cents) {
			return false;
		}
		set(id, b - cents);
		return true;
	}

	public static void addPending(UUID id, long cents) {
		data.pending.merge(id.toString(), cents, Long::sum);
	}

	public static String name(UUID id) {
		return data.names.getOrDefault(id.toString(), "?");
	}

	public static Collection<String> knownNames() {
		return new ArrayList<>(data.names.values());
	}

	/** Cherche un joueur connu (meme hors-ligne) par son pseudo, sans tenir compte des majuscules. */
	public static UUID idByName(String name) {
		for (Map.Entry<String, String> e : data.names.entrySet()) {
			if (e.getValue().equalsIgnoreCase(name)) {
				return UUID.fromString(e.getKey());
			}
		}
		return null;
	}

	public static List<Map.Entry<String, Long>> top(int n) {
		List<Map.Entry<String, Long>> l = new ArrayList<>(data.balances.entrySet());
		l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
		return l.subList(0, Math.min(n, l.size()));
	}

	public static String nameOfKey(String uuidKey) {
		return data.names.getOrDefault(uuidKey, "?");
	}

	// ---------- historique ----------

	public static void record(UUID id, String text) {
		List<String> h = data.history.computeIfAbsent(id.toString(), k -> new ArrayList<>());
		h.add(0, LocalDateTime.now().format(TIME) + "  " + text);
		while (h.size() > 10) {
			h.remove(h.size() - 1);
		}
		Store.log(name(id) + " : " + text);
	}

	public static List<String> history(UUID id) {
		return data.history.getOrDefault(id.toString(), List.of());
	}
}
