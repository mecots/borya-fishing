package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BoryaSnowReaction {

    private static final Map<UUID, Long> LAST_SNOW_TICK = new HashMap<>();
    private static final String[] SNOW_LINES = {
            "Ух, как холодно! Лапки мёрзнут в снегу!",
            "Снег! Смотри, мои следы остаются!",
            "Брр, снежинки прямо на нос падают!",
            "Может, слепим снеговика? Только без тыквы на мне!",
            "Зимой рыбачить тяжелее, вода скоро замёрзнет!"
    };

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            long now = world.getGameTime();
            if (now % 10 != 0) return;

            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                BlockPos pos = borya.blockPosition();
                BlockState feet = world.getBlockState(pos);
                BlockState below = world.getBlockState(pos.below());

                if (feet.is(Blocks.POWDER_SNOW)) {
                    if (borya.onGround()) {
                        borya.push(0.0, 0.38, 0.0);
                        borya.hurtMarked = true;
                    }
                    long last = LAST_SNOW_TICK.getOrDefault(borya.getUUID(), -400L);
                    if (now - last > 100) {
                        LAST_SNOW_TICK.put(borya.getUUID(), now);
                        borya.bubble().сказать("Ай! Провалился в рыхлый снег!");
                    }
                    continue;
                }

                boolean onSnow = feet.is(Blocks.SNOW) || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW);
                boolean snowing = world.isRaining() && world.canSeeSky(pos) && world.getBiome(pos).value().coldEnoughToSnow(pos);

                if ((onSnow || snowing) && world.getNearestPlayer(borya, 12.0) != null) {
                    long last = LAST_SNOW_TICK.getOrDefault(borya.getUUID(), -400L);
                    if (now - last > 400 && borya.getRandom().nextInt(3) == 0) {
                        LAST_SNOW_TICK.put(borya.getUUID(), now);
                        world.sendParticles(ParticleTypes.SNOWFLAKE, borya.getX(), borya.getY() + 1.2, borya.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
                        if (borya.onGround()) {
                            borya.push(0.0, 0.18, 0.0);
                            borya.hurtMarked = true;
                        }
                        borya.bubble().сказать(SNOW_LINES[borya.getRandom().nextInt(SNOW_LINES.length)]);
                    }
                }
            }
        });
    }
}
