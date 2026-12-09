package com.example.mixin;

import com.example.BoryaCompanionAccess;
import com.example.fishing.BoryaBobber;
import com.example.building.BoryaBuilder;
import com.example.fishing.BoryaCompanionData;
import com.example.network.BoryaPackets;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Sounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoryaEntity.class)
public abstract class BoryaEntityMixin implements BoryaCompanionAccess {

    @Unique private final BoryaCompanionData boryaFishing$data = new BoryaCompanionData();
    @Unique private int boryaFishing$biteWaitTicks = 0;
    @Unique private long boryaFishing$lastPetTick = -100L;
    @Unique private int boryaFishing$activeFisherId = -1;
    @Unique private BlockPos boryaFishing$targetWater = null;
    @Unique private BlockPos boryaFishing$targetShore = null;
    @Unique private int boryaFishing$walkTimeout = 0;
    @Unique private ItemStack boryaFishing$prevHandItem = ItemStack.EMPTY;
    @Unique private final BoryaBobber boryaFishing$bobber = new BoryaBobber();
    @Unique private final BoryaBuilder boryaFishing$builder = new BoryaBuilder();

    @Override
    public BoryaCompanionData boryaFishing$getData() {
        return boryaFishing$data;
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void onInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (hand != InteractionHand.MAIN_HAND) return;
        BoryaEntity self = (BoryaEntity) (Object) this;
        ItemStack stack = player.getItemInHand(hand);

        if (!boryaFishing$data.hasRod && stack.is(Items.FISHING_ROD)) {
            if (!self.level().isClientSide) {
                boryaFishing$data.hasRod = true;
                if (!player.isCreative()) stack.shrink(1);
                self.bubble().сказать("О, удочка! Теперь можно рыбачить!");
                self.level().playSound(null, self.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.8f, 1.1f);
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
            return;
        }

        if (player.isShiftKeyDown() && stack.isEmpty()) {
            if (!self.level().isClientSide && player instanceof ServerPlayer sp) {
                boryaFishing$pet(sp);
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
        }
    }
    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        if (self.level().isClientSide) return;
        boryaFishing$builder.tick(self);

        if (boryaFishing$data.fishingState == BoryaCompanionData.FishingState.WAITING) {
            if (boryaFishing$targetWater == null) {
                boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;
                boryaFishing$restoreHand(self);
        boryaFishing$bobber.remove();
                return;
            }

            if (boryaFishing$targetShore != null) {
                double distSq = self.blockPosition().distSqr(boryaFishing$targetShore);
                if (distSq > 6.25) {
                    if (boryaFishing$walkTimeout-- > 0) {
                        self.getNavigation().moveTo(
                                boryaFishing$targetShore.getX() + 0.5,
                                boryaFishing$targetShore.getY(),
                                boryaFishing$targetShore.getZ() + 0.5,
                                1.15D
                        );
                        return;
                    } else {
                        // Не смог дойти до воды — отменяем, не ловим с воздуха
                        self.getNavigation().stop();
                        boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;
                        boryaFishing$targetWater = null;
                        boryaFishing$targetShore = null;
                    boryaFishing$bobber.cast(self);
                        boryaFishing$restoreHand(self);
        boryaFishing$bobber.remove();
                        self.bubble().сказать("Не могу дойти до воды!");
                        boryaFishing$syncFisher(self, "Боря не смог дойти до воды.");
                        return;
                    }
                } else {
                    self.getNavigation().stop();
                    self.getLookControl().setLookAt(boryaFishing$targetWater.getX() + 0.5, boryaFishing$targetWater.getY(), boryaFishing$targetWater.getZ() + 0.5);
                    self.swing(InteractionHand.MAIN_HAND);
                    boryaFishing$targetShore = null;
                    boryaFishing$bobber.cast(self);
                }
            }

            self.getLookControl().setLookAt(boryaFishing$targetWater.getX() + 0.5, boryaFishing$targetWater.getY(), boryaFishing$targetWater.getZ() + 0.5);

            boryaFishing$bobber.tick(self, boryaFishing$targetWater, boryaFishing$biteWaitTicks);
            if (--boryaFishing$biteWaitTicks <= 0) {
                boryaFishing$catchFish(self);
                int reduction = boryaFishing$data.baitLevel * 10;
                int minTicks = Math.max(30, 80 - reduction);
                int maxTicks = Math.max(50, 140 - reduction);
                boryaFishing$biteWaitTicks = minTicks + self.getRandom().nextInt(maxTicks - minTicks + 1);
            }
        }
    }

    @Unique
    private void boryaFishing$catchFish(BoryaEntity self) {
        self.swing(InteractionHand.MAIN_HAND);
        float rareChance = 0.05f + (boryaFishing$data.rodLevel * 0.04f) + boryaFishing$data.getFriendshipLuckBonus();
        BoryaCompanionData.FishType caught;
        if (self.getRandom().nextFloat() < rareChance) {
            caught = BoryaCompanionData.FishType.GOLDEN_CRUCIAN;
        } else {
            BoryaCompanionData.FishType[] common = {
                    BoryaCompanionData.FishType.CARP,
                    BoryaCompanionData.FishType.PERCH,
                    BoryaCompanionData.FishType.PIKE
            };
            caught = common[self.getRandom().nextInt(common.length)];
        }
        int amount = (self.getRandom().nextFloat() < boryaFishing$data.gearLevel * 0.10f) ? 2 : 1;
        boryaFishing$data.caughtFish.merge(caught, amount, Integer::sum);

        if (self.level() instanceof ServerLevel sl && boryaFishing$targetWater != null) {
            sl.sendParticles(ParticleTypes.SPLASH, boryaFishing$targetWater.getX() + 0.5, boryaFishing$targetWater.getY() + 1.0, boryaFishing$targetWater.getZ() + 0.5, 10, 0.25, 0.2, 0.25, 0.1);
        }
        self.level().playSound(null, self.blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.8f, 1.2f);

        Player nearest = self.level().getNearestPlayer(self, 14.0);
        if (nearest != null) {
            self.bubble().сказать(caught.rare
                    ? "Ого! Поймал редкого: " + caught.displayName + "!"
                    : "Клюнуло! Поймал: " + caught.displayName + " x" + amount + "!");
        }
        boryaFishing$syncFisher(self, "Поймано: " + caught.displayName + " x" + amount);
    }

    @Unique
    private void boryaFishing$findNearestWaterAndShore(BoryaEntity self) {
        BlockPos origin = self.blockPosition();
        BlockPos bestWater = null;
        BlockPos bestShore = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
                for (int dy = -6; dy <= 6; dy++) {
                    BlockPos water = origin.offset(dx, dy, dz);
                    if (self.level().getFluidState(water).is(FluidTags.WATER)
                            && self.level().getBlockState(water.above()).getCollisionShape(self.level(), water.above()).isEmpty()) {
                        for (Direction dir : Direction.Plane.HORIZONTAL) {
                            BlockPos shore = water.relative(dir).above();
                            if (!self.level().getBlockState(shore.below()).getCollisionShape(self.level(), shore.below()).isEmpty()
                                    && !self.level().getFluidState(shore.below()).is(FluidTags.WATER)
                                    && self.level().getBlockState(shore).getCollisionShape(self.level(), shore).isEmpty()
                                    && self.level().getBlockState(shore.above()).getCollisionShape(self.level(), shore.above()).isEmpty()) {
                                double d = origin.distSqr(shore);
                                if (d < bestDist) {
                                    bestDist = d;
                                    bestWater = water;
                                    bestShore = shore;
                                }
                            }
                        }
                    }
                }
            }
        }
        boryaFishing$targetWater = bestWater;
        boryaFishing$targetShore = bestShore;
    }

    @Unique
    private void boryaFishing$restoreHand(BoryaEntity self) {
        self.setItemSlot(EquipmentSlot.MAINHAND, boryaFishing$prevHandItem.copy());
        boryaFishing$prevHandItem = ItemStack.EMPTY;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void onSaveNbt(CompoundTag tag, CallbackInfo ci) {
        tag.put("BoryaFishingData", boryaFishing$data.save());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void onLoadNbt(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("BoryaFishingData")) {
            boryaFishing$data.load(tag.getCompound("BoryaFishingData"));
        }
    }

    @Override
    public void boryaFishing$castRod(ServerPlayer player) {
        if (!boryaFishing$data.hasRod || boryaFishing$data.fishingState != BoryaCompanionData.FishingState.IDLE) return;
        BoryaEntity self = (BoryaEntity) (Object) this;

        boryaFishing$findNearestWaterAndShore(self);
        if (boryaFishing$targetShore == null || boryaFishing$targetWater == null) {
            self.bubble().сказать("Рядом нет воды или реки!");
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Рядом нет воды!"));
            return;
        }

        boryaFishing$activeFisherId = player.getId();
        boryaFishing$data.fishingState = BoryaCompanionData.FishingState.WAITING;
        boryaFishing$prevHandItem = self.getMainHandItem().copy();
        self.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
        boryaFishing$walkTimeout = 240; // до 12 секунд пути
        self.getNavigation().moveTo(boryaFishing$targetShore.getX() + 0.5, boryaFishing$targetShore.getY(), boryaFishing$targetShore.getZ() + 0.5, 1.15D);
        self.bubble().сказать("Иду к реке порыбачить!");

        int reduction = boryaFishing$data.baitLevel * 10;
        boryaFishing$biteWaitTicks = Math.max(30, 80 - reduction);
        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
    }

    @Override
    public void boryaFishing$reelIn(ServerPlayer player) {
        boryaFishing$giveFish(player);
    }

    @Override
    public void boryaFishing$sellAll(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        int earned = 0;
        float mult = 1.0f + (boryaFishing$data.gearLevel * 0.15f);
        for (BoryaCompanionData.FishType type : BoryaCompanionData.FishType.values()) {
            int count = boryaFishing$data.caughtFish.getOrDefault(type, 0);
            if (count > 0) {
                earned += Math.round(count * type.sellPrice * mult);
                boryaFishing$data.caughtFish.put(type, 0);
            }
        }
        if (earned > 0) {
            boryaFishing$data.currency += earned;
            self.level().playSound(null, self.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 0.8f, 1.0f);
            self.bubble().сказать("Продали рыбу на " + earned + " монет!");
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Продано на " + earned + " монет!"));
        }
    }

    @Override
    public void boryaFishing$giveFish(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;
        boryaFishing$targetWater = null;
        boryaFishing$targetShore = null;
                    boryaFishing$bobber.cast(self);
        boryaFishing$restoreHand(self);
        boryaFishing$bobber.remove();

        int given = 0;
        for (BoryaCompanionData.FishType type : BoryaCompanionData.FishType.values()) {
            int count = boryaFishing$data.caughtFish.getOrDefault(type, 0);
            if (count > 0) {
                player.getInventory().placeItemBackInInventory(new ItemStack(type.mcItem, count));
                boryaFishing$data.caughtFish.put(type, 0);
                given += count;
            }
        }
        self.bubble().сказать(given > 0 ? "Заканчиваю! Вот весь улов (" + given + " шт.)!" : "Заканчиваю рыбалку!");
        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false,
                given > 0 ? "Боря отдал улов: " + given + " шт." : "Рыбалка остановлена."));
    }

    @Override
    public void boryaFishing$buyUpgrade(ServerPlayer player, BoryaCompanionData.UpgradeType type) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        int lvl = boryaFishing$data.getUpgradeLevel(type);
        if (lvl >= type.maxLevel) return;
        int cost = type.getNextCost(lvl);
        if (boryaFishing$data.currency >= cost) {
            boryaFishing$data.currency -= cost;
            boryaFishing$data.incrementUpgrade(type);
            self.level().playSound(null, self.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.5f, 1.3f);
            self.bubble().сказать("О, новая «" + type.title + "»!");
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Улучшено: " + type.title));
        }
    }

    @Override
    public void boryaFishing$pet(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        long now = self.level().getGameTime();
        if (now - boryaFishing$lastPetTick < 50) return;
        boryaFishing$lastPetTick = now;

        boryaFishing$data.friendshipPoints += 5;
        player.swing(InteractionHand.MAIN_HAND, true);
        self.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (self.onGround()) {
            self.push(0.0, 0.32, 0.0);
            self.hurtMarked = true;
        }
        if (self.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, self.getX(), self.getY() + 1.2, self.getZ(), 6, 0.35, 0.35, 0.35, 0.05);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, self.getX(), self.getY() + 0.9, self.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
        }
        Sounds.мяу(self, Sounds.МУРЧИТ);

		String[] lines = switch (boryaFishing$data.getRank()) {
			case ACQUAINTANCE -> new String[]{"Эй, аккуратнее! Но вообще... приятно.", "М-мяу... ладно, можешь ещё погладить.", "Ого, у тебя тёплая рука!", "Хм, неплохо. Продолжай.", "Только за ушами не сильно чеши!"};
			case BUDDY -> new String[]{"Хех, спасибо, дружище!", "Мур-мур! Вот это кайф.", "О, то что надо после прогулки!", "Ты прямо знаешь, где почесать!", "Классно! Как настроение?"};
			case BRO -> new String[]{"Вот это по-братски!", "Бро, ты лучший!", "Муррр! За такое я с тобой хоть в край света!", "Ахах, щекотно же!", "С тобой всегда уютно, бро."};
			case BEST_FRIEND -> new String[]{"Лучший друг на свете!", "Мур-мур-мур! Обожаю тебя!", "Мы с тобой непобедимая команда!", "Могу мурчать так хоть весь день!", "Ты самый крутой хозяин!"};
		};
		String reaction = lines[self.getRandom().nextInt(lines.length)];
        self.bubble().сказать(reaction);
        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), true, "Боря: «" + reaction + "»"));
    }

    @Override
    public void boryaFishing$feed(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        BoryaCompanionData.FishType[] order = {
                BoryaCompanionData.FishType.GOLDEN_CRUCIAN,
                BoryaCompanionData.FishType.PIKE,
                BoryaCompanionData.FishType.PERCH,
                BoryaCompanionData.FishType.CARP
        };
        for (BoryaCompanionData.FishType type : order) {
            int count = boryaFishing$data.caughtFish.getOrDefault(type, 0);
            if (count > 0) {
                boryaFishing$data.caughtFish.put(type, count - 1);
                boryaFishing$data.friendshipPoints += type.friendshipGain;
                if (self.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, self.getX(), self.getY() + 1.2, self.getZ(), 5, 0.3, 0.3, 0.3, 0.04);
                }
                self.level().playSound(null, self.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0f, 1.0f);
                self.bubble().сказать("Ммм, вкусный " + type.displayName + "!");
                ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
                ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false,
                        "Боря съел «" + type.displayName + "»! (+" + type.friendshipGain + " дружбы)"));
                return;
            }
        }
        self.bubble().сказать("Сначала поймаем рыбу!");
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Сначала поймай рыбу!"));
    }

    @Override
    public void boryaFishing$chat(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        String[] lines = switch (boryaFishing$data.getRank()) {
            case ACQUAINTANCE -> new String[]{"Сегодня тихая вода, но рыба хитрая.", "Принесёшь наживку получше — дело пойдёт."};
            case BUDDY -> new String[]{"С тобой рыбачить веселее, чем одному!", "Чувствую, скоро поймаем золотого карася."};
            case BRO -> new String[]{"Я присматриваю за поплавком, не переживай!", "Бро, у нас отличная команда."};
            case BEST_FRIEND -> new String[]{"Ради тебя я хоть акулу из лужи вытащу!", "Лучший день — это рыбалка с тобой."};
        };
        String line = lines[self.getRandom().nextInt(lines.length)];
        self.bubble().сказать(line);
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Боря: «" + line + "»"));
    }

    @Unique
    private void boryaFishing$syncFisher(BoryaEntity self, String msg) {
        if (self.level().getEntity(boryaFishing$activeFisherId) instanceof ServerPlayer player) {
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, msg));
        }
    }

    @Override
    public void boryaFishing$buildFarm(ServerPlayer player) {
        boryaFishing$builder.start((BoryaEntity) (Object) this, BoryaBuilder.Project.FARM);
    }

    @Override
    public void boryaFishing$buildHouse(ServerPlayer player) {
        boryaFishing$builder.start((BoryaEntity) (Object) this, BoryaBuilder.Project.HOUSE);
    }

    @Override
    public void boryaFishing$stopBuild(ServerPlayer player) {
        boryaFishing$builder.stop((BoryaEntity) (Object) this, true);
    }
}
