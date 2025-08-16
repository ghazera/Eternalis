package com.example.bcrpg.client.quests;

import com.example.bcrpg.network.SyncBoardS2C;

import java.util.ArrayList;
import java.util.List;

public final class ClientBoardData {
    private ClientBoardData(){}

    private static final List<SyncBoardS2C.BoardSlot> SLOTS = new ArrayList<>();
    private static int rotationId = -1;

    public static void accept(SyncBoardS2C pkt){
        SLOTS.clear();
        SLOTS.addAll(pkt.slots);
        rotationId = pkt.rotationId;
    }

    public static List<SyncBoardS2C.BoardSlot> slots(){
        return SLOTS;
    }

    public static int rotationId(){
        return rotationId;
    }
}

