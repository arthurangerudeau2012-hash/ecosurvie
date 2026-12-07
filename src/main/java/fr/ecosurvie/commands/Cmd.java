package fr.ecosurvie.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.ecosurvie.auction.Auction;
import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.extras.Extras;
import fr.ecosurvie.shop.Sell;
import fr.ecosurvie.shop.Shop;
import fr.ecosurvie.shop.ShopGui;
import fr.ecosurvie.util.ItemUtil;
import fr.ecosurvie.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** Toutes les commandes du mod. */
public final class Cmd {
	private static final SuggestionProvider<CommandSourceStack> NAMES =
			(ctx, builder) -> SharedSuggestionProvider.suggest(Economy.knownNames(), builder);

	private Cmd() {
	}

	/** Operateur (niveau 2) ou console. */
	private static boolean isAdmin(CommandSourceStack s) {
		return s.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(2)));
	}

	private static ServerPlayer player(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		return c.getSource().getPlayerOrException();
	}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		// /balance /bal /money [joueur]
		for (String n : List.of("balance", "bal", "money")) {
			d.register(literal(n)
					.executes(c -> balance(c.getSource(), null))
					.then(argument("joueur", StringArgumentType.word()).suggests(NAMES)
							.executes(c -> balance(c.getSource(), StringArgumentType.getString(c, "joueur")))));
		}

		// /pay <joueur> <montant>
		d.register(literal("pay")
				.then(argument("joueur", StringArgumentType.word()).suggests(NAMES)
						.then(argument("montant", DoubleArgumentType.doubleArg(0.01))
								.executes(c -> pay(player(c), StringArgumentType.getString(c, "joueur"), DoubleArgumentType.getDouble(c, "montant"))))));

		// /baltop
		d.register(literal("baltop").executes(c -> baltop(c.getSource())));

		// /eco give|take|set <joueur> <montant>   (OP)
		LiteralArgumentBuilder<CommandSourceStack> eco = literal("eco").requires(Cmd::isAdmin);
		for (String mode : List.of("give", "take", "set")) {
			eco.then(literal(mode).then(argument("joueur", StringArgumentType.word()).suggests(NAMES)
					.then(argument("montant", DoubleArgumentType.doubleArg(0))
							.executes(c -> eco(c.getSource(), mode, StringArgumentType.getString(c, "joueur"), DoubleArgumentType.getDouble(c, "montant"))))));
		}
		d.register(eco);

		// /sell [hand|all]
		d.register(literal("sell")
				.executes(c -> {
					Sell.openDeposit(player(c));
					return 1;
				})
				.then(literal("hand").executes(c -> {
					Sell.hand(player(c));
					return 1;
				}))
				.then(literal("all").executes(c -> {
					Sell.all(player(c));
					return 1;
				})));

		// /worth
		d.register(literal("worth").executes(c -> worth(player(c))));

		// /shop [reload]
		d.register(literal("shop")
				.executes(c -> {
					ShopGui.openMain(player(c));
					return 1;
				})
				.then(literal("reload").requires(Cmd::isAdmin).executes(c -> {
					Shop.load();
					Msg.src(c.getSource(), "Boutique rechargee (shop.json et sellprices.json).", true);
					return 1;
				})));

		// /ah ...
		d.register(literal("ah")
				.executes(c -> {
					Auction.open(player(c), 0, Auction.Sort.RECENT, null);
					return 1;
				})
				.then(literal("sell").then(argument("prix", DoubleArgumentType.doubleArg(0.01))
						.executes(c -> {
							Auction.sell(player(c), DoubleArgumentType.getDouble(c, "prix"), null);
							return 1;
						})
						.then(argument("quantite", IntegerArgumentType.integer(1))
								.executes(c -> {
									Auction.sell(player(c), DoubleArgumentType.getDouble(c, "prix"), IntegerArgumentType.getInteger(c, "quantite"));
									return 1;
								}))))
				.then(literal("mylistings").executes(c -> {
					Auction.myListings(player(c));
					return 1;
				}))
				.then(literal("expired").executes(c -> {
					Auction.claimExpired(player(c));
					return 1;
				}))
				.then(literal("search").then(argument("mot", StringArgumentType.greedyString()).executes(c -> {
					Auction.open(player(c), 0, Auction.Sort.RECENT, StringArgumentType.getString(c, "mot"));
					return 1;
				}))));

		// /daily
		d.register(literal("daily").executes(c -> {
			Extras.daily(player(c));
			return 1;
		}));

		// /bounty <joueur> <montant> | /bounty list
		d.register(literal("bounty")
				.then(literal("list").executes(c -> {
					Extras.listBounties(c.getSource());
					return 1;
				}))
				.then(argument("joueur", StringArgumentType.word()).suggests(NAMES)
						.then(argument("montant", DoubleArgumentType.doubleArg(0.01))
								.executes(c -> {
									Extras.placeBounty(player(c), StringArgumentType.getString(c, "joueur"), Economy.cents(DoubleArgumentType.getDouble(c, "montant")));
									return 1;
								}))));

		// /transactions
		d.register(literal("transactions").executes(c -> transactions(player(c))));
	}

	// ---------- implementations ----------

	private static int balance(CommandSourceStack src, String name) throws CommandSyntaxException {
		if (name == null) {
			ServerPlayer p = src.getPlayerOrException();
			Msg.src(src, "Ton solde : " + Economy.fmt(Economy.bal(p.getUUID())), true);
			return 1;
		}
		UUID id = Economy.idByName(name);
		if (id == null) {
			Msg.src(src, "Joueur inconnu : " + name, false);
			return 0;
		}
		Msg.src(src, "Solde de " + Economy.name(id) + " : " + Economy.fmt(Economy.bal(id)), true);
		return 1;
	}

	private static int pay(ServerPlayer p, String name, double amount) {
		UUID target = Economy.idByName(name);
		if (target == null) {
			Msg.err(p, "Joueur inconnu : " + name);
			return 0;
		}
		if (target.equals(p.getUUID())) {
			Msg.err(p, "Tu ne peux pas te payer toi-meme.");
			return 0;
		}
		long cents = Economy.cents(amount);
		if (cents <= 0) {
			Msg.err(p, "Montant invalide.");
			return 0;
		}
		if (!Economy.take(p.getUUID(), cents)) {
			Msg.err(p, "Pas assez d'argent (solde : " + Economy.fmt(Economy.bal(p.getUUID())) + ").");
			return 0;
		}
		Economy.add(target, cents);
		Economy.record(p.getUUID(), "Paiement a " + Economy.name(target) + " : -" + Economy.fmt(cents));
		Economy.record(target, "Paiement de " + p.getGameProfile().name() + " : +" + Economy.fmt(cents));
		Msg.ok(p, "Tu as envoye " + Economy.fmt(cents) + " a " + Economy.name(target) + ".");
		ServerPlayer tp = p.level().getServer().getPlayerList().getPlayer(target);
		if (tp != null) {
			Msg.ok(tp, p.getGameProfile().name() + " t'a envoye " + Economy.fmt(cents) + " !");
		} else {
			Economy.addPending(target, cents);
		}
		return 1;
	}

	private static int baltop(CommandSourceStack src) {
		Msg.src(src, "--- Les plus riches ---", true);
		int i = 1;
		for (Map.Entry<String, Long> e : Economy.top(10)) {
			Msg.plainLine(src, i++ + ". " + Economy.nameOfKey(e.getKey()) + " : " + Economy.fmt(e.getValue()), ChatFormatting.YELLOW);
		}
		return 1;
	}

	private static int eco(CommandSourceStack src, String mode, String name, double amount) {
		UUID id = Economy.idByName(name);
		if (id == null) {
			Msg.src(src, "Joueur inconnu : " + name, false);
			return 0;
		}
		long cents = Economy.cents(amount);
		switch (mode) {
			case "give" -> Economy.add(id, cents);
			case "take" -> Economy.set(id, Economy.bal(id) - cents);
			default -> Economy.set(id, cents);
		}
		Economy.record(id, "Admin (" + mode + " " + Economy.fmt(cents) + ")");
		Msg.src(src, "Nouveau solde de " + Economy.name(id) + " : " + Economy.fmt(Economy.bal(id)), true);
		return 1;
	}

	private static int worth(ServerPlayer p) {
		ItemStack s = p.getMainHandItem();
		if (s.isEmpty()) {
			Msg.err(p, "Tu n'as rien en main.");
			return 0;
		}
		long u = Sell.unitCents(s);
		if (u < 0) {
			Msg.info(p, ItemUtil.nameOf(s) + " n'est pas vendable au serveur (utilise /ah pour le vendre aux joueurs).");
			return 0;
		}
		Msg.ok(p, ItemUtil.nameOf(s) + " : " + Economy.fmt(u) + " l'unite, " + Economy.fmt(u * s.getCount()) + " pour " + s.getCount() + ".");
		return 1;
	}

	private static int transactions(ServerPlayer p) {
		List<String> h = Economy.history(p.getUUID());
		if (h.isEmpty()) {
			Msg.info(p, "Aucune transaction pour le moment.");
			return 1;
		}
		Msg.ok(p, "Tes dernieres operations :");
		for (String line : h) {
			p.displayClientMessage(ItemUtil.plain(" " + line, ChatFormatting.GRAY), false);
		}
		return 1;
	}
}
