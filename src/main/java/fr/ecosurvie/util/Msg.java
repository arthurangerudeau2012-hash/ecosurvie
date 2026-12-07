package fr.ecosurvie.util;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Messages avec le prefixe [Eco]. */
public final class Msg {
	private Msg() {
	}

	public static Component make(String text, ChatFormatting color) {
		return Component.literal("[Eco] ").withStyle(ChatFormatting.GOLD).append(Component.literal(text).withStyle(color));
	}

	public static void ok(ServerPlayer p, String t) {
		p.displayClientMessage(make(t, ChatFormatting.GREEN), false);
	}

	public static void err(ServerPlayer p, String t) {
		p.displayClientMessage(make(t, ChatFormatting.RED), false);
	}

	public static void info(ServerPlayer p, String t) {
		p.displayClientMessage(make(t, ChatFormatting.YELLOW), false);
	}

	public static void bar(ServerPlayer p, String t, ChatFormatting c) {
		p.displayClientMessage(Component.literal(t).withStyle(c), true);
	}

	public static void src(CommandSourceStack s, String t, boolean ok) {
		s.sendSystemMessage(make(t, ok ? ChatFormatting.GREEN : ChatFormatting.RED));
	}

	public static void plainLine(CommandSourceStack s, String t, ChatFormatting c) {
		s.sendSystemMessage(Component.literal(t).withStyle(c));
	}
}
