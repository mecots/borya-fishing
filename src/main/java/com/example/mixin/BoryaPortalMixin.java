package com.example.mixin;

import net.donila.friend.entity.BoryaEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoryaEntity.class)
public abstract class BoryaPortalMixin {
    @Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
    private void allowPortals(boolean allowVehicles, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
