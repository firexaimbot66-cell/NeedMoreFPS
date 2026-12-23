package com.aeroshide.specspoof.mixins.compat.sodium;

import com.aeroshide.specspoof.FakeFPSManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.util.FrameTimeStatistics", remap = false)
public class FrameTimeStatisticsMixin {

    @ModifyVariable(method = "logSample", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private long modifySampleTime(long realNs) {
        if (FakeFPSManager.cachedFps <= 60) {
            return realNs;
        }

        double fakeMs = FakeFPSManager.getMillisecondsPerFrame(realNs);
        return (long)(fakeMs * 1_000_000.0);
    }
}
