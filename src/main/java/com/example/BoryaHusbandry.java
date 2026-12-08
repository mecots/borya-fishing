package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BoryaHusbandry {

    private static class Task {
        final UUID playerId;
        final List<Animal> targets;
        final Item feedItem;
        int index = 0;
        int timeout = 240;

        Task(UUID playerId, List<Animal> targets, Item feedItem) {
            this.playerId = playerId;
            this.targets = targets;
            this.feedItem = feedItem;
        }
    }

    private static final Map<UUID, Task> TASKS = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                Task task = TASKS.get(borya.getUUID());
                if (task == null) continue;

                if (task.index >= task.targets.size() || task.timeout-- <= 0) {
                    TASKS.remove(borya.getUUID());
                    borya.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    borya.getNavigation().stop();
                    borya.bubble().сказать(task.index >= 2 ? "Готово! Животные размножились!" : "Не смог подойти к животным!");
                    continue;
                }

                Animal target = task.targets.get(task.index);
                if (!target.isAlive()) {
                    task.index++;
                    continue;
                }

                double distSq = borya.distanceToSqr(target);
                if (distSq > 6.25) {
                    borya.getNavigation().moveTo(target, 1.15D);
                } else {
                    borya.getNavigation().stop();
                    borya.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    borya.swing(InteractionHand.MAIN_HAND);
                    ServerPlayer sp = world.getServer().getPlayerList().getPlayer(task.playerId);
                    target.setInLove(sp);
                    world.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
                    world.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9f, 1.0f);
                    task.index++;
                }
            }
        });
    }

    public static void startBreeding(BoryaEntity borya, ServerPlayer player, boolean cows) {
        if (!(borya.level() instanceof ServerLevel world)) return;

        // Проверяем калитку рядом (загон)
        if (!hasFenceGateNearby(borya)) {
            borya.bubble().сказать("Сначала сделай калитку для загона!");
            return;
        }

        // Ищем 2 взрослых животных
        Class<? extends Animal> cls = cows ? Cow.class : Chicken.class;
        List<Animal> found = new ArrayList<>();
        for (Animal a : world.getEntitiesOfClass(cls, borya.getBoundingBox().inflate(24.0))) {
            if (a.isAlive() && !a.isBaby() && a.canFallInLove() && a.getAge() == 0) {
                found.add(a);
                if (found.size() == 2) break;
            }
        }
        if (found.size() < 2) {
            borya.bubble().сказать(cows ? "Рядом нужно минимум 2 взрослые коровы!" : "Рядом нужно минимум 2 взрослые курицы!");
            return;
        }

        // Проверяем и забираем корм (пшеница/сено для коров, семена для куриц)
        Item feedItem = cows ? Items.WHEAT : Items.WHEAT_SEEDS;
        if (!consumeFeed(player, feedItem, cows)) {
            borya.bubble().сказать(cows ? "Для коров нужно 2 пшеницы (сена)!" : "Для куриц нужно 2 семечка!");
            return;
        }

        borya.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(feedItem));
        TASKS.put(borya.getUUID(), new Task(player.getUUID(), found, feedItem));
        borya.bubble().сказать(cows ? "Иду кормить и размножать коров!" : "Иду кормить и размножать куриц!");
    }

    public static void stop(BoryaEntity borya) {
        if (TASKS.remove(borya.getUUID()) != null) {
            borya.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            borya.getNavigation().stop();
            borya.bubble().сказать("Останавливаю животноводство.");
        }
    }

    private static boolean hasFenceGateNearby(BoryaEntity borya) {
        BlockPos o = borya.blockPosition();
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                for (int dy = -4; dy <= 4; dy++) {
                    if (borya.level().getBlockState(o.offset(dx, dy, dz)).is(BlockTags.FENCE_GATES)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean consumeFeed(ServerPlayer player, Item item, boolean allowHay) {
        if (player.isCreative()) return true;
        int need = 2;
        int have = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item) || (allowHay && st.is(Items.HAY_BLOCK))) {
                have += st.is(Items.HAY_BLOCK) ? st.getCount() * 9 : st.getCount();
            }
        }
        if (have < need) return false;

        int left = need;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) {
                int take = Math.min(left, st.getCount());
                st.shrink(take);
                left -= take;
            }
        }
        return left == 0;
    }
}
