package com.example.mixin;

import com.example.BoryaCompanionAccess;
import com.example.fishing.BoryaCompanionData;
import com.example.network.BoryaPackets;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Sounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BoryaEntity.class)
public abstract class BoryaEntityMixin implements BoryaCompanionAccess {

    @Unique private final BoryaCompanionData boryaFishing$data = new BoryaCompanionData();
    @Unique private int boryaFishing$biteWaitTicks = 0;
    @Unique private int boryaFishing$biteWindowTicks = 0;
    @Unique private long boryaFishing$lastPetTick = -100L;
    @Unique private int boryaFishing$activeFisherId = -1;

    @Override
    public BoryaCompanionData boryaFishing$getData() {
        return boryaFishing$data;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        if (self.level().isClientSide) return;

        if (boryaFishing$data.fishingState == BoryaCompanionData.FishingState.WAITING) {
            if (--boryaFishing$biteWaitTicks <= 0) {
                boryaFishing$data.fishingState = BoryaCompanionData.FishingState.BITING;
                boryaFishing$biteWindowTicks = 50;
                self.level().playSound(null, self.blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.8f, 1.2f);
                boryaFishing$syncFisher(self, "Клюёт! Жми «Подсечь»!");
            }
        } else if (boryaFishing$data.fishingState == BoryaCompanionData.FishingState.BITING) {
            if (--boryaFishing$biteWindowTicks <= 0) {
                boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;
                boryaFishing$syncFisher(self, "Рыба сорвалась! Попробуй снова.");
            }
        }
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
        if (boryaFishing$data.fishingState != BoryaCompanionData.FishingState.IDLE) return;
        BoryaEntity self = (BoryaEntity) (Object) this;

        boryaFishing$activeFisherId = player.getId();
        boryaFishing$data.fishingState = BoryaCompanionData.FishingState.WAITING;

        int reduction = boryaFishing$data.baitLevel * 10;
        int minTicks = Math.max(20, 60 - reduction);
        int maxTicks = Math.max(40, 120 - reduction);
        boryaFishing$biteWaitTicks = minTicks + self.getRandom().nextInt(maxTicks - minTicks + 1);

        self.level().playSound(null, self.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.7f, 1.0f);
        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
    }

    @Override
    public void boryaFishing$reelIn(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        if (boryaFishing$data.fishingState != BoryaCompanionData.FishingState.BITING) {
            if (boryaFishing$data.fishingState == BoryaCompanionData.FishingState.WAITING) {
                boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;
                ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
                ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Рано подсёк — рыба уплыла!"));
            }
            return;
        }

        boryaFishing$data.fishingState = BoryaCompanionData.FishingState.IDLE;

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

        self.level().playSound(null, self.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8f, 1.1f);
        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false,
                "Поймано: " + caught.displayName + " x" + amount + (caught.rare ? " (Редкая!)" : "")));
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
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Продано на " + earned + " монет!"));
        }
    }

    @Override
    public void boryaFishing$giveFish(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        int given = 0;
        for (BoryaCompanionData.FishType type : BoryaCompanionData.FishType.values()) {
            int count = boryaFishing$data.caughtFish.getOrDefault(type, 0);
            if (count > 0) {
                player.getInventory().placeItemBackInInventory(new ItemStack(type.mcItem, count));
                boryaFishing$data.caughtFish.put(type, 0);
                given += count;
            }
        }
        if (given > 0) {
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Передано в сумку: " + given + " шт."));
        }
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

        self.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (self.onGround()) {
            self.push(0.0, 0.32, 0.0);
            self.hurtMarked = true;
        }

        if (self.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, self.getX(), self.getY() + 1.2, self.getZ(), 6, 0.35, 0.35, 0.35, 0.05);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, self.getX(), self.getY() + 0.9, self.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
        }

        // Звук мурлыканья Бори из оригинального мода (mcfriend:skills.purr)
        Sounds.мяу(self, Sounds.МУРЧИТ);

        String reaction = switch (boryaFishing$data.getRank()) {
            case ACQUAINTANCE -> "Боря: «Эй, аккуратнее! Но вообще… приятно.»";
            case BUDDY -> "Боря: «Хех, спасибо, дружище!»";
            case BRO -> "Боря: «Вот это по-братски!»";
            case BEST_FRIEND -> "Боря: «Лучший друг на свете!»";
        };

        ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), true, reaction));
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

                ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
                ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false,
                        "Боря съел «" + type.displayName + "»! (+" + type.friendshipGain + " дружбы)"));
                return;
            }
        }
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, "Сначала поймай рыбу!"));
    }

    @Override
    public void boryaFishing$chat(ServerPlayer player) {
        BoryaEntity self = (BoryaEntity) (Object) this;
        String[] lines = switch (boryaFishing$data.getRank()) {
            case ACQUAINTANCE -> new String[]{
                    "Боря: «Сегодня тихая вода, но рыба хитрая.»",
                    "Боря: «Принесёшь наживку получше — дело пойдёт.»"
            };
            case BUDDY -> new String[]{
                    "Боря: «С тобой рыбачить веселее, чем одному!»",
                    "Боря: «Чувствую, скоро поймаем золотого карася.»"
            };
            case BRO -> new String[]{
                    "Боря: «Я присматриваю за поплавком, не переживай!»",
                    "Боря: «Бро, у нас отличная команда.»"
            };
            case BEST_FRIEND -> new String[]{
                    "Боря: «Ради тебя я хоть акулу из лужи вытащу!»",
                    "Боря: «Лучший день — это рыбалка с тобой.»"
            };
        };
        String line = lines[self.getRandom().nextInt(lines.length)];
        self.level().playSound(null, self.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.8f, 1.15f);
        ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, line));
    }

    @Unique
    private void boryaFishing$syncFisher(BoryaEntity self, String msg) {
        if (self.level().getEntity(boryaFishing$activeFisherId) instanceof ServerPlayer player) {
            ServerPlayNetworking.send(player, new BoryaPackets.SyncPayload(self.getId(), boryaFishing$data, false));
            ServerPlayNetworking.send(player, new BoryaPackets.FeedbackPayload(self.getId(), false, msg));
        }
    }
}
