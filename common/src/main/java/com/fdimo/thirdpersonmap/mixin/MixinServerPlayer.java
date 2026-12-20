package com.fdimo.thirdpersonmap.mixin;

import com.fdimo.thirdpersonmap.ThirdPersonMapSync;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer {

    @Inject(method = "tick", at = @At("TAIL"))
    private void thirdPersonMap$syncHeldMaps(CallbackInfo ci) {
        ThirdPersonMapSync.onPlayerTick((ServerPlayer) (Object) this);
    }
}
