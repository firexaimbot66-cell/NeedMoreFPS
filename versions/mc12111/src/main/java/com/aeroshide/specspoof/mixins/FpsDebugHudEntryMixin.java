package com.aeroshide.specspoof.mixins;

import com.aeroshide.specspoof.FakeFPSManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudLines;
import net.minecraft.client.gui.hud.debug.FpsDebugHudEntry;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Direct F3 FPS line hook (1.21.11). Vanilla FpsDebugHudEntry reads
 * MinecraftClient.getCurrentFps(); this guarantees the F3 line shows the
 * NeedMoreFPS model value even if another mod's getter hook wins.
 */
@Mixin(value = FpsDebugHudEntry.class, priority = 2000)
public class FpsDebugHudEntryMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 1)
    private void renderFps(DebugHudLines lines, World world, WorldChunk clientChunk,
                           WorldChunk serverChunk, CallbackInfo ci) {
        try {
            int fallback = MinecraftClient.getInstance().getCurrentFps();
            int fps = FakeFPSManager.getDisplayedFpsForHud(fallback);
            lines.addPriorityLine(fps + " fps");
            ci.cancel();
        } catch (Throwable ignored) {
            // fall through to vanilla line
        }
    }
}
