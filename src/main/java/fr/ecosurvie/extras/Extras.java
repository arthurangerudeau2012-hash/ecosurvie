package fr.ecosurvie.extras;

import fr.ecosurvie.EcoSurvie;
import fr.ecosurvie.config.Config;
import fr.ecosurvie.economy.Economy;
import fr.ecosurvie.storage.Store;
import fr.ecosurvie.util.ItemUtil;
import fr.ecosurvie.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** /daily, /bounty et argent gagne en tuant des mobs. */
public final class Extras {
	public static class Data {
		public Map<String, Long> lastDaily = new HashMap<>();
		public Map<String, Integer> streak = new HashMap<>();
		public Map<String, Long> bounties = new HashMap<>();
	}

	private static Data data = new Data();
	private static final long DAY = 24L * 3_600_000L;

	private Extras() {
	}

	public static void load() {
		data = Store.load("extras.json", Data.class, Data::new);
		if (data.lastDaily == null) data.lastDaily = new HashMap<>();
		if (data.streak == null) data.streak = new HashMap<>();
		if (data.bounties == null) data.bounties = new HashMap<>();
	}

	public static void save() {
		Store.save("extras.json", data);
	}

	// ---------- /daily ----------

	public static void daily(ServerPlayer p) {
		Config cfg = Config.get();
		String id = p.getUUID().toString();
		long now = System.currentTimeMillis();
		Long last = data.lastDaily.get(id);
		if (last != null && now - last < DAY) {
			long rest = DAY - (now - last);
			Msg.err(p, "Tu as deja recupere ta recompense. Reviens dans " + (rest / 3_600_000L) + "h " + ((rest / 60_000L) % 60) + "min.");
			return;
		}
		int streak = (last != null && now - last < 2 * DAY) ? data.streak.getOrDefault(id, 0) + 1 : 1;
		int eff = Math.max(1, Math.min(streak, cfg.dailyMaxStreak));
		long cents = Economy.cents(cfg.dailyBase + cfg.dailyStep * (eff - 1));
		data.lastDaily.put(id, now);
		data.streak.put(id, streak);
		Economy.add(p.getUUID(), cents);
		Economy.record(p.getUUID(), "Recompense quotidienne : +" + Economy.fmt(cents) + " (serie " + streak + ")");
		Msg.ok(p, "Recompense quotidienne : +" + Economy.fmt(cents) + "  (serie : " + streak + " jour" + (streak > 1 ? "s" : "") + ")");
		if (eff < cfg.dailyMaxStreak) {
			Msg.info(p, "Reviens demain pour une recompense plus grosse !");
		}
		ItemUtil.sound(p, SoundEvents.PLAYER_LEVELUP);
	}

	// ---------- /bounty ----------

	public static void placeBounty(ServerPlayer p, String targetName, long cents) {
		UUID target = Economy.idByName(targetName);
		if (target == null) {
			Msg.err(p, "Joueur inconnu : " + targetName);
			return;
		}
		if (target.equals(p.getUUID())) {
			Msg.err(p, "Tu ne peux pas mettre une prime sur toi-meme.");
			return;
		}
		if (!Economy.take(p.getUUID(), cents)) {
			Msg.err(p, "Pas assez d'argent.");
			return;
		}
		data.bounties.merge(target.toString(), cents, Long::sum);
		Economy.record(p.getUUID(), "Prime posee sur " + Economy.name(target) + " : -" + Economy.fmt(cents));
		EcoSurvie.server.getPlayerList().broadcastSystemMessage(
				Msg.make(p.getGameProfile().name() + " a mis une prime de " + Economy.fmt(cents) + " sur " + Economy.name(target)
						+ " ! (total : " + Economy.fmt(data.bounties.get(target.toString())) + ")", ChatFormatting.GOLD), false);
	}

	public static void listBounties(CommandSourceStack src) {
		if (data.bounties.isEmpty()) {
			Msg.src(src, "Aucune prime en cours.", true);
			return;
		}
		Msg.src(src, "Primes en cours :", true);
		data.bounties.forEach((k, v) -> Msg.plainLine(src, " - " + Economy.nameOfKey(k) + " : " + Economy.fmt(v), ChatFormatting.YELLOW));
	}

	public static void onPlayerKill(ServerPlayer victim, ServerPlayer killer) {
		if (victim == killer) {
			return;
		}
		Long b = data.bounties.remove(victim.getUUID().toString());
		if (b == null || b <= 0) {
			return;
		}
		Economy.add(killer.getUUID(), b);
		Economy.record(killer.getUUID(), "Prime recuperee sur " + victim.getGameProfile().name() + " : +" + Economy.fmt(b));
		EcoSurvie.server.getPlayerList().broadcastSystemMessage(
				Msg.make(killer.getGameProfile().name() + " a recupere la prime de " + Economy.fmt(b) + " sur "
						+ victim.getGameProfile().name() + " !", ChatFormatting.GOLD), false);
	}

	// ---------- argent des mobs ----------

	public static void onMobKill(LivingEntity mob, ServerPlayer killer) {
		var key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
		Double reward = Config.get().mobRewards.get(key.getPath());
		if (reward == null || reward <= 0) {
			return;
		}
		long cents = Economy.cents(reward);
		Economy.add(killer.getUUID(), cents);
		killer.displayClientMessage(Component.literal("+" + Economy.fmt(cents)).withStyle(ChatFormatting.GREEN), true);
	}
}
