package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BoryaTntReaction {

    private static final Map<UUID, Long> LAST_PANIC_TICK = new HashMap<>();
    private static final String[] TNT_LINES = {
            "ТНТ ШИПИТ! БЕЖИМ!",
            "ААА! Сейчас рванёт! Отбегай!",
            "Кто поджёг динамит?! Спасаемся!",
            "Ой-ой-ой, бегом отсюда!"
    };

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            long now = world.getGameTime();
            if (now % 3 != 0) return;

            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                List<PrimedTnt> tnts = world.getEntitiesOfClass(PrimedTnt.class, borya.getBoundingBox().inflate(10.0));
                if (tnts.isEmpty()) continue;

                PrimedTnt tnt = tnts.get(0);
                Vec3 diff = borya.position().subtract(tnt.position());
                Vec3 dir = (diff.lengthSqr() < 0.01) ? new Vec3(1, 0, 0) : diff.normalize();
                Vec3 runTo = borya.position().add(dir.scale(10.0));

                borya.getNavigation().moveTo(runTo.x, runTo.y, runTo.z, 1.45D);

                long last = LAST_PANIC_TICK.getOrDefault(borya.getUUID(), -100L);
                if (now - last > 80) {
                    LAST_PANIC_TICK.put(borya.getUUID(), now);
                    if (borya.onGround()) {
                        borya.push(0.0, 0.25, 0.0);
                        borya.hurtMarked = true;
                    }
                    borya.bubble().сказать(TNT_LINES[borya.getRandom().nextInt(TNT_LINES.length)]);
                }
            }
        });
    }
}
