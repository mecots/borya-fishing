package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.List;

public class BoryaWolfProtection {

    private static final String[] WOLF_LINES = {
            "О, пёсель! Хороший мальчик!",
            "Ошейник красивый. Лапу дашь?",
            "Не рычи, я свой… ну почти!",
            "Мы теперь коллеги, получается?",
            "Косточку или рыбу? Конечно рыбу!",
            "Какой милый волчонок!"
    };

    public static void register() {
        // Полная защита: Боря не может нанести урон приручённому волку
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof Wolf wolf && wolf.isTame() && source.getEntity() instanceof BoryaEntity borya) {
                borya.setTarget(null);
                borya.bubble().сказать("Ой, это же свой пёсель! Не трогаю!");
                return false;
            }
            if (entity instanceof BoryaEntity borya && source.getEntity() instanceof Wolf wolf && wolf.isTame()) {
                wolf.setTarget(null);
                borya.setTarget(null);
                return false;
            }
            return true;
        });

        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                if (borya.getTarget() instanceof Wolf wolf && wolf.isTame()) {
                    borya.setTarget(null);
                }

                // Случайная реакция на пёсиля рядом примерно раз в 15–20 секунд
                if (world.getGameTime() % 300 == 0 && borya.getRandom().nextInt(2) == 0) {
                    List<Wolf> nearWolves = world.getEntitiesOfClass(Wolf.class, borya.getBoundingBox().inflate(7.0), Wolf::isTame);
                    if (!nearWolves.isEmpty()) {
                        Wolf wolf = nearWolves.get(0);
                        borya.getLookControl().setLookAt(wolf, 30.0F, 30.0F);
                        String line = WOLF_LINES[borya.getRandom().nextInt(WOLF_LINES.length)];
                        borya.bubble().сказать(line);
                    }
                }
            }
        });
    }
}
