package com.example.client;

import com.example.fishing.BoryaCompanionData;
import com.example.network.BoryaPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class BoryaMenuScreen extends Screen {

    private enum MainTab { FISHING, FRIENDSHIP }
    private enum FishingSubTab { ACTION, UPGRADES }

    private final int entityId;
    private BoryaCompanionData data;

    private MainTab mainTab = MainTab.FISHING;
    private FishingSubTab fishingSubTab = FishingSubTab.ACTION;

    private String statusMessage = "Боря готов к рыбалке и общению!";
    private int petAnimTicks = 0;
    private int petCooldownTicks = 0;
    private Button petButton;

    private static final int PANEL_W = 280;
    private static final int PANEL_H = 216;

    public BoryaMenuScreen(int entityId, BoryaCompanionData data) {
        super(Component.literal("Боря"));
        this.entityId = entityId;
        this.data = data;
    }

    public int getEntityId() { return entityId; }

    public void updateData(BoryaCompanionData newData) {
        this.data = newData;
        rebuildWidgets();
    }

    public void onServerFeedback(boolean triggerPetAnim, String message) {
        this.statusMessage = message;
        if (triggerPetAnim) {
            this.petAnimTicks = 35;
            this.petCooldownTicks = 50;
        }
        rebuildWidgets();
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        addRenderableWidget(Button.builder(Component.literal("Рыбалка"), b -> {
            mainTab = MainTab.FISHING;
            rebuildWidgets();
        }).bounds(left + 10, top + 8, 125, 20).build()).active = (mainTab != MainTab.FISHING);

        addRenderableWidget(Button.builder(Component.literal("Дружба"), b -> {
            mainTab = MainTab.FRIENDSHIP;
            rebuildWidgets();
        }).bounds(left + 145, top + 8, 125, 20).build()).active = (mainTab != MainTab.FRIENDSHIP);

        if (mainTab == MainTab.FISHING) {
            addRenderableWidget(Button.builder(Component.literal("Действие"), b -> {
                fishingSubTab = FishingSubTab.ACTION;
                rebuildWidgets();
            }).bounds(left + 20, top + 34, 115, 18).build()).active = (fishingSubTab != FishingSubTab.ACTION);

            addRenderableWidget(Button.builder(Component.literal("Улучшения"), b -> {
                fishingSubTab = FishingSubTab.UPGRADES;
                rebuildWidgets();
            }).bounds(left + 145, top + 34, 115, 18).build()).active = (fishingSubTab != FishingSubTab.UPGRADES);

            if (fishingSubTab == FishingSubTab.ACTION) {
                initFishingAction(left, top);
            } else {
                initFishingUpgrades(left, top);
            }
        } else {
            initFriendship(left, top);
        }
    }

    private void initFishingAction(int left, int top) {
        boolean isBiting = data.fishingState == BoryaCompanionData.FishingState.BITING;
        boolean isWaiting = data.fishingState == BoryaCompanionData.FishingState.WAITING;

        String label = isBiting ? "§aПодсечь!" : (isWaiting ? "Вытащить раньше" : "Закинуть удочку");
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            BoryaPackets.ActionPayload.Action act = (isBiting || isWaiting)
                    ? BoryaPackets.ActionPayload.Action.REEL_IN
                    : BoryaPackets.ActionPayload.Action.CAST_ROD;
            ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, act, 0));
        }).bounds(left + 20, top + 76, 120, 20).build());

        Button sellBtn = addRenderableWidget(Button.builder(Component.literal("Продать"), b ->
                ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.SELL_ALL_FISH, 0))
        ).bounds(left + 146, top + 76, 56, 20).build());
        sellBtn.active = data.getTotalFishCount() > 0;

        Button takeBtn = addRenderableWidget(Button.builder(Component.literal("В сумку"), b ->
                ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.GIVE_FISH_TO_PLAYER, 0))
        ).bounds(left + 206, top + 76, 56, 20).build());
        takeBtn.active = data.getTotalFishCount() > 0;
    }

    private void initFishingUpgrades(int left, int top) {
        BoryaCompanionData.UpgradeType[] types = BoryaCompanionData.UpgradeType.values();
        for (int i = 0; i < types.length; i++) {
            BoryaCompanionData.UpgradeType type = types[i];
            int lvl = data.getUpgradeLevel(type);
            int cost = type.getNextCost(lvl);
            boolean maxed = lvl >= type.maxLevel;

            Button buyBtn = addRenderableWidget(Button.builder(
                    Component.literal(maxed ? "Макс." : (cost + " м.")),
                    b -> ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.BUY_UPGRADE, type.ordinal()))
            ).bounds(left + 200, top + 64 + i * 38, 60, 20).build());
            buyBtn.active = !maxed && data.currency >= cost;
        }
    }

    private void initFriendship(int left, int top) {
        petButton = addRenderableWidget(Button.builder(getPetLabel(), b ->
                ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.PET, 0))
        ).bounds(left + 20, top + 124, 115, 20).build());
        petButton.active = (petCooldownTicks <= 0);

        Button feedBtn = addRenderableWidget(Button.builder(Component.literal("Покормить рыбой"), b ->
                ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.FEED_FISH, 0))
        ).bounds(left + 145, top + 124, 115, 20).build());
        feedBtn.active = data.getTotalFishCount() > 0;

        addRenderableWidget(Button.builder(Component.literal("Поболтать"), b ->
                ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.CHAT, 0))
        ).bounds(left + 20, top + 150, 240, 20).build());
    }

    private Component getPetLabel() {
        if (petCooldownTicks > 0) {
            return Component.literal(String.format("Поглажен (%.1fс)", petCooldownTicks / 20.0f));
        }
        return Component.literal("Погладить");
    }

    @Override
    public void tick() {
        super.tick();
        if (petAnimTicks > 0) petAnimTicks--;
        if (petCooldownTicks > 0) {
            petCooldownTicks--;
            if (petButton != null) {
                petButton.setMessage(getPetLabel());
                petButton.active = (petCooldownTicks <= 0);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        this.renderBackground(g, mouseX, mouseY, delta);

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xCC1E1E24);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF6E7681);

        super.render(g, mouseX, mouseY, delta);

        g.drawString(this.font, "Монеты: " + data.currency, left + 20, top + PANEL_H - 32, 0xFFD700);
        g.drawString(this.font, statusMessage, left + 20, top + PANEL_H - 18, 0xE6EDF3);

        if (mainTab == MainTab.FISHING) {
            if (fishingSubTab == FishingSubTab.ACTION) {
                int color = (data.fishingState == BoryaCompanionData.FishingState.BITING) ? 0x55FF55 : 0xCCCCCC;
                g.drawString(this.font, data.fishingState.label, left + 20, top + 60, color);

                g.drawString(this.font, "Улов:", left + 20, top + 104, 0xFFFFFF);
                int y = top + 118;
                for (BoryaCompanionData.FishType type : BoryaCompanionData.FishType.values()) {
                    int count = data.caughtFish.getOrDefault(type, 0);
                    g.drawString(this.font,
                            type.displayName + ": " + count + " шт. (" + type.sellPrice + " м.)",
                            left + 24, y, type.rare ? 0xFFAA00 : 0xAAAAAA);
                    y += 12;
                }
            } else {
                BoryaCompanionData.UpgradeType[] types = BoryaCompanionData.UpgradeType.values();
                for (int i = 0; i < types.length; i++) {
                    BoryaCompanionData.UpgradeType type = types[i];
                    int lvl = data.getUpgradeLevel(type);
                    int y = top + 64 + i * 38;
                    g.drawString(this.font, type.title + " [" + lvl + "/" + type.maxLevel + "]", left + 20, y, 0xFFFFFF);
                    g.drawString(this.font, type.effectDesc, left + 20, y + 11, 0xAAAAAA);
                }
            }
        } else {
            BoryaCompanionData.FriendshipRank rank = data.getRank();
            g.drawString(this.font, "Статус: " + rank.title + " (" + data.friendshipPoints + " очк.)", left + 20, top + 40, 0xFF88AA);

            int barX = left + 20;
            int barY = top + 54;
            int barW = 240;
            int fillW = (int) (barW * Mth.clamp(data.friendshipPoints / 350.0f, 0.0f, 1.0f));
            g.fill(barX, barY, barX + barW, barY + 10, 0xFF33333A);
            g.fill(barX, barY, barX + fillW, barY + 10, 0xFFFF5588);

            int luckPct = Math.round(data.getFriendshipLuckBonus() * 100);
            g.drawString(this.font, "Бонус дружбы: +" + luckPct + "% к шансу редкой рыбы", left + 20, top + 70, 0x88FF88);

            int iconX = left + 140;
            int iconY = top +





 96;
            g.drawCenteredString(this.font, "[ БОРЯ ]", iconX, iconY, 0xFFFFFF);

            if (petAnimTicks > 0) {
                int ox = (int) (Math.sin(petAnimTicks * 0.6f) * 8);
                int oy = (int) (Math.cos(petAnimTicks * 0.6f) * 2);
                g.drawCenteredString(this.font, "§d♥ §e✋", iconX + ox, iconY - 12 + oy, 0xFFFFFF);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
