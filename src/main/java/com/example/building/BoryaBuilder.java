package com.example.building;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class BoryaBuilder {

    public enum Project { NONE, FARM, HOUSE }
    private enum Phase { IDLE, GATHERING, BUILDING }

    private record Step(BlockPos pos, BlockState state) {}

    private Project project = Project.NONE;
    private Phase phase = Phase.IDLE;
    private BlockPos gatherTarget = null;
    private int gatherTicks = 0;
    private int buildTickDelay = 0;
    private int stepIndex = 0;
    private final List<Step> steps = new ArrayList<>();

    public boolean isActive() {
        return phase != Phase.IDLE;
    }

    public void start(BoryaEntity borya, Project type) {
        stop(borya, false);
        BlockPos base = findOpenOutdoorSpot(borya);
        if (base == null) {
            borya.bubble().сказать("Выведи меня на улицу, тут крыша мешает!");
            return;
        }

        this.project = type;
        this.steps.clear();
        this.stepIndex = 0;

        if (type == Project.FARM) {
            prepareFarm(base);
            borya.bubble().сказать("Иду на улицу искать землю для грядки!");
        } else if (type == Project.HOUSE) {
            prepareHouse(base);
            borya.bubble().сказать("Иду на поляну искать дерево для домика!");
        }

        this.gatherTarget = findResource(borya, type == Project.HOUSE);
        this.gatherTicks = 120;
        this.phase = Phase.GATHERING;
    }

    public void stop(BoryaEntity borya, boolean speak) {
        this.phase = Phase.IDLE;
        this.project = Project.NONE;
        this.gatherTarget = null;
        this.steps.clear();
        this.stepIndex = 0;
        borya.getNavigation().stop();
        if (speak) {
            borya.bubble().сказать("Ладно, стройку отменяю!");
        }
    }

    public void tick(BoryaEntity borya) {
        if (borya.level().isClientSide || phase == Phase.IDLE) return;

        if (phase == Phase.GATHERING) {
            if (gatherTarget != null && gatherTicks-- > 0) {
                double distSq = borya.blockPosition().distSqr(gatherTarget);
                if (distSq > 6.0) {
                    borya.getNavigation().moveTo(gatherTarget.getX() + 0.5, gatherTarget.getY(), gatherTarget.getZ() + 0.5, 1.15D);
                    return;
                }
                borya.getNavigation().stop();
                borya.getLookControl().setLookAt(gatherTarget.getX() + 0.5, gatherTarget.getY(), gatherTarget.getZ() + 0.5);
                borya.swing(InteractionHand.MAIN_HAND);
                borya.level().playSound(null, gatherTarget, SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 0.7f, 1.0f);
            }
            phase = Phase.BUILDING;
            borya.bubble().сказать("Ресурсы собрал, иду строить на поляну!");
            return;
        }

        if (phase == Phase.BUILDING) {
            if (stepIndex >= steps.size()) {
                String msg = (project == Project.FARM) ? "Грядка готова!" : "Домик построен!";
                stop(borya, false);
                borya.bubble().сказать(msg);
                return;
            }

            Step step = steps.get(stepIndex);
            double distSq = borya.blockPosition().distSqr(step.pos);
            if (distSq > 16.0) {
                borya.getNavigation().moveTo(step.pos.getX() + 0.5, step.pos.getY(), step.pos.getZ() + 0.5, 1.15D);
            }

            if (++buildTickDelay < 6) return;
            buildTickDelay = 0;

            Level lvl = borya.level();
            borya.getLookControl().setLookAt(step.pos.getX() + 0.5, step.pos.getY(), step.pos.getZ() + 0.5);
            borya.swing(InteractionHand.MAIN_HAND);
            lvl.setBlock(step.pos, step.state, 3);
            lvl.playSound(null, step.pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7f, 1.0f);
            stepIndex++;
        }
    }

    private BlockPos findOpenOutdoorSpot(BoryaEntity borya) {
        Level lvl = borya.level();
        BlockPos origin = borya.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -28; dx <= 28; dx += 2) {
            for (int dz = -28; dz <= 28; dz += 2) {
                if (dx * dx + dz * dz < 25) continue; // не прямо под ногами
                for (int dy = -4; dy <= 5; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (!lvl.canSeeSky(p)) continue;
                    BlockState ground = lvl.getBlockState(p.below());
                    if (ground.isAir() || ground.is(BlockTags.PLANKS) || ground.is(Blocks.WATER)) continue;
                    if (!lvl.getBlockState(p).getCollisionShape(lvl, p).isEmpty()) continue;
                    if (!lvl.getBlockState(p.above()).getCollisionShape(lvl, p.above()).isEmpty()) continue;

                    double d = origin.distSqr(p);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private BlockPos findResource(BoryaEntity borya, boolean needWood) {
        BlockPos origin = borya.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -24; dx <= 24; dx += 2) {
            for (int dz = -24; dz <= 24; dz += 2) {
                for (int dy = -3; dy <= 5; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState st = borya.level().getBlockState(p);
                    boolean match = needWood ? st.is(BlockTags.LOGS) : st.is(Blocks.GRASS_BLOCK);
                    if (match) {
                        double d = origin.distSqr(p);
                        if (d < bestDist) {
                            bestDist = d;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    private void prepareFarm(BlockPos base) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos p = base.offset(x, -1, z);
                if (x == 0 && z == 0) {
                    steps.add(new Step(p, Blocks.WATER.defaultBlockState()));
                } else {
                    steps.add(new Step(p, Blocks.FARMLAND.defaultBlockState()));
                    steps.add(new Step(p.above(), Blocks.WHEAT.defaultBlockState()));
                }
            }
        }
    }

    private void prepareHouse(BlockPos base) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                steps.add(new Step(base.offset(x, -1, z), Blocks.OAK_PLANKS.defaultBlockState()));
            }
        }
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        if (x == 2 && z == 0 && y < 2) {
                            steps.add(new Step(base.offset(x, y, z), Blocks.AIR.defaultBlockState()));
                        } else if (y == 1 && ((x == 2 && z == 4) || (z == 2 && (x == 0 || x == 4)))) {
                            steps.add(new Step(base.offset(x, y, z), Blocks.GLASS_PANE.defaultBlockState()));
                        } else {
                            steps.add(new Step(base.offset(x, y, z), Blocks.OAK_PLANKS.defaultBlockState()));
                        }
                    }
                }
            }
        }
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                steps.add(new Step(base.offset(x, 3, z), Blocks.SPRUCE_PLANKS.defaultBlockState()));
            }
        }
        steps.add(new Step(base.offset(2, 0, 2), Blocks.TORCH.defaultBlockState()));
    }
}
