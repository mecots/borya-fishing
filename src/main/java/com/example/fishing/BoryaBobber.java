package com.example.fishing;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

public class BoryaBobber {
    private static final DustParticleOptions LINE_PARTICLE = new DustParticleOptions(new Vector3f(0.9f, 0.9f, 0.9f), 0.35f);

    private ItemEntity bobber;
    private int flyTicks = 0;
    private double startX, startY, startZ;

    public void cast(BoryaEntity borya) {
        remove();
        startX = borya.getX();
        startY = borya.getY() + 1.3;
        startZ = borya.getZ();

        bobber = new ItemEntity(borya.level(), startX, startY, startZ, new ItemStack(Items.RED_MUSHROOM));
        bobber.setNeverPickUp();
        bobber.setNoGravity(true);
        bobber.setUnlimitedLifetime();
        bobber.setDeltaMovement(0, 0, 0);
        borya.level().addFreshEntity(bobber);
        flyTicks = 12;

        borya.level().playSound(null, borya.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.8f, 1.0f);
    }

    public void tick(BoryaEntity borya, BlockPos water, int biteWaitTicks) {
        if (bobber == null || !bobber.isAlive() || water == null) return;

        double targetX = water.getX() + 0.5;
        double targetY = water.getY() + 0.9;
        double targetZ = water.getZ() + 0.5;

        if (flyTicks > 0) {
            flyTicks--;
            double t = 1.0 - (flyTicks / 12.0);
            double x = startX + (targetX - startX) * t;
            double z = startZ + (targetZ - startZ) * t;
            double y = startY + (targetY - startY) * t + Math.sin(t * Math.PI) * 1.4;
            bobber.setPos(x, y, z);
            if (flyTicks == 0 && borya.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, targetX, targetY + 0.1, targetZ, 8, 0.2, 0.1, 0.2, 0.08);
                sl.playSound(null, water, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.6f, 1.3f);
            }
        } else {
            double bob = (biteWaitTicks <= 15) ? -0.15 : Math.sin(borya.level().getGameTime() * 0.25) * 0.04;
            bobber.setPos(targetX, targetY + bob, targetZ);
            if (biteWaitTicks <= 15 && borya.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.BUBBLE, targetX, targetY, targetZ, 2, 0.15, 0.05, 0.15, 0.02);
            }
        }

        // Тонкая леска от руки Бори до поплавка
        if (borya.level() instanceof ServerLevel sl && borya.level().getGameTime() % 2 == 0) {
            double hx = borya.getX();
            double hy = borya.getY() + 1.15;
            double hz = borya.getZ();
            for (int i = 1; i <= 5; i++) {
                double p = i / 6.0;
                sl.sendParticles(LINE_PARTICLE,
                        hx + (bobber.getX() - hx) * p,
                        hy + (bobber.getY() + 0.15 - hy) * p,
                        hz + (bobber.getZ() - hz) * p,
                        1, 0, 0, 0, 0);
            }
        }
    }

    public boolean isCast() {
        return bobber != null && bobber.isAlive();
    }

    public void remove() {
        if (bobber != null) {
            bobber.discard();
            bobber = null;
        }
        flyTicks = 0;
    }
}
