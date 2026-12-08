package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BoryaModStudy {

    private static final Set<String> STUDIED_MODS = new HashSet<>();
    private static final Set<String> STUDIED_ITEMS = new HashSet<>();

    public static void register() {
        // 1. Боря сам изучает установленные игроком моды рядом с ним (~раз в 25 сек)
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getGameTime() % 500 != 0) return;
            List<ModContainer> playerMods = getInstalledPlayerMods();
            if (playerMods.isEmpty()) return;

            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                Player nearest = world.getNearestPlayer(borya, 10.0);
                if (nearest == null || borya.getRandom().nextInt(2) != 0) continue;

                ModContainer mod = playerMods.get(borya.getRandom().nextInt(playerMods.size()));
                String modId = mod.getMetadata().getId();
                String modName = mod.getMetadata().getName();
                boolean firstTime = STUDIED_MODS.add(modId);

                String sampleName = findSampleFromMod(borya, modId);
                borya.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
                world.sendParticles(ParticleTypes.ENCHANT, borya.getX(), borya.getY() + 1.3, borya.getZ(), 10, 0.35, 0.35, 0.35, 0.08);

                if (firstTime) {
                    borya.bubble().сказать(sampleName != null
                            ? "Вижу мод «" + modName + "»! Там есть «" + sampleName + "» — давай изучим!"
                            : "Ого, у тебя установлен мод «" + modName + "»! Изучаю его!");
                } else if (sampleName != null) {
                    borya.bubble().сказать("Изучаю мод «" + modName + "»… интересно, как работает «" + sampleName + "»?");
                } else {
                    borya.bubble().сказать("Продолжаю изучать твой мод «" + modName + "»!");
                }
            }
        });

        // 2. Shift + ПКМ по Боре с предметом из любого установленного мода
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || !(entity instanceof BoryaEntity borya)) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isShiftKeyDown() || stack.isEmpty()) return InteractionResult.PASS;

            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String ns = id.getNamespace();
            if (isSystemMod(ns)) return InteractionResult.PASS;

            if (!world.isClientSide && player instanceof ServerPlayer sp) {
                studyThing(borya, sp, ns, id.toString(), stack.getHoverName().getString());
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        });

        // 3. Когда игрок рядом с Борей ломает блок из установленного мода
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide || !(player instanceof ServerPlayer sp)) return;
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            String ns = id.getNamespace();
            if (isSystemMod(ns)) return;

            List<BoryaEntity> near = world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(12.0));
            if (!near.isEmpty()) {
                studyThing(near.get(0), sp, ns, id.toString(), state.getBlock().getName().getString());
            }
        });
    }

    private static List<ModContainer> getInstalledPlayerMods() {
        List<ModContainer> result = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (!isSystemMod(mod.getMetadata().getId())) {
                result.add(mod);
            }
        }
        return result;
    }

    private static boolean isSystemMod(String id) {
        return id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")
                || id.equals("fabric") || id.startsWith("fabric-") || id.equals("mixinextras")
                || id.equals("mcfriend") || id.equals("mcfriend-100");
    }

    private static String findSampleFromMod(BoryaEntity borya, String modId) {
        List<String> names = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(modId)) {
                names.add(Component.translatable(item.getDescriptionId()).getString());
                if (names.size() >= 15) break;
            }
        }
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(modId)) {
                names.add(type.getDescription().getString());
                if (names.size() >= 25) break;
            }
        }
        return names.isEmpty() ? null : names.get(borya.getRandom().nextInt(names.size()));
    }

    private static void studyThing(BoryaEntity borya, ServerPlayer player, String modId, String itemKey, String displayName) {
        String modName = FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getName())
                .orElse(modId);

        boolean newMod = STUDIED_MODS.add(modId);
        boolean newItem = STUDIED_ITEMS.add(itemKey);

        borya.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (borya.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, borya.getX(), borya.getY() + 1.3, borya.getZ(), 12, 0.4, 0.4, 0.4, 0.1);
        }
        borya.level().playSound(null, borya.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.9f, 1.1f);

        if (borya instanceof BoryaCompanionAccess access) {
            access.boryaFishing$getData().friendshipPoints += newMod ? 10 : (newItem ? 3 : 1);
        }

        if (newMod) {
            borya.bubble().сказать("Ого! Новый мод «" + modName + "»! Изучаем «" + displayName + "» вместе!");
        } else if (newItem) {
            borya.bubble().сказать("Интересно! «" + displayName + "» из мода «" + modName + "». Записал!");
        } else {
            borya.bubble().сказать("Это «" + displayName + "» из «" + modName + "», мы его уже знаем!");
        }
    }
}
