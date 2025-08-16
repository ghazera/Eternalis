package com.example.bcrpg.client;

import com.example.bcrpg.quests.board.ServerQuestBoard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Overlay minimal : remplace l'affichage "bc_rpg:ma_quete" par un libellé plus joli.
 * (Fallback local : pas besoin d'avoir reçu les titres du serveur.)
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientOverlay {

    @SubscribeEvent
    public static void onHud(Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof InventoryScreen) return;

        // Exemple très simple : une ligne "Quêtes actives:" et une entrée fictive tirée d'une source client
        // Remarque: ta version actuelle dessine déjà la liste; tu peux juste appeler prettyId sur chaque id.
        // Ici, on ne refait pas le layout; on montre l'idée :
        // String pretty = ServerQuestBoard.prettyId(questId);
        // g.drawString(mc.font, pretty, x, y, 0xFFFFFF);

        // Pas de rendu intrusif ici pour ne pas casser ton overlay existant.
    }
}

