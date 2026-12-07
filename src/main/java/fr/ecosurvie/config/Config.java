package fr.ecosurvie.config;

import fr.ecosurvie.storage.Store;

import java.util.LinkedHashMap;
import java.util.Map;

/** config/ecosurvie/config.json */
public class Config {
	public double startingMoney = 500;
	public String currencySymbol = "$";

	public int ahMaxListings = 5;
	public int ahDurationHours = 72;
	public double ahMaxPrice = 10_000_000;

	/** /sell all ignore la barre d'acces rapide (hotbar) si true. */
	public boolean sellAllSkipHotbar = true;

	public double dailyBase = 100;
	public double dailyStep = 25;
	public int dailyMaxStreak = 7;

	/** Nom court du mob (ex: "zombie") -> argent gagne. */
	public Map<String, Double> mobRewards = defaultMobs();

	private static Config current = new Config();

	public static Config get() {
		return current;
	}

	public static void load() {
		current = Store.load("config.json", Config.class, Config::new);
		if (current.mobRewards == null) {
			current.mobRewards = defaultMobs();
		}
		if (current.currencySymbol == null) {
			current.currencySymbol = "$";
		}
	}

	private static Map<String, Double> defaultMobs() {
		Map<String, Double> m = new LinkedHashMap<>();
		String[] s = {
				"zombie:3", "zombie_villager:3", "husk:3", "drowned:3", "skeleton:3", "stray:3", "bogged:3",
				"spider:3", "cave_spider:3", "silverfish:1", "endermite:2", "slime:2", "magma_cube:3",
				"creeper:5", "witch:8", "phantom:5", "vex:3", "pillager:5", "vindicator:8", "evoker:15",
				"ravager:25", "guardian:6", "elder_guardian:100", "enderman:10", "blaze:8", "ghast:10",
				"wither_skeleton:10", "piglin_brute:15", "hoglin:8", "zoglin:8", "shulker:10", "breeze:8",
				"creaking:10", "warden:300", "wither:500", "ender_dragon:1000"
		};
		for (String e : s) {
			String[] p = e.split(":");
			m.put(p[0], Double.parseDouble(p[1]));
		}
		return m;
	}
}
