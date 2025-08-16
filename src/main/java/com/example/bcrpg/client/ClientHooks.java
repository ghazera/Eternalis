package com.example.bcrpg.client;

import com.example.bcrpg.network.ShowQuestToastS2C;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/**
 * Utilities côté client pour afficher un titre court + jouer un son
 * quand une quête est acceptée / terminée.
 *
 * Note: on évite les SystemToast Ids (mappings qui bougent selon version),
 * on utilise l’overlay message + son UI pour être 100% compatible 1.19.4.
 */
public final class ClientHooks {
    private ClientHooks() {}

    /**
     * Affiche un petit titre centré + joue un son UI.
     * Appelé depuis le handler du paquet ShowQuestToastS2C.
     */
    public static void showQuestToast(ShowQuestToastS2C.Type type, String questTitle) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;

        // Texte en haut de l’écran (fade comme les sous-titres d’advancements)
        Component head = switch (type) {
            case ACCEPTED -> Component.literal("Quête acceptée").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            case COMPLETED -> Component.literal("Quête terminée").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            default -> Component.literal("Quête").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
        };

        Component body = (questTitle == null || questTitle.isEmpty())
                ? Component.literal("")
                : Component.literal(" » ").append(Component.literal(questTitle).withStyle(ChatFormatting.YELLOW));

        // Affiche le message d’overlay (discret, centré, avec fondu)
        mc.gui.setOverlayMessage(head.copy().append(body), false);

        // Joue un son UI agréable (différent selon état)
        SoundEvent sfx = (type == ShowQuestToastS2C.Type.COMPLETED)
                ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE
                : SoundEvents.PLAYER_LEVELUP; // ACCEPTED

        mc.getSoundManager().play(SimpleSoundInstance.forUI(sfx, 1.0F));

        // Petit feedback action bar en plus (facultatif mais sympa)
        LocalPlayer player = mc.player;
        if (player != null) {
            Component action = (type == ShowQuestToastS2C.Type.COMPLETED)
                    ? Component.literal("Récompense disponible / accordée").withStyle(ChatFormatting.GOLD)
                    : Component.literal("Objectifs affichés dans le journal !").withStyle(ChatFormatting.AQUA);
            player.displayClientMessage(action, true);
        }
    }
}

