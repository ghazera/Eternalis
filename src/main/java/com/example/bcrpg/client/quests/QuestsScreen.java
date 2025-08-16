package com.example.bcrpg.client.quests;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.QuestActionC2S;
import com.example.bcrpg.network.QuestsRequestC2S;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class QuestsScreen extends Screen {
    private int leftSel = -1;
    private int rightSel = -1;

    private int leftOffset = 0;
    private int rightOffset = 0;

    private Button btnAccept, btnAbandon, btnClaim, btnRefresh;
    private Button btnLeftUp, btnLeftDown, btnRightUp, btnRightDown;

    public QuestsScreen() { super(Component.literal("Quêtes")); }

    @Override
    protected void init() {
        int w = this.width;
        int h = this.height;
        int y = h - 24;

        btnAccept = addRenderableWidget(Button.builder(Component.literal("Accepter"), b -> {
            if (leftSel >= 0 && leftSel < QuestsClientData.BOARD.size()) {
                var slot = QuestsClientData.BOARD.get(leftSel);
                Net.CHANNEL.sendToServer(new QuestActionC2S(QuestActionC2S.Kind.ACCEPT, slot.questId));
            }
        }).bounds(10, y, 90, 20).build());

        btnAbandon = addRenderableWidget(Button.builder(Component.literal("Abandonner"), b -> {
            if (rightSel >= 0 && rightSel < QuestsClientData.MY.size()) {
                var inst = QuestsClientData.MY.get(rightSel);
                Net.CHANNEL.sendToServer(new QuestActionC2S(QuestActionC2S.Kind.ABANDON, inst.questId));
            }
        }).bounds(110, y, 110, 20).build());

        btnClaim = addRenderableWidget(Button.builder(Component.literal("Valider"), b -> {
            if (rightSel >= 0 && rightSel < QuestsClientData.MY.size()) {
                var inst = QuestsClientData.MY.get(rightSel);
                Net.CHANNEL.sendToServer(new QuestActionC2S(QuestActionC2S.Kind.CLAIM, inst.questId));
            }
        }).bounds(230, y, 90, 20).build());

        btnRefresh = addRenderableWidget(Button.builder(Component.literal("⟳"), b -> {
            Net.CHANNEL.sendToServer(new QuestsRequestC2S());
        }).bounds(w - 30, 6, 20, 20).build());

        // Boutons de scroll
        int leftUpX = 10, leftDownX = this.width/2 - 60, arrowY = 10;
        int rightUpX = this.width/2 + 10, rightDownX = this.width - 60;

        btnLeftUp   = addRenderableWidget(Button.builder(Component.literal("▲"), b -> { scrollLeft(-1); }).bounds(leftUpX, arrowY, 20, 16).build());
        btnLeftDown = addRenderableWidget(Button.builder(Component.literal("▼"), b -> { scrollLeft(1);  }).bounds(leftDownX, arrowY, 20, 16).build());
        btnRightUp  = addRenderableWidget(Button.builder(Component.literal("▲"), b -> { scrollRight(-1);}).bounds(rightUpX, arrowY, 20, 16).build());
        btnRightDown= addRenderableWidget(Button.builder(Component.literal("▼"), b -> { scrollRight(1); }).bounds(rightDownX, arrowY, 20, 16).build());

        Net.CHANNEL.sendToServer(new QuestsRequestC2S());
    }

    private int visibleLines() {
        int top = 30;
        int bottomMargin = 34; // zone boutons
        int lineH = 12;
        return Math.max(1, (this.height - top - bottomMargin) / lineH);
    }

    private void scrollLeft(int dir) {
        int total = QuestsClientData.BOARD.size();
        leftOffset = clamp(leftOffset + dir, 0, Math.max(0, total - visibleLines()));
        if (leftSel >= 0) leftSel = clamp(leftSel, leftOffset, leftOffset + visibleLines() - 1);
    }
    private void scrollRight(int dir) {
        int total = QuestsClientData.MY.size();
        rightOffset = clamp(rightOffset + dir, 0, Math.max(0, total - visibleLines()));
        if (rightSel >= 0) rightSel = clamp(rightSel, rightOffset, rightOffset + visibleLines() - 1);
    }
    private int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int mid = this.width / 2;
        if (mx < mid) {
            scrollLeft(delta < 0 ? 1 : -1);
        } else {
            scrollRight(delta < 0 ? 1 : -1);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int lineH = 12;
        // zone gauche
        int leftX1 = 10, leftX2 = this.width/2 - 20, leftY = 30;
        if (mx >= leftX1 && mx <= leftX2 && my >= leftY) {
            int idxLocal = (int)((my - leftY) / lineH);
            int idx = leftOffset + idxLocal;
            if (idx >= 0 && idx < QuestsClientData.BOARD.size()) {
                leftSel = idx; rightSel = -1;
                return super.mouseClicked(mx, my, button);
            }
        }
        // zone droite
        int rightX1 = this.width/2 + 10, rightX2 = this.width - 10, rightY = 30;
        if (mx >= rightX1 && mx <= rightX2 && my >= rightY) {
            int idxLocal = (int)((my - rightY) / lineH);
            int idx = rightOffset + idxLocal;
            if (idx >= 0 && idx < QuestsClientData.MY.size()) {
                rightSel = idx; leftSel = -1;
                return super.mouseClicked(mx, my, button);
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(pose);
        int vis = visibleLines();
        int lineH = 12;

        this.font.draw(pose, "Board ("+QuestsClientData.BOARD_ROTATION_ID+")", 34, 12, 0xFFD090);
        this.font.draw(pose, "Mes quêtes", this.width/2 + 34, 12, 0xFFD090);

        // gauche
        int leftX = 10, leftY = 30;
        for (int i=0;i<vis;i++){
            int idx = leftOffset + i;
            if (idx >= QuestsClientData.BOARD.size()) break;
            var s = QuestsClientData.BOARD.get(idx);
            int col = (idx==leftSel)?0xFFFFFF:0xE0E0E0;
            String tag = s.raceEnabled ? (" [RACE "+s.winnersUsed+"/"+s.winnerSlots+"]") : (" ["+s.enlist.toUpperCase()+"]");
            String accepted = s.acceptedCount > 0 ? ("  §7("+s.acceptedCount+" accepté(s))") : "";
            this.font.draw(pose, "#"+idx+" "+s.title+" §7("+s.questId+")"+tag+accepted, leftX, leftY + i*lineH, col);
        }

        // droite
        int rightX = this.width/2 + 10, rightY = 30;
        for (int i=0;i<vis;i++){
            int idx = rightOffset + i;
            if (idx >= QuestsClientData.MY.size()) break;
            var v = QuestsClientData.MY.get(idx);
            int col = (idx==rightSel)?0xFFFFFF:0xE0E0E0;
            long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
            long sec = Math.max(0, v.deadline - now)/20;
            this.font.draw(pose, v.questId+" ["+v.state+"] step="+v.stepIndex+" t="+sec+"s", rightX, rightY + i*lineH, col);
        }

        super.render(pose, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

