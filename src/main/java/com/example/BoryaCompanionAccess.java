package com.example;

import com.example.fishing.BoryaCompanionData;
import net.minecraft.server.level.ServerPlayer;

public interface BoryaCompanionAccess {
    BoryaCompanionData boryaFishing$getData();
    void boryaFishing$castRod(ServerPlayer player);
    void boryaFishing$reelIn(ServerPlayer player);
    void boryaFishing$sellAll(ServerPlayer player);
    void boryaFishing$giveFish(ServerPlayer player);
    void boryaFishing$buyUpgrade(ServerPlayer player, BoryaCompanionData.UpgradeType type);
    void boryaFishing$pet(ServerPlayer player);
    void boryaFishing$feed(ServerPlayer player);
    void boryaFishing$chat(ServerPlayer player);
    void boryaFishing$buildFarm(ServerPlayer player);
    void boryaFishing$buildHouse(ServerPlayer player);
    void boryaFishing$stopBuild(ServerPlayer player);
}
