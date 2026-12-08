package com.example.client;

import com.example.network.BoryaPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.donila.friend.entity.BoryaEntity;

import java.util.Comparator;

public class BoryaHusbandryScreen extends Screen {

    private static final int PANEL_W = 260;
    private static final int PANEL_H = 150;

    public BoryaHusbandryScreen() {
        super(Component.literal("Животноводство"));
    }

    private int findNearestBoryaId() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return -1;
        return mc.level.getEntitiesOfClass(BoryaEntity.class, mc.player.getBoundingBox().inflate(12.0))
                .stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(mc.player)))
                .map(BoryaEntity::getId)
                .orElse(-1);
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        int id = findNearestBoryaId();

        addRenderableWidget(Button.builder(Component.literal("Разводить коров (сено/пшеница)"), b -> {
            if (id != -1) ClientPlayNetworking.send(new BoryaPackets.ActionPayload(id, BoryaPackets.ActionPayload.Action.BREED_COWS, 0));
            this.onClose();
        }).bounds(left + 20, top + 40, 220, 22).build()).active = (id != -1);

        addRenderableWidget(Button.builder(Component.literal("Разводить куриц (семена)"), b -> {
            if (id != -1) ClientPlayNetworking.send(new BoryaPackets.ActionPayload(id, BoryaPackets.ActionPayload.Action.BREED_CHICKENS, 0));
            this.onClose();
        }).bounds(left + 20, top + 70, 220, 22).build()).active = (id != -1);

        addRenderableWidget(Button.builder(Component.literal("Остановить"), b -> {
            if (id != -1) ClientPlayNetworking.send(new BoryaPackets.ActionPayload(id, BoryaPackets.ActionPayload.Action.STOP_HUSBANDRY, 0));
            this.onClose();
        }).bounds(left + 20, top + 104, 220, 20).build()).active = (id != -1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        this.renderBackground(g, mouseX, mouseY, delta);
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xCC1E1E24);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF6E7681);
        g.drawCenteredString(this.font, "Животноводство с Борей", left + PANEL_W / 2, top + 14, 0x88FF88);
        if (findNearestBoryaId() == -1) {
            g.drawCenteredString(this.font, "Боря слишком далеко!", left + PANEL_W / 2, top + 132, 0xFF5555);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
