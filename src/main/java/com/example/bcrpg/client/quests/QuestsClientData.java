package com.example.bcrpg.client.quests;

import com.example.bcrpg.network.SyncBoardS2C;
import com.example.bcrpg.network.SyncQuestLogS2C;

import java.util.ArrayList;
import java.util.List;

public class QuestsClientData {
    public static final List<SyncBoardS2C.BoardSlot> BOARD = new ArrayList<>();
    public static final List<SyncQuestLogS2C.InstanceView> MY = new ArrayList<>();
    public static int BOARD_ROTATION_ID = 0;
}

