package com.example.network;

import com.example.BoryaCompanionAccess;
import com.example.fishing.BoryaCompanionData;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;

public class BoryaPackets {

    public record SyncPayload(int entityId, BoryaCompanionData data, boolean openScreen) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mcfriend-100", "borya_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(
                (buf, val) -> {
                    buf.writeInt(val.entityId);
                    val.data.writeBuf(buf);
                    buf.writeBoolean(val.openScreen);
                },
                buf -> new SyncPayload(buf.readInt(), BoryaCompanionData.readBuf(buf), buf.readBoolean())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record FeedbackPayload(int entityId, boolean triggerPetAnim, String message) implements CustomPacketPayload {
        public static final Type<FeedbackPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mcfriend-100", "borya_feedback"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FeedbackPayload> CODEC = StreamCodec.of(
                (buf, val) -> {
                    buf.writeInt(val.entityId);
                    buf.writeBoolean(val.triggerPetAnim);
                    buf.writeUtf(val.message);
                },
                buf -> new FeedbackPayload(buf.readInt(), buf.readBoolean(), buf.readUtf())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ActionPayload(int entityId, Action action, int extraOrdinal) implements CustomPacketPayload {
        public enum Action {
            CAST_ROD, REEL_IN, SELL_ALL_FISH, GIVE_FISH_TO_PLAYER, BUY_UPGRADE, PET, FEED_FISH, CHAT, BUILD_FARM, BUILD_HOUSE, STOP_BUILD, GO_NETHER_PORTAL, GO_END_PORTAL, STOP_PORTAL, BREED_COWS, BREED_CHICKENS, STOP_HUSBANDRY, TELL_LOCATION
        }

        public static final Type<ActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mcfriend-100", "borya_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
                (buf, val) -> {
                    buf.writeInt(val.entityId);
                    buf.writeEnum(val.action);
                    buf.writeInt(val.extraOrdinal);
                },
                buf -> new ActionPayload(buf.readInt(), buf.readEnum(Action.class), buf.readInt())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenMenuPayload() implements CustomPacketPayload {
        public static final Type<OpenMenuPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("mcfriend-100", "borya_open_menu"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenuPayload> CODEC = StreamCodec.unit(new OpenMenuPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FeedbackPayload.TYPE, FeedbackPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenMenuPayload.TYPE, OpenMenuPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(OpenMenuPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                BoryaEntity nearest = player.level().getEntitiesOfClass(
                        BoryaEntity.class,
                        player.getBoundingBox().inflate(256.0),
                        b -> true
                ).stream().min(Comparator.comparingDouble(b -> b.distanceToSqr(player))).orElse(null);

                if (nearest instanceof BoryaCompanionAccess access) {
                    ServerPlayNetworking.send(player, new SyncPayload(nearest.getId(), access.boryaFishing$getData(), true));
                } else {
                    player.displayClientMessage(Component.literal("Боря слишком далеко!"), true);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (player.level().getEntity(payload.entityId) instanceof BoryaEntity borya && borya instanceof BoryaCompanionAccess access) {
                    if (payload.action != ActionPayload.Action.TELL_LOCATION && player.distanceToSqr(borya) > 64.0) return;
                    switch (payload.action) {
                        case CAST_ROD -> access.boryaFishing$castRod(player);
                        case REEL_IN -> access.boryaFishing$reelIn(player);
                        case SELL_ALL_FISH -> access.boryaFishing$sellAll(player);
                        case GIVE_FISH_TO_PLAYER -> access.boryaFishing$giveFish(player);
                        case BUY_UPGRADE -> {
                            BoryaCompanionData.UpgradeType[] types = BoryaCompanionData.UpgradeType.values();
                            if (payload.extraOrdinal >= 0 && payload.extraOrdinal < types.length) {
                                access.boryaFishing$buyUpgrade(player, types[payload.extraOrdinal]);
                            }
                        }
                        case PET -> access.boryaFishing$pet(player);
                        case FEED_FISH -> access.boryaFishing$feed(player);
                        case CHAT -> access.boryaFishing$chat(player);
                        case BUILD_FARM -> access.boryaFishing$buildFarm(player);
                        case BUILD_HOUSE -> access.boryaFishing$buildHouse(player);
                        case STOP_BUILD -> access.boryaFishing$stopBuild(player);
                        case GO_NETHER_PORTAL -> com.example.BoryaPortals.goToPortal(borya, false);
                        case GO_END_PORTAL -> com.example.BoryaPortals.goToPortal(borya, true);
                        case STOP_PORTAL -> com.example.BoryaPortals.stopPortal(borya);
                        case BREED_COWS -> com.example.BoryaHusbandry.startBreeding(borya, player, true);
                        case BREED_CHICKENS -> com.example.BoryaHusbandry.startBreeding(borya, player, false);
                        case STOP_HUSBANDRY, TELL_LOCATION -> com.example.BoryaHusbandry.stop(borya);
                    }
                }
            });
        });
    }
}
