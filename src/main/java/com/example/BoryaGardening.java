package com.example;

import com.example.fishing.BoryaCompanionData;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

public class BoryaGardening {
    public static void plantSeeds(BoryaEntity borya, ServerPlayer player) {
        if (!(borya.level() instanceof ServerLevel sl)) return;
        BlockPos origin = borya.blockPosition();
        int waterLvl = 0, hoeLvl = 0, seedsLvl = 0;
        if (borya instanceof BoryaCompanionAccess access) {
            BoryaCompanionData d = access.boryaFishing$getData();
            waterLvl = d.getUpgradeLevel(BoryaCompanionData.UpgradeType.GARDEN_WATERING);
            hoeLvl = d.getUpgradeLevel(BoryaCompanionData.UpgradeType.GARDEN_HOE);
            seedsLvl = d.getUpgradeLevel(BoryaCompanionData.UpgradeType.GARDEN_SEEDS);
        }

        if (hoeLvl > 0) {
            int tilled = 0;
            int maxTill = hoeLvl * 2;
            for (int dx = -3; dx <= 3 && tilled < maxTill; dx++) {
                for (int dz = -3; dz <= 3 && tilled < maxTill; dz++) {
                    BlockPos p = origin.offset(dx, -1, dz);
                    if ((sl.getBlockState(p).is(Blocks.GRASS_BLOCK) || sl.getBlockState(p).is(Blocks.DIRT))
                            && sl.getBlockState(p.above()).isAir() && sl.canSeeSky(p.above())) {
                        sl.setBlock(p, Blocks.FARMLAND.defaultBlockState(), 3);
                        tilled++;
                    }
                }
            }
        }

        int planted = 0;
        boolean foundFarmland = false;
        Block[] bonusCrops = {Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};

        outer:
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    BlockPos soil = origin.offset(dx, dy, dz);
                    BlockPos above = soil.above();
                    if (!sl.getBlockState(soil).is(Blocks.FARMLAND)) continue;
                    foundFarmland = true;
                    if (!sl.getBlockState(above).isAir()) continue;

                    Block crop = null;
                    if (seedsLvl > 0 && sl.random.nextInt(100) < seedsLvl * 20) {
                        crop = bonusCrops[sl.random.nextInt(Math.min(seedsLvl, bonusCrops.length))];
                    } else {
                        crop = takeSeedBlock(player);
                    }
                    if (crop == null) {
                        if (planted == 0) {
                            borya.bubble().сказать("У тебя нет семян в инвентаре!");
                            return;
                        }
                        break outer;
                    }
                    BlockState state = crop.defaultBlockState();
                    if (waterLvl > 0 && crop instanceof CropBlock cb) {
                        state = cb.getStateForAge(Math.min(cb.getMaxAge(), waterLvl * 2));
                    }
                    sl.setBlock(above, state, 3);
                    sl.playSound(null, above, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8f, 1.0f);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, above.getX() + 0.5, above.getY() + 0.3, above.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
                    planted++;
                }
            }
        }

        if (planted > 0) {
            borya.swing(InteractionHand.MAIN_HAND, true);
            borya.bubble().сказать("Посадил семена (" + planted + " шт.)!");
        } else if (!foundFarmland) {
            borya.bubble().сказать("Рядом нет вскопанной грядки!");
        } else {
            borya.bubble().сказать("Все грядки рядом уже засажены!");
        }
    }

    private static Block takeSeedBlock(ServerPlayer player) {
        Item[] seeds = {Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS};
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        for (int i = 0; i < seeds.length; i++) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!stack.isEmpty() && stack.is(seeds[i])) {
                    if (!player.isCreative()) stack.shrink(1);
                    return crops[i];
                }
            }
        }
        return null;
    }
}
