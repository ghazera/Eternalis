package com.example.bcrpg.shop.io;

import java.util.ArrayList;
import java.util.List;

public class ShopJson {
    public static class Entry {
        public String id;
        public String title;
        public String item;
        public int count = 1;
        public long price = 0;
    }
    public List<Entry> entries = new ArrayList<>();
}

