package com.example.bcrpg.xp;

import com.example.bcrpg.ranks.LevelsState;
import com.example.bcrpg.ranks.LevelsState.LevelEntry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Commandes: /level (alias /lvl, /niveau)
 *  - /level : affiche XP, rang actuel, prochain rang et barre de progression
 *  - /level top : classement des joueurs en ligne
 */
public final class RpgXpCommand {

    private static final char THOUSANDS_SEP = ' '; // éviter U+202F (NNBSP)

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("level")
                        .executes(RpgXpCommand::self)
                        .then(Commands.literal("top").executes(RpgXpCommand::top))
        );
        dispatcher.register(Commands.literal("lvl").redirect(dispatcher.getRoot().getChild("level")));
        dispatcher.register(Commands.literal("niveau").redirect(dispatcher.getRoot().getChild("level")));
    }

    // /level
    private static int self(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer sp;
        try {
            sp = ctx.getSource().getPlayerOrException();
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }

        long xp = sp.getCapability(RpgXpCapability.RPG_XP_CAP).map(d -> d.get()).orElse(0L);

        LevelsState state = LevelsState.get();
        LevelEntry current = bestForXp(state.levels, xp).orElse(null);
        LevelEntry next = nextAfter(state.levels, current).orElse(null);

        MutableComponent head = Component.literal("=== ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Niveau & XP").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" ===").withStyle(ChatFormatting.GRAY));
        ctx.getSource().sendSuccess(head, false);

        MutableComponent xpLine = Component.literal("XP: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(fmtXp(xp)).withStyle(ChatFormatting.AQUA));
        ctx.getSource().sendSuccess(xpLine, false);

        if (current != null) {
            ctx.getSource().sendSuccess(
                    Component.literal("Rang: ").withStyle(ChatFormatting.GRAY)
                            .append(coloredRankLabel(current)),
                    false
            );
        }

        if (next != null) {
            long curMin = current != null ? current.min_xp : 0L;
            long need = Math.max(0, next.min_xp - xp);
            long span = Math.max(1, next.min_xp - curMin);
            double pct = Math.max(0, Math.min(1.0, (xp - curMin) / (double) span));

            MutableComponent nextLine = Component.literal("Prochain: ").withStyle(ChatFormatting.GRAY)
                    .append(coloredRankLabel(next))
                    .append(Component.literal("  (" + fmtXp(need) + " XP restants)").withStyle(ChatFormatting.DARK_GRAY));
            ctx.getSource().sendSuccess(nextLine, false);

            ctx.getSource().sendSuccess(progressBar(pct, 26), false);
        } else {
            ctx.getSource().sendSuccess(Component.literal("Tu as atteint le rang maximal.").withStyle(ChatFormatting.GREEN), false);
        }

        return 1;
    }

    // /level top
    private static int top(CommandContext<CommandSourceStack> ctx) {
        List<ServerPlayer> players = new ArrayList<>(ctx.getSource().getServer().getPlayerList().getPlayers());
        players.sort(Comparator.comparingLong((ServerPlayer p) ->
                p.getCapability(RpgXpCapability.RPG_XP_CAP).map(d -> d.get()).orElse(0L)).reversed());

        LevelsState state = LevelsState.get();

        MutableComponent head = Component.literal("=== ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Classement XP (en ligne)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" ===").withStyle(ChatFormatting.GRAY));
        ctx.getSource().sendSuccess(head, false);

        int rank = 1;
        for (ServerPlayer p : players) {
            if (rank > 10) break;
            long xp = p.getCapability(RpgXpCapability.RPG_XP_CAP).map(d -> d.get()).orElse(0L);
            LevelEntry cur = bestForXp(state.levels, xp).orElse(null);
            MutableComponent line = Component.literal("#" + rank + " ").withStyle(ChatFormatting.DARK_AQUA)
                    .append(Component.literal(p.getGameProfile().getName()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" "))
                    .append(cur != null ? coloredRankLabel(cur) : Component.literal("[SANS RANG]").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(fmtXp(xp) + " XP").withStyle(ChatFormatting.AQUA));
            ctx.getSource().sendSuccess(line, false);
            rank++;
        }
        if (players.isEmpty()) {
            ctx.getSource().sendSuccess(Component.literal("Personne en ligne.").withStyle(ChatFormatting.DARK_GRAY), false);
        }
        return 1;
    }

    /* ==== Helpers ==== */

    private static Optional<LevelEntry> bestForXp(List<LevelEntry> levels, long xp) {
        return levels.stream().filter(l -> xp >= l.min_xp).max(Comparator.comparingLong(l -> l.min_xp));
    }

    private static Optional<LevelEntry> nextAfter(List<LevelEntry> levels, LevelEntry cur) {
        if (cur == null) return levels.stream().min(Comparator.comparingLong(l -> l.min_xp));
        return levels.stream().filter(l -> l.min_xp > cur.min_xp).min(Comparator.comparingLong(l -> l.min_xp));
    }

    private static MutableComponent coloredRankLabel(LevelEntry e) {
        String label = e.label_fr != null ? e.label_fr : (e.key != null ? "[" + e.key.toUpperCase(Locale.ROOT) + "]" : "[RANK]");
        if (e.gradient != null && !e.gradient.isEmpty()) return gradientText(label, e.gradient);
        if (e.color_hex != null && !e.color_hex.isBlank()) {
            Integer rgb = parseHex(e.color_hex.trim());
            if (rgb != null) return Component.literal(label).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
        }
        return Component.literal(label).withStyle(ChatFormatting.AQUA);
    }

    private static MutableComponent gradientText(String text, List<String> hexList) {
        MutableComponent out = Component.empty();
        if (hexList == null || hexList.isEmpty()) return Component.literal(text);
        int n = text.length();
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            String hex = hexList.get(Math.min(i, hexList.size() - 1));
            Integer rgb = parseHex(hex);
            out.append(Component.literal(String.valueOf(c))
                    .setStyle(rgb == null ? Style.EMPTY : Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    private static Integer parseHex(String s) {
        String x = s.startsWith("#") ? s.substring(1) : s;
        if (x.length() == 3) { char r = x.charAt(0), g = x.charAt(1), b = x.charAt(2); x = ""+r+r+g+g+b+b; }
        try { return (int) Long.parseLong(x, 16); } catch (Exception ignored) { return null; }
    }

    private static String fmtXp(long n) {
        String s = Long.toString(n);
        StringBuilder out = new StringBuilder(s.length() + s.length()/3);
        for (int i = 0, len = s.length(); i < len; i++) {
            if (i > 0 && ((len - i) % 3 == 0)) out.append(THOUSANDS_SEP);
            out.append(s.charAt(i));
        }
        return out.toString();
    }

    private static MutableComponent progressBar(double pct, int width) {
        int filled = (int) Math.round(pct * width);
        StringBuilder sb = new StringBuilder(width);
        for (int i = 0; i < width; i++) sb.append(i < filled ? '█' : '░');
        return Component.literal(sb.toString()).withStyle(pct >= 1.0 ? ChatFormatting.GREEN : ChatFormatting.AQUA);
    }
}

