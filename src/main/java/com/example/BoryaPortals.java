package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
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
                        destination, player.position(), Vec3.ZERO,
                        player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING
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
        if (!endPortal) {
            if (!(borya.level() instanceof ServerLevel sl)) return;
            if (sl.dimension() == Level.NETHER) {
                borya.bubble().сказать("Я уже в Аду!");
                return;
            }
            ServerLevel nether = sl.getServer().getLevel(Level.NETHER);
            if (nether == null) return;
            PORTAL_TARGETS.remove(borya.getUUID());
            borya.getNavigation().stop(); if (borya instanceof BoryaCompanionAccess acc) acc.boryaFishing$getData().fishingState = com.example.fishing.BoryaCompanionData.FishingState.IDLE;
            BlockPos safe = findSafeNetherPos(nether, (int) Math.floor(borya.getX() / 8.0), (int) Math.floor(borya.getZ() / 8.0));
            borya.bubble().сказать("Телепортируюсь в Ад!");
            borya.changeDimension(new DimensionTransition(
                    nether, new Vec3(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5),
                    Vec3.ZERO, borya.getYRot(), borya.getXRot(), DimensionTransition.DO_NOTHING
            ));
            return;
        }
        Block targetBlock = Blocks.END_PORTAL;
        BlockPos origin = borya.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
                for (int dy = -8; dy <= 8; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (borya.level().getBlockState(p).is(targetBlock)) {
                        double d = origin.distSqr(p);
                        if (d < bestDist) { bestDist = d; best = p; }
                    }
                }
            }
        }
        if (best != null) {
            PORTAL_TARGETS.put(borya.getUUID(), best);
            borya.getNavigation().moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 1.2D);
            borya.bubble().сказать("Вижу Эндер портал! Иду туда!");
        } else {
            borya.bubble().сказать("Эндер портал рядом не найден!");
        }
    }

    private static BlockPos findSafeNetherPos(ServerLevel nether, int cx, int cz) {
        for (int r = 0; r <= 6; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int y = 34; y <= 115; y++) {
                        BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                        BlockPos below = pos.below();
                        if (nether.getBlockState(below).blocksMotion() && nether.getFluidState(below).isEmpty()
                                && nether.getBlockState(pos).isAir() && nether.getBlockState(pos.above()).isAir()) {
                            return pos;
                        }
                    }
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                nether.setBlock(new BlockPos(cx + dx, 64, cz + dz), Blocks.NETHERRACK.defaultBlockState(), 3);
                nether.setBlock(new BlockPos(cx + dx, 65, cz + dz), Blocks.AIR.defaultBlockState(), 3);
                nether.setBlock(new BlockPos(cx + dx, 66, cz + dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        return new BlockPos(cx, 65, cz);
    }

    public static void stopPortal(BoryaEntity borya) {
        PORTAL_TARGETS.remove(borya.getUUID());
        borya.getNavigation().stop(); if (borya instanceof BoryaCompanionAccess acc) acc.boryaFishing$getData().fishingState = com.example.fishing.BoryaCompanionData.FishingState.IDLE;
        borya.bubble().сказать("Ладно, не иду в портал.");
    }
}
