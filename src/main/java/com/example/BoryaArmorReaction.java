package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BoryaArmorReaction {

    private static final Map<UUID, String> LAST_ARMOR = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getGameTime() % 40 != 0) return;

            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                Player player = world.getNearestPlayer(borya, 8.0);
                if (player == null) continue;

                ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
                ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);

                if (head.isEmpty() || chest.isEmpty() || legs.isEmpty() || feet.isEmpty()) {
                    LAST_ARMOR.remove(borya.getUUID());
                    continue;
                }

                ResourceLocation hId = BuiltInRegistries.ITEM.getKey(head.getItem());
                ResourceLocation cId = BuiltInRegistries.ITEM.getKey(chest.getItem());
                ResourceLocation lId = BuiltInRegistries.ITEM.getKey(legs.getItem());
                ResourceLocation fId = BuiltInRegistries.ITEM.getKey(feet.getItem());

                String signature = hId + "|" + cId + "|" + lId + "|" + fId;
                if (signature.equals(LAST_ARMOR.get(borya.getUUID()))) continue;
                LAST_ARMOR.put(borya.getUUID(), signature);

                borya.getLookControl().setLookAt(player, 30.0F, 30.0F);
                borya.bubble().сказать(buildArmorLine(chest, hId, cId, lId, fId));
            }
        });
    }

    private static String buildArmorLine(ItemStack chest, ResourceLocation h, ResourceLocation c, ResourceLocation l, ResourceLocation f) {
        String ns = c.getNamespace();
        boolean sameMod = ns.equals(h.getNamespace()) && ns.equals(l.getNamespace()) && ns.equals(f.getNamespace());

        if (sameMod && !ns.equals("minecraft")) {
            String modName = FabricLoader.getInstance().getModContainer(ns).map(m -> m.getMetadata().getName()).orElse(ns);
            return "Ого, полный сет брони из мода «" + modName + "» («" + chest.getHoverName().getString() + "»)! Очень круто смотрится!";
        }

        String mat = c.getPath().split("_")[0];
        boolean sameSet = h.getPath().startsWith(mat) && l.getPath().startsWith(mat) && f.getPath().startsWith(mat);
        if (!sameSet) {
            return "Полная броня собрана — хоть и из разных сетов, но защита отличная!";
        }

        return switch (mat) {
            case "leather" -> "Полный кожаный сет! Уютно, легко и тепло!";
            case "chainmail" -> "Полный кольчужный сет! Выглядишь как настоящий воин!";
            case "iron" -> "Полный железный сет! Надёжная броня рыцаря!";
            case "golden" -> "Весь в золоте! Теперь пиглины тебя точно зауважают!";
            case "diamond" -> "Полный алмазный сет! Вот это настоящая мощь!";
            case "netherite" -> "Фулл незерит?! Да ты вообще непобедимый!";
            default -> "Ого, полный комплект «" + chest.getHoverName().getString() + "»! Впечатляет!";
        };
    }
}
