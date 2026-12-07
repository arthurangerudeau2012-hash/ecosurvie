package fr.ecosurvie;

import fr.ecosurvie.auction.Auction;
import fr.ecosurvie.commands.Cmd;
import fr.ecosurvie.config.Config;
import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.extras.Extras;
import fr.ecosurvie.shop.Shop;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EcoSurvie implements ModInitializer {
	public static final String ID = "ecosurvie";
	public static final Logger LOG = LoggerFactory.getLogger(ID);

	/** Serveur en cours (utilise pour les registres et les joueurs connectes). */
	public static MinecraftServer server;

	private int ticks = 0;

	@Override
	public void onInitialize() {
		Config.load();
		Economy.load();
		Auction.load();
		Extras.load();
		Shop.load();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> Cmd.register(dispatcher));

		ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> saveAll());

		ServerTickEvents.END_SERVER_TICK.register(s -> {
			ticks++;
			if (ticks % 600 == 0) {          // toutes les 30 s : annonces expirees
				Auction.tick(s);
			}
			if (ticks % 6000 == 0) {         // toutes les 5 min : sauvegarde auto
				saveAll();
			}
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
			ServerPlayer p = handler.getPlayer();
			Economy.onJoin(p);
			Auction.onJoin(p);
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (source.getEntity() instanceof ServerPlayer killer) {
				if (entity instanceof ServerPlayer victim) {
					Extras.onPlayerKill(victim, killer);
				} else {
					Extras.onMobKill(entity, killer);
				}
			}
		});

		LOG.info("Eco Survie charge !");
	}

	public static void saveAll() {
		Economy.save();
		Auction.save();
		Extras.save();
	}
}
