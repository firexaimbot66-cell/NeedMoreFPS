package com.aeroshide.specspoof.mixins;

import com.aeroshide.specspoof.FakeFPSManager;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "getCurrentFps", at = @At("RETURN"), cancellable = true)
    private void modifyFPS(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(FakeFPSManager.getOrComputeFakeFps(cir.getReturnValue()));
    }
}
