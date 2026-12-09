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

    private enum MainTab { FISHING, FRIENDSHIP, BUILD, PORTALS, GARDENING }
    private enum FishingSubTab { ACTION, UPGRADES }

    private final int entityId;
    private BoryaCompanionData data;

    private MainTab mainTab = MainTab.FISHING;
    private FishingSubTab fishingSubTab = FishingSubTab.ACTION;

    private String statusMessage = "Боря готов к рыбалке, дружбе и стройке!";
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
        }).bounds(left + 10, top + 5, 84, 15).build()).active = (mainTab != MainTab.FISHING);

        addRenderableWidget(Button.builder(Component.literal("Дружба"), b -> {
            mainTab = MainTab.FRIENDSHIP;
            rebuildWidgets();
        }).bounds(left + 98, top + 5, 84, 15).build()).active = (mainTab != MainTab.FRIENDSHIP);

        addRenderableWidget(Button.builder(Component.literal("Стройка"), b -> {
            mainTab = MainTab.BUILD;
            rebuildWidgets();
        }).bounds(left + 186, top + 5, 84, 15).build()).active = (mainTab != MainTab.BUILD);

        addRenderableWidget(Button.builder(Component.literal("Порталы"), b -> { mainTab = MainTab.PORTALS; rebuildWidgets(); }).bounds(left + 10, top + 22, 128, 15).build()).active = (mainTab != MainTab.PORTALS);
		addRenderableWidget(Button.builder(Component.literal("Садовничество"), b -> { mainTab = MainTab.GARDENING; rebuildWidgets(); }).bounds(left + 142, top + 22, 128, 15).build()).active = (mainTab != MainTab.PORTALS);

        if (mainTab == MainTab.FISHING) {
            addRenderableWidget(Button.builder(Component.literal("Действие"), b -> {
                fishingSubTab = FishingSubTab.ACTION;
                rebuildWidgets();
            }).bounds(left + 20, top + 40, 115, 16).build()).active = (fishingSubTab != FishingSubTab.ACTION);

            addRenderableWidget(Button.builder(Component.literal("Улучшения"), b -> {
                fishingSubTab = FishingSubTab.UPGRADES;
                rebuildWidgets();
            }).bounds(left + 145, top + 40, 115, 16).build()).active = (fishingSubTab != FishingSubTab.UPGRADES);

            if (fishingSubTab == FishingSubTab.ACTION) initFishingAction(left, top);
            else initFishingUpgrades(left, top);
		} else if (mainTab == MainTab.GARDENING) {
			BoryaCompanionData.UpgradeType[] types = {BoryaCompanionData.UpgradeType.GARDEN_HOE, BoryaCompanionData.UpgradeType.GARDEN_SEEDS, BoryaCompanionData.UpgradeType.GARDEN_WATERING};
			for (int i = 0; i < types.length; i++) {
				BoryaCompanionData.UpgradeType type = types[i];
				int y = top + 56 + i * 38;
				g.drawString(this.font, type.title + " [" + data.getUpgradeLevel(type) + "/" + type.maxLevel + "]", left + 20, y, 0xFFFFFF);
				g.drawString(this.font, type.effectDesc, left + 20, y + 11, 0xAAAAAA);
			}
        } else if (mainTab == MainTab.FRIENDSHIP) {
            initFriendship(left, top);
        } else {
            if (mainTab == MainTab.BUILD) initBuild(left, top); else if (mainTab == MainTab.GARDENING) initGardenUpgrades(left, top); else initPortals(left, top);
        }
    }

    private void initPortals(int left, int top) {
        addRenderableWidget(Button.builder(Component.literal("Иди в портал Ада"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.GO_NETHER_PORTAL, 0)); this.onClose(); }).bounds(left + 20, top + 56, 240, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Иди в Эндер портал"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.GO_END_PORTAL, 0)); this.onClose(); }).bounds(left + 20, top + 86, 240, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Остановить"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.STOP_PORTAL, 0)); this.onClose(); }).bounds(left + 20, top + 120, 240, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сказать местоположение"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.TELL_LOCATION, 0)); this.onClose(); }).bounds(left + 20, top + 146, 240, 20).build());
    }

	private void initGardenUpgrades(int left, int top) {
		BoryaCompanionData.UpgradeType[] types = {BoryaCompanionData.UpgradeType.GARDEN_HOE, BoryaCompanionData.UpgradeType.GARDEN_SEEDS, BoryaCompanionData.UpgradeType.GARDEN_WATERING};
		for (int i = 0; i < types.length; i++) {
			BoryaCompanionData.UpgradeType type = types[i];
			int lvl = data.getUpgradeLevel(type);
			int cost = type.getNextCost(lvl);
			boolean maxed = lvl >= type.maxLevel;
			Button btn = addRenderableWidget(Button.builder(Component.literal(maxed ? "Макс." : (cost + " м.")), b -> ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.BUY_UPGRADE, type.ordinal()))).bounds(left + 200, top + 56 + i * 38, 60, 20).build());
			btn.active = !maxed && data.currency >= cost;
		}
		addRenderableWidget(Button.builder(Component.literal("Построить грядку (3x3)"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.BUILD_FARM, 0)); this.onClose(); }).bounds(left + 20, top + 172, 240, 20).build());
	}
    private void initBuild(int left, int top) {
        addRenderableWidget(Button.builder(Component.literal("Построить грядку (3x3)"), b -> {
            ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.BUILD_FARM, 0));
            this.onClose();
        }).bounds(left + 20, top + 56, 240, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Построить домик (5x5)"), b -> {
            ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.BUILD_HOUSE, 0));
            this.onClose();
        }).bounds(left + 20, top + 86, 240, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Остановить стройку"), b -> {
            ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.STOP_BUILD, 0));
            this.onClose();
        }).bounds(left + 20, top + 120, 240, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сказать местоположение"), b -> { ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, BoryaPackets.ActionPayload.Action.TELL_LOCATION, 0)); this.onClose(); }).bounds(left + 20, top + 146, 240, 20).build());
    }

    private void initFishingAction(int left, int top) {
        boolean isFishing = data.fishingState != BoryaCompanionData.FishingState.IDLE;
        String label = isFishing ? "Хватит рыбачить" : (data.hasRod ? "Отправить к реке" : "Нужна удочка!");
        Button fishBtn = addRenderableWidget(Button.builder(Component.literal(label), b -> {
            BoryaPackets.ActionPayload.Action act = isFishing
                    ? BoryaPackets.ActionPayload.Action.GIVE_FISH_TO_PLAYER
                    : BoryaPackets.ActionPayload.Action.CAST_ROD;
            ClientPlayNetworking.send(new BoryaPackets.ActionPayload(entityId, act, 0));
        }).bounds(left + 20, top + 76, 120, 20).build());
        fishBtn.active = isFishing || data.hasRod;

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
        BoryaCompanionData.UpgradeType[] types = new BoryaCompanionData.UpgradeType[]{BoryaCompanionData.UpgradeType.ROD, BoryaCompanionData.UpgradeType.BAIT, BoryaCompanionData.UpgradeType.GEAR};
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
        return petCooldownTicks > 0 ? Component.literal(String.format("Поглажен (%.1fс)", petCooldownTicks / 20.0f)) : Component.literal("Погладить");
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
                g.drawString(this.font, data.fishingState.label, left + 20, top + 60, 0xCCCCCC);
                g.drawString(this.font, "Улов:", left + 20, top + 104, 0xFFFFFF);
                int y = top + 118;
                for (BoryaCompanionData.FishType type : BoryaCompanionData.FishType.values()) {
                    int count = data.caughtFish.getOrDefault(type, 0);
                    g.drawString(this.font, type.displayName + ": " + count + " шт. (" + type.sellPrice + " м.)", left + 24, y, type.rare ? 0xFFAA00 : 0xAAAAAA);
                    y += 12;
                }
            } else {
                BoryaCompanionData.UpgradeType[] types = new BoryaCompanionData.UpgradeType[]{BoryaCompanionData.UpgradeType.ROD, BoryaCompanionData.UpgradeType.BAIT, BoryaCompanionData.UpgradeType.GEAR};
                for (int i = 0; i < types.length; i++) {
                    BoryaCompanionData.UpgradeType type = types[i];
                    int y = top + 64 + i * 38;
                    g.drawString(this.font, type.title + " [" + data.getUpgradeLevel(type) + "/" + type.maxLevel + "]", left + 20, y, 0xFFFFFF);
                    g.drawString(this.font, type.effectDesc, left + 20, y + 11, 0xAAAAAA);
                }
            }
		} else if (mainTab == MainTab.GARDENING) {
			BoryaCompanionData.UpgradeType[] types = {BoryaCompanionData.UpgradeType.GARDEN_HOE, BoryaCompanionData.UpgradeType.GARDEN_SEEDS, BoryaCompanionData.UpgradeType.GARDEN_WATERING};
			for (int i = 0; i < types.length; i++) {
				BoryaCompanionData.UpgradeType type = types[i];
				int y = top + 56 + i * 38;
				g.drawString(this.font, type.title + " [" + data.getUpgradeLevel(type) + "/" + type.maxLevel + "]", left + 20, y, 0xFFFFFF);
				g.drawString(this.font, type.effectDesc, left + 20, y + 11, 0xAAAAAA);
			}
        } else if (mainTab == MainTab.FRIENDSHIP) {
            BoryaCompanionData.FriendshipRank rank = data.getRank();
            g.drawString(this.font, "Статус: " + rank.title + " (" + data.friendshipPoints + " очк.)", left + 20, top + 40, 0xFF88AA);
            int fillW = (int) (240 * Mth.clamp(data.friendshipPoints / 350.0f, 0.0f, 1.0f));
            g.fill(left + 20, top + 54, left + 260, top + 64, 0xFF33333A);
            g.fill(left + 20, top + 54, left + 20 + fillW, top + 64, 0xFFFF5588);
            g.drawString(this.font, "Бонус дружбы: +" + Math.round(data.getFriendshipLuckBonus() * 100) + "% к редкой рыбе", left + 20, top + 70, 0x88FF88);
            g.drawCenteredString(this.font, "[ БОРЯ ]", left + 140, top + 96, 0xFFFFFF);
            if (petAnimTicks > 0) {
                g.drawCenteredString(this.font, "§d♥ §e✋", left + 140 + (int) (Math.sin(petAnimTicks * 0.6f) * 8), top + 84 + (int) (Math.cos(petAnimTicks * 0.6f) * 2), 0xFFFFFF);
            }
        } else {
            g.drawString(this.font, "Боря сам найдёт ресурсы и построит:", left + 20, top + 40, 0xCCCCCC);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
