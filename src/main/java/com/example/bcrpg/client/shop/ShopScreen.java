package com.example.bcrpg.client.shop;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.ShopBuyC2S;
import com.example.bcrpg.network.ShopRequestC2S;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ShopScreen extends Screen {
    private int sel = -1;
    private int qty = 1;
    private int offset = 0;

    private Button btnUp, btnDown;

    public ShopScreen() {
        super(Component.translatable("ui.bc_rpg.shop.title"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("-"), b -> { if (qty > 1) qty--; }).bounds(this.width - 110, this.height - 24, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { if (qty < 64) qty++; }).bounds(this.width - 88, this.height - 24, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Acheter"), b -> {
            if (sel >= 0 && sel < ShopClientData.ENTRIES.size()) {
                var e = ShopClientData.ENTRIES.get(sel);
                Net.CHANNEL.sendToServer(new ShopBuyC2S(e.id, qty));
            }
        }).bounds(this.width - 66, this.height - 24, 60, 20).build());

        btnUp   = addRenderableWidget(Button.builder(Component.literal("▲"), b -> scroll(-1)).bounds(10, 10, 20, 16).build());
        btnDown = addRenderableWidget(Button.builder(Component.literal("▼"), b -> scroll(1)).bounds(this.width - 60, 10, 20, 16).build());

        Net.CHANNEL.sendToServer(new ShopRequestC2S());
    }

    private int visibleLines() {
        int top = 30, bottom = 34, lineH = 12;
        return Math.max(1, (this.height - top - bottom) / lineH);
    }

    private void scroll(int dir) {
        int total = ShopClientData.ENTRIES.size();
        offset = Math.max(0, Math.min(Math.max(0, total - visibleLines()), offset + dir));
        if (sel >= 0) sel = Math.max(0, Math.min(total - 1, sel));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = 10, y = 30, lineH = 12, vis = visibleLines();
        if (mx >= x && mx <= this.width - 20 && my >= y) {
            int idxLocal = (int)((my - y)/lineH);
            if (idxLocal >= 0 && idxLocal < vis) {
                int idx = offset + idxLocal;
                if (idx >= 0 && idx < ShopClientData.ENTRIES.size()) {
                    sel = idx;
                    return super.mouseClicked(mx, my, button);
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(pose);
        this.font.draw(pose, title.getString(), 34, 12, 0xFFD090);
        int y = 30; int x = 10; int lineH = 12; int vis = visibleLines();

        for (int i=0;i<vis;i++){
            int idx = offset + i;
            if (idx >= ShopClientData.ENTRIES.size()) break;
            var e = ShopClientData.ENTRIES.get(idx);
            int col = (idx==sel)?0xFFFFFF:0xE0E0E0;
            this.font.draw(pose, e.title+" ("+e.item+" x"+e.count+") — "+e.price+" ⛃", x, y + i*lineH, col);
        }

        this.font.draw(pose, "Quantité: "+qty, this.width - 180, this.height - 20, 0xE0E0E0);
        super.render(pose, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

