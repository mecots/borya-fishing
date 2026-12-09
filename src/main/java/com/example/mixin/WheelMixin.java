package com.example.mixin;

import com.example.BoryaCompanionAccess;
import com.example.BoryaGardening;
import com.example.fishing.BoryaCompanionData;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = Wheel.class, remap = false)
public abstract class WheelMixin {

    @Shadow
    private static BoryaEntity ближний(ServerPlayer player) { return null; }

    @Inject(method = "ответы", at = @At("RETURN"), cancellable = true)
    private static void addFishingOption(ServerPlayer player, BoryaEntity borya, BlockPos bed, CallbackInfoReturnable<List<WheelShow.Ответ>> cir) {
        List<WheelShow.Ответ> list = new ArrayList<>(cir.getReturnValue());
        if (borya instanceof BoryaCompanionAccess access) {
            BoryaCompanionData data = access.boryaFishing$getData();
            if (data.fishingState != BoryaCompanionData.FishingState.IDLE) {
                list.add(new WheelShow.Ответ("borya_stop_fishing", "Хватит рыбачить", true, ""));
            } else {
                list.add(new WheelShow.Ответ("borya_start_fishing", "Рыбачить", data.hasRod, data.hasRod ? "" : "Дай Боре удочку"));
            }
            list.add(new WheelShow.Ответ("borya_pet", "Погладить Борю", true, ""));
            list.add(new WheelShow.Ответ("borya_plant_seeds", "Садить семена", true, "", "Попросить\u2026"));
        }
        cir.setReturnValue(list);
    }

    @Inject(method = "выбран", at = @At("HEAD"), cancellable = true)
    private static void onPickFishing(ServerPlayer player, WheelPick pick, CallbackInfoReturnable<Boolean> cir) {
        BoryaEntity borya = ближний(player);
        if (!(borya instanceof BoryaCompanionAccess access)) return;

        if ("borya_start_fishing".equals(pick.id()) && access.boryaFishing$getData().hasRod) {
            access.boryaFishing$castRod(player);
            cir.setReturnValue(true);
        } else if ("borya_stop_fishing".equals(pick.id())) {
            access.boryaFishing$giveFish(player);
            cir.setReturnValue(true);
        } else if ("borya_pet".equals(pick.id())) {
            access.boryaFishing$pet(player);
            cir.setReturnValue(true);
        } else if ("borya_plant_seeds".equals(pick.id())) {
            BoryaGardening.plantSeeds(borya, player);
            cir.setReturnValue(true);
        }
    }
}
