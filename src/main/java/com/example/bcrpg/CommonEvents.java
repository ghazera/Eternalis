package com.example.bcrpg;

import com.example.bcrpg.command.CommandEvents;
import net.minecraftforge.common.MinecraftForge;

/**
 * Utilitaire pour enregistrer les subscribers communs.
 */
public class CommonEvents {
    public static void register() {
        MinecraftForge.EVENT_BUS.register(new CommandEvents());
    }
}

