package com.example.bcrpg.ranks;

import com.example.bcrpg.BCRpg;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Comparator;
import java.util.Objects;

/**
 * Applique le préfixe de rank au joueur selon son XP RPG.
 * Utilise LevelsState (chargé depuis levels.json via DataReloadEvents).
 */
public class RankManager {

    /**
     * Applique/actualise le préfixe d'équipe (scoreboard) en fonction de l'XP.
     * @param sp joueur serveur
     * @param xp XP RPG courant (long)
     */
    public static void applyRankPrefix(ServerPlayer sp, long xp) {
        LevelsState state = LevelsState.get();
        if (state == null || state.levels == null || state.levels.isEmpty()) {
            clearPrefix(sp);
            return;
        }

        // Cherche le meilleur palier atteint (min_xp le plus grand <= xp)
        LevelsState.LevelEntry best = state.levels.stream()
                .filter(l -> xp >= l.min_xp)
                .max(Comparator.comparingLong(l -> l.min_xp))
                .orElse(null);

        if (best == null) {
            clearPrefix(sp);
            return;
        }

        // Team par rang : "bc_rpg_rank_<key>" (on tronque au cas où)
        String rawTeamName = "bc_rpg_rank_" + (best.key == null ? "unknown" : best.key);
        String teamName = rawTeamName.length() > 32 ? rawTeamName.substring(0, 32) : rawTeamName;

        Scoreboard board = sp.getScoreboard();
        PlayerTeam team = board.getPlayerTeam(teamName); // << 1.19.4 : c'est getPlayerTeam
        if (team == null) {
            team = board.addPlayerTeam(teamName);
            // Options par défaut sûres
            team.setAllowFriendlyFire(true);
            team.setSeeFriendlyInvisibles(false);
            team.setCollisionRule(PlayerTeam.CollisionRule.PUSH_OTHER_TEAMS);
        }

        // Libellé affiché: [TITRE] (sans espace interne) + espace après
        String baseLabel = (best.label_fr != null && !best.label_fr.isBlank())
                ? best.label_fr
                : (best.label_en != null && !best.label_en.isBlank() ? best.label_en : (best.key != null ? best.key.toUpperCase() : "RANG"));

        String bracketed = "[" + baseLabel + "] ";

        // Couleur : si gradient présent, 1ère couleur pour le prefix scoreboard.
        TextColor color = null;
        if (best.gradient != null && !best.gradient.isEmpty()) {
            Integer c = parseHex(best.gradient.get(0));
            if (c != null) color = TextColor.fromRgb(c);
        }
        if (color == null && best.color_hex != null) {
            Integer c = parseHex(best.color_hex);
            if (c != null) color = TextColor.fromRgb(c);
        }

        Component prefix = Component.literal(bracketed)
                .setStyle(color != null ? Style.EMPTY.withColor(color) : Style.EMPTY.withColor(ChatFormatting.WHITE));

        team.setPlayerPrefix(prefix);

        // S'assure que le joueur est bien dans la bonne team
        PlayerTeam current = board.getPlayersTeam(sp.getScoreboardName());
        if (!Objects.equals(current, team)) {
            if (current != null && current.getName().startsWith("bc_rpg_rank_")) {
                board.removePlayerFromTeam(sp.getScoreboardName(), current);
            }
            board.addPlayerToTeam(sp.getScoreboardName(), team);
        }

        BCRpg.LOG.debug("Rank prefix applied: {} -> {}", sp.getGameProfile().getName(), best.key);
    }

    /**
     * Supprime le préfixe s’il n’y a pas de niveau valide.
     */
    private static void clearPrefix(ServerPlayer sp) {
        Scoreboard board = sp.getScoreboard();
        PlayerTeam current = board.getPlayersTeam(sp.getScoreboardName());
        if (current != null && current.getName().startsWith("bc_rpg_rank_")) {
            board.removePlayerFromTeam(sp.getScoreboardName(), current);
        }
    }

    /**
     * Convertit "#RRGGBB" en int, null si invalide.
     */
    private static Integer parseHex(String hex) {
        if (hex == null) return null;
        String s = hex.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() != 6) return null;
        try {
            return Integer.parseInt(s, 16);
        } catch (Exception ignored) {
            return null;
        }
    }
}

