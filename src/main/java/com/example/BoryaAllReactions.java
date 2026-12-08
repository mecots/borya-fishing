package com.example;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BoryaAllReactions {

    private static final Map<UUID, Long> LAST_REACT = new HashMap<>();
    private static final Map<UUID, String> LAST_ITEM = new HashMap<>();
    private static final Map<Item, String> SPECIAL_ITEMS = new HashMap<>();

    static {
        SPECIAL_ITEMS.put(Items.DIAMOND, "Ого, настоящий алмаз! Блестит невероятно!");
        SPECIAL_ITEMS.put(Items.EMERALD, "Изумруд! Жители за него душу продадут!");
        SPECIAL_ITEMS.put(Items.NETHERITE_INGOT, "Незеритовый слиток! Да ты богач!");
        SPECIAL_ITEMS.put(Items.GOLD_INGOT, "Золотишко! Красиво переливается!");
        SPECIAL_ITEMS.put(Items.IRON_INGOT, "Железо всегда пригодится для дела!");
        SPECIAL_ITEMS.put(Items.GOLDEN_APPLE, "Золотое яблочко! Выглядит очень дорого и вкусно!");
        SPECIAL_ITEMS.put(Items.ENCHANTED_GOLDEN_APPLE, "Зачарованное яблоко?! Береги его как зеницу ока!");
        SPECIAL_ITEMS.put(Items.TOTEM_OF_UNDYING, "Тотем бессмертия! С ним не страшно идти куда угодно!");
        SPECIAL_ITEMS.put(Items.ELYTRA, "Элитры! Научишь меня летать?");
        SPECIAL_ITEMS.put(Items.TRIDENT, "Трезубец! Прямо как у морского царя!");
        SPECIAL_ITEMS.put(Items.FISHING_ROD, "О, удочка! Пошли на реку рыбу таскать!");
        SPECIAL_ITEMS.put(Items.TNT, "Эй, только не поджигай этот динамит рядом со мной!");
        SPECIAL_ITEMS.put(Items.FLINT_AND_STEEL, "Огниво! Только ничего не подожги случайно!");
        SPECIAL_ITEMS.put(Items.ENDER_PEARL, "Жемчуг эндера — аккуратнее, не телепортируйся в стену!");
        SPECIAL_ITEMS.put(Items.LAVA_BUCKET, "Ведро лавы?! Держи его подальше от моих лап!");
        SPECIAL_ITEMS.put(Items.WATER_BUCKET, "Ведро воды — всегда спасёт при падении!");
        SPECIAL_ITEMS.put(Items.SHIELD, "Щит! Отлично защитит от скелетов и криперов.");
        SPECIAL_ITEMS.put(Items.BONE, "Косточка? Я больше по рыбе, а вот пёселям понравится!");
        SPECIAL_ITEMS.put(Items.COMPASS, "Компас! С ним мы точно не заблудимся.");
        SPECIAL_ITEMS.put(Items.CLOCK, "Часики тикают… скоро закат или рассвет?");
        SPECIAL_ITEMS.put(Items.SPYGLASS, "Подзорная труба! Что там на горизонте?");
        SPECIAL_ITEMS.put(Items.BEDROCK, "Откуда у тебя бедрок?! Ты в креативе?");
        SPECIAL_ITEMS.put(Items.COOKED_COD, "Жареная треска! Моё любимое лакомство!");
        SPECIAL_ITEMS.put(Items.COOKED_SALMON, "Лосось! Пахнет просто обалденно!");
        SPECIAL_ITEMS.put(Items.TORCH, "Факел — темнота нам не страшна!");
        SPECIAL_ITEMS.put(Items.SADDLE, "Седло! На кого собрался садиться?");
        SPECIAL_ITEMS.put(Items.LEAD, "Поводок! Надеюсь, это не для меня?");
        SPECIAL_ITEMS.put(Items.NAME_TAG, "Бирка! Меня уже зовут Боря, не переименовывай!");
        SPECIAL_ITEMS.put(Items.BOOK, "Книжка! Почитаем что-нибудь умное?");
        SPECIAL_ITEMS.put(Items.ENCHANTED_BOOK, "Волшебная книга! Чувствую в ней магию!");
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            long now = world.getGameTime();
            if (now % 30 != 0) return;

            for (BoryaEntity borya : world.getEntities(EntityTypeTest.forClass(BoryaEntity.class), b -> b.isAlive())) {
                Player player = world.getNearestPlayer(borya, 8.0);
                if (player == null) continue;

                ItemStack stack = player.getMainHandItem();
                if (stack.isEmpty()) continue;

                String key = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (key.equals(LAST_ITEM.get(borya.getUUID()))) continue;
                if (now - LAST_REACT.getOrDefault(borya.getUUID(), -300L) < 160) continue;

                LAST_ITEM.put(borya.getUUID(), key);
                LAST_REACT.put(borya.getUUID(), now);
                borya.getLookControl().setLookAt(player, 30.0F, 30.0F);
                borya.bubble().сказать(buildItemLine(stack, key));
            }
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world.isClientSide) return;
            List<BoryaEntity> near = world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(12.0));
            if (near.isEmpty()) return;

            BoryaEntity borya = near.get(0);
            long now = world.getGameTime();
            if (now - LAST_REACT.getOrDefault(borya.getUUID(), -300L) < 140) return;

            LAST_REACT.put(borya.getUUID(), now);
            borya.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            borya.bubble().сказать(buildBlockLine(state.getBlock(), false));
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof BlockItem blockItem)) return InteractionResult.PASS;

            List<BoryaEntity> near = world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(12.0));
            if (near.isEmpty()) return InteractionResult.PASS;

            BoryaEntity borya = near.get(0);
            long now = world.getGameTime();
            if (now - LAST_REACT.getOrDefault(borya.getUUID(), -300L) < 140) return InteractionResult.PASS;

            LAST_REACT.put(borya.getUUID(), now);
            borya.getLookControl().setLookAt(player, 30.0F, 30.0F);
            borya.bubble().сказать(buildBlockLine(blockItem.getBlock(), true));
            return InteractionResult.PASS;
        });
    }

    private static String buildItemLine(ItemStack stack, String key) {
        Item item = stack.getItem();
        if (SPECIAL_ITEMS.containsKey(item)) {
            return SPECIAL_ITEMS.get(item);
        }

        String name = stack.getHoverName().getString();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String ns = id.getNamespace();
        if (!ns.equals("minecraft") && !ns.equals("mcfriend") && !ns.equals("mcfriend-100")) {
            String modName = FabricLoader.getInstance().getModContainer(ns).map(c -> c.getMetadata().getName()).orElse(ns);
            return "Ого, «" + name + "» из мода «" + modName + "»! Интересная вещь!";
        }
        if (stack.has(DataComponents.FOOD)) {
            return "Ммм, «" + name + "»! Поделишься кусочком?";
        }
        if (item instanceof SwordItem) return "Острый «" + name + "»! Монстрам не поздоровится!";
        if (item instanceof PickaxeItem) return "«" + name + "» — пора копать руду в шахте!";
        if (item instanceof AxeItem) return "«" + name + "» — отлично рубит деревья и щиты!";
        if (item instanceof ShovelItem) return "«" + name + "» — удобно копать землю и песок.";
        if (item instanceof HoeItem) return "«" + name + "» — время заняться фермерством!";
        if (item instanceof BowItem || item instanceof CrossbowItem) return "«" + name + "»! Главное, в меня не попади!";
        if (item instanceof ArmorItem) return "Крепкая броня: «" + name + "»!";
        if (item instanceof PotionItem) return "Загадочное зелье: «" + name + "»… какой у него эффект?";
        if (item instanceof SpawnEggItem) return "Ого, «" + name + "»! Кого вызывать будем?";
        if (item instanceof BlockItem) return "Строительный блок «" + name + "» — что построишь?";

        String[] byHash = {
                "Любопытный предмет — «" + name + "»!",
                "Для чего пригодится «" + name + "»?",
                "О, «" + name + "»! Хорошая находка!",
                "Смотрю, у тебя в руках «" + name + "»."
        };
        return byHash[Math.abs(key.hashCode()) % byHash.length];
    }

    private static String buildBlockLine(Block block, boolean placed) {
        String name = block.getName().getString();
        String key = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (block == Blocks.LAVA || block == Blocks.FIRE || block == Blocks.MAGMA_BLOCK || block == Blocks.CACTUS) {
            return "Осторожнее с «" + name + "», можно обжечься!";
        }
        if (key.contains("ore")) return "О, «" + name + "»! Отличная добыча!";
        if (key.contains("chest") || key.contains("barrel")) return "«" + name + "» — посмотрим, что внутри?";
        if (key.contains("bed")) return "«" + name + "»! Уютное место для сна!";
        return placed
                ? "О, поставил «" + name + "»! Неплохо смотрится!"
                : "Добыл «" + name + "»? Пригодится!";
    }
}
