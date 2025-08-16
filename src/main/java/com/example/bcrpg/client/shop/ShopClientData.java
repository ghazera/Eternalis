package com.example.bcrpg.client.shop;

import com.example.bcrpg.network.SyncShopS2C;

import java.util.ArrayList;
import java.util.List;

/** Mémoire client pour l'UI boutique. */
public final class ShopClientData {
    public static final List<SyncShopS2C.EntryView> ENTRIES = new ArrayList<>();
    private ShopClientData() {}
}

