package com.fdimo.thirdpersonmaps.mixin;

import com.fdimo.thirdpersonmaps.ThirdPersonMapSync;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer {

    @Inject(method = "tick", at = @At("TAIL"))
    private void thirdPersonMaps$syncHeldMaps(CallbackInfo ci) {
        ThirdPersonMapSync.onPlayerTick((ServerPlayer) (Object) this);
    }
}
