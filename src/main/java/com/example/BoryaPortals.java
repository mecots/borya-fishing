package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BoryaPortals {

    private static final Map<UUID, BlockPos> PORTAL_TARGETS = new HashMap<>();

    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            for (BoryaEntity borya : origin.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                PORTAL_TARGETS.remove(borya.getUUID());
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

        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                BlockPos target = PORTAL_TARGETS.get(borya.getUUID());
                if (target == null) continue;

                if (borya.blockPosition().distSqr(target) <= 2.25) {
                    PORTAL_TARGETS.remove(borya.getUUID());
                    continue;
                }
                borya.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.2D);
            }
        });
    }

    public static void goToPortal(BoryaEntity borya, boolean endPortal) {
        Block targetBlock = endPortal ? Blocks.END_PORTAL : Blocks.NETHER_PORTAL;
        BlockPos origin = borya.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -36; dx <= 36; dx++) {
            for (int dz = -36; dz <= 36; dz++) {
                for (int dy = -8; dy <= 8; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (borya.level().getBlockState(p).is(targetBlock)) {
                        double d = origin.distSqr(p);
                        if (d < bestDist) {
                            bestDist = d;
                            best = p;
                        }
                    }
                }
            }
        }

        if (best != null) {
            PORTAL_TARGETS.put(borya.getUUID(), best);
            borya.getNavigation().moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 1.2D);
            borya.bubble().сказать(endPortal ? "Вижу Эндер портал! Иду туда!" : "Вижу портал в Ад! Иду туда!");
        } else {
            borya.bubble().сказать(endPortal ? "Эндер портал рядом не найден!" : "Портал в Ад рядом не найден!");
        }
    }

    public static void stopPortal(BoryaEntity borya) {
        PORTAL_TARGETS.remove(borya.getUUID());
        borya.getNavigation().stop();
        borya.bubble().сказать("Ладно, не иду в портал.");
    }
}
