package fr.ecosurvie.shop;

import java.util.Locale;

/** Genere shop.json et sellprices.json par defaut (modifiables ensuite a la main). */
final class DefaultShop {
	private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};

	private DefaultShop() {
	}

	private static Shop.Category cat(Shop.ShopFile f, String id, String name, String icon, String color) {
		Shop.Category c = new Shop.Category();
		c.id = id;
		c.name = name;
		c.icon = icon;
		c.color = color;
		f.categories.add(c);
		return c;
	}

	/** Format : "item:prix" (sans le "minecraft:"). */
	private static void add(Shop.Category c, String... defs) {
		for (String d : defs) {
			int i = d.lastIndexOf(':');
			Shop.Entry e = new Shop.Entry();
			e.id = "minecraft:" + d.substring(0, i);
			e.price = Double.parseDouble(d.substring(i + 1));
			c.items.add(e);
		}
	}

	static Shop.ShopFile shop() {
		Shop.ShopFile f = new Shop.ShopFile();

		Shop.Category blocs = cat(f, "blocs", "Blocs", "minecraft:bricks", "gold");
		add(blocs, "stone:8", "cobblestone:5", "stone_bricks:10", "smooth_stone:10", "andesite:8", "diorite:8", "granite:8",
				"deepslate:10", "cobbled_deepslate:8", "deepslate_bricks:12", "tuff:8", "calcite:12", "dripstone_block:10",
				"dirt:3", "grass_block:8", "coarse_dirt:5", "podzol:10", "mud:5", "clay:15", "gravel:6", "sand:8", "red_sand:8",
				"sandstone:10", "red_sandstone:10", "bricks:25", "glass:12", "glass_pane:4", "terracotta:20",
				"oak_planks:6", "spruce_planks:6", "birch_planks:6", "jungle_planks:6", "acacia_planks:6", "dark_oak_planks:6",
				"mangrove_planks:6", "cherry_planks:6", "bamboo_planks:6", "crimson_planks:8", "warped_planks:8",
				"oak_log:20", "spruce_log:20", "birch_log:20", "jungle_log:20", "acacia_log:20", "dark_oak_log:20",
				"mangrove_log:20", "cherry_log:20", "oak_slab:3", "oak_stairs:9", "oak_fence:8", "oak_door:15", "ladder:10",
				"cobblestone_wall:6", "netherrack:4", "nether_bricks:15", "blackstone:8", "basalt:8", "end_stone:15",
				"end_stone_bricks:18", "purpur_block:30", "prismarine:20", "sea_lantern:60", "glowstone:40", "quartz_block:60",
				"obsidian:150", "crying_obsidian:250", "snow_block:10", "ice:15", "packed_ice:40", "blue_ice:120",
				"moss_block:20", "amethyst_block:80", "bookshelf:120", "honey_block:80", "slime_block:100", "sponge:100",
				"lantern:40", "torch:4", "scaffolding:12", "bamboo:4", "iron_door:90",
				"iron_block:360", "gold_block:540", "diamond_block:2700", "emerald_block:1350", "copper_block:150");
		for (String c : COLORS) {
			add(blocs, c + "_wool:15", c + "_concrete:25", c + "_terracotta:20", c + "_stained_glass:15");
		}

		Shop.Category food = cat(f, "nourriture", "Nourriture", "minecraft:cooked_beef", "red");
		add(food, "bread:15", "apple:10", "baked_potato:8", "cooked_beef:20", "cooked_porkchop:20", "cooked_chicken:15",
				"cooked_mutton:18", "cooked_salmon:18", "cooked_cod:15", "cooked_rabbit:15", "carrot:5", "potato:5",
				"beetroot:5", "melon_slice:4", "sweet_berries:5", "glow_berries:8", "cookie:5", "pumpkin_pie:25", "cake:60",
				"golden_carrot:60", "golden_apple:250", "enchanted_golden_apple:5000", "mushroom_stew:15", "rabbit_stew:40",
				"beetroot_soup:20", "honey_bottle:25", "dried_kelp:3", "milk_bucket:25", "chorus_fruit:20");

		Shop.Category pvp = cat(f, "pvp", "PvP", "minecraft:diamond_sword", "dark_red");
		add(pvp, "stone_sword:40", "iron_sword:150", "golden_sword:100", "diamond_sword:800", "netherite_sword:3500",
				"iron_axe:150", "diamond_axe:700", "netherite_axe:3400", "bow:150", "crossbow:200", "arrow:2.5",
				"spectral_arrow:6", "trident:2500", "shield:100", "ender_pearl:120", "totem_of_undying:2500",
				"golden_apple:250", "fire_charge:20", "cobweb:15", "flint_and_steel:30", "wind_charge:40",
				"leather_helmet:40", "leather_chestplate:65", "leather_leggings:55", "leather_boots:35",
				"chainmail_helmet:120", "chainmail_chestplate:200", "chainmail_leggings:170", "chainmail_boots:100",
				"iron_helmet:200", "iron_chestplate:320", "iron_leggings:280", "iron_boots:160",
				"diamond_helmet:600", "diamond_chestplate:1000", "diamond_leggings:900", "diamond_boots:500",
				"netherite_helmet:3500", "netherite_chestplate:5500", "netherite_leggings:5000", "netherite_boots:3000",
				"turtle_helmet:400", "tnt:200", "lava_bucket:90");

		Shop.Category tools = cat(f, "outils", "Outils & Ressources", "minecraft:diamond_pickaxe", "aqua");
		add(tools, "wooden_pickaxe:15", "stone_pickaxe:30", "iron_pickaxe:130", "golden_pickaxe:90", "diamond_pickaxe:700",
				"netherite_pickaxe:3400", "iron_shovel:50", "diamond_shovel:350", "iron_hoe:80", "diamond_hoe:500",
				"shears:60", "fishing_rod:50", "coal:10", "charcoal:8", "raw_iron:25", "iron_ingot:40", "iron_nugget:5",
				"raw_gold:35", "gold_ingot:60", "gold_nugget:7", "raw_copper:10", "copper_ingot:15", "diamond:300",
				"emerald:150", "lapis_lazuli:12", "redstone:8", "quartz:15", "amethyst_shard:20", "netherite_scrap:700",
				"netherite_ingot:3000", "stick:2", "string:5", "leather:8", "paper:4", "book:25", "feather:4", "flint:5",
				"bone:5", "gunpowder:20", "slime_ball:15", "blaze_rod:50", "ghast_tear:100", "nether_star:10000");

		Shop.Category farm = cat(f, "agriculture", "Agriculture", "minecraft:wheat", "green");
		add(farm, "wheat_seeds:3", "beetroot_seeds:3", "melon_seeds:5", "pumpkin_seeds:5", "wheat:8", "carrot:5", "potato:5",
				"sugar_cane:6", "cactus:6", "kelp:4", "cocoa_beans:8", "nether_wart:15", "bone_meal:3", "pumpkin:12",
				"melon:20", "hay_block:60", "lily_pad:8", "vine:5", "sugar:5", "egg:4", "composter:30",
				"oak_sapling:10", "spruce_sapling:10", "birch_sapling:10", "jungle_sapling:10", "acacia_sapling:10",
				"dark_oak_sapling:10", "cherry_sapling:10", "mangrove_propagule:10",
				"sunflower:6", "dandelion:3", "poppy:3", "cornflower:4", "lilac:5", "rose_bush:5",
				"cow_spawn_egg:200", "sheep_spawn_egg:200", "pig_spawn_egg:200", "chicken_spawn_egg:150",
				"horse_spawn_egg:800", "cat_spawn_egg:400", "wolf_spawn_egg:500", "rabbit_spawn_egg:300");

		Shop.Category redstone = cat(f, "redstone", "Redstone", "minecraft:redstone", "red");
		add(redstone, "redstone:8", "redstone_torch:10", "redstone_block:80", "redstone_lamp:50", "repeater:40", "comparator:70",
				"piston:60", "sticky_piston:80", "observer:60", "hopper:120", "dropper:50", "dispenser:60", "lever:6",
				"stone_button:5", "stone_pressure_plate:10", "tripwire_hook:20", "daylight_detector:80", "note_block:30",
				"target:40", "lightning_rod:50", "sculk_sensor:100", "rail:10", "powered_rail:40", "detector_rail:30",
				"activator_rail:30", "minecart:60", "chest_minecart:80", "hopper_minecart:200", "tnt_minecart:270", "tnt:200");

		Shop.Category misc = cat(f, "misc", "Misc", "minecraft:compass", "light_purple");
		add(misc, "compass:80", "clock:90", "map:60", "lead:30", "name_tag:300", "saddle:500", "elytra:8000",
				"shulker_box:1500", "beacon:15000", "ender_chest:1500", "chest:20", "barrel:20", "crafting_table:10",
				"furnace:15", "blast_furnace:100", "smoker:70", "anvil:400", "enchanting_table:1200", "brewing_stand:150",
				"bucket:50", "water_bucket:55", "lava_bucket:90", "experience_bottle:100", "white_bed:50", "red_bed:50",
				"blue_bed:50", "lectern:60", "grindstone:40", "stonecutter:40", "loom:30", "cartography_table:30",
				"smithing_table:30", "fletching_table:30", "jukebox:400", "spyglass:60", "glass_bottle:5",
				"firework_rocket:15", "painting:20", "item_frame:20", "glow_item_frame:40", "flower_pot:10",
				"ender_eye:150", "end_crystal:800", "lodestone:400");
		return f;
	}

	/** Prix de vente par defaut = 40 % du prix d'achat + quelques loots de mobs. */
	static Shop.SellFile sell(Shop.ShopFile shop) {
		Shop.SellFile s = new Shop.SellFile();
		for (Shop.Category c : shop.categories) {
			for (Shop.Entry e : c.items) {
				double p = Math.round(e.price * 0.4 * 100.0) / 100.0;
				if (p > 0) {
					s.prices.putIfAbsent(e.id, p);
				}
			}
		}
		String[] extra = {"rotten_flesh:1", "spider_eye:3", "ink_sac:4", "glow_ink_sac:8", "rabbit_hide:3", "rabbit_foot:25",
				"phantom_membrane:20", "prismarine_shard:8", "prismarine_crystals:10", "nautilus_shell:150", "pufferfish:6",
				"beef:6", "porkchop:6", "chicken:4", "mutton:5", "rabbit:5", "cod:4", "salmon:5", "poisonous_potato:1",
				"shulker_shell:100", "echo_shard:100", "heart_of_the_sea:500", "magma_cream:15", "glowstone_dust:5",
				"blaze_powder:25", "dirt:1", "cobbled_deepslate:3", "granite:3", "diorite:3", "andesite:3"};
		for (String d : extra) {
			int i = d.lastIndexOf(':');
			s.prices.putIfAbsent("minecraft:" + d.substring(0, i).toLowerCase(Locale.ROOT), Double.parseDouble(d.substring(i + 1)));
		}
		return s;
	}
}
