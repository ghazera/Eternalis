package com.example.bcrpg.command;

import com.example.bcrpg.xp.RpgXpCommand;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Pont d'inscription des commandes du mod.
 * Compatible avec l'enregistrement manuel depuis CommonEvents/BCRpg.
 * On protège chaque registre pour éviter les doublons si la classe
 * est enregistrée deux fois.
 */
public final class CommandEvents {

    // Tes handlers historiques
    private final MoneyCommands money = new MoneyCommands();
    private final RankCommands rank = new RankCommands();

    public CommandEvents() {}

    @SubscribeEvent
    public void onRegister(final RegisterCommandsEvent e) {
        var root = e.getDispatcher().getRoot();

        // /level + alias (évite les doublons si déjà présents)
        if (root.getChild("level") == null) {
            RpgXpCommand.register(e.getDispatcher());
        }

        // Protéger aussi tes commandes historiques contre un double enregistrement.
        // Ajuste les littéraux si nécessaire (ex: "money", "rank").
        if (root.getChild("money") == null) {
            money.onRegisterCommands(e);
        }
        if (root.getChild("rank") == null) {
            rank.onRegister(e);
        }
    }
}

