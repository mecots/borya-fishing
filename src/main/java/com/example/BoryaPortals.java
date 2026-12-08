package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public class BoryaPortals {
    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            for (BoryaEntity borya : origin.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                borya.changeDimension(new DimensionTransition(
                        destination,
                        player.position(),
                        Vec3.ZERO,
                        player.getYRot(),
                        player.getXRot(),
                        DimensionTransition.DO_NOTHING
                ));
            }
        });
    }
}
