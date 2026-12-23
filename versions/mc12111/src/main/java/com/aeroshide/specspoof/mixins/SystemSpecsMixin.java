package com.aeroshide.specspoof.mixins;

import com.aeroshide.specspoof.config.DataHolder;
import net.minecraft.client.gui.hud.debug.DebugHudLines;
import net.minecraft.client.gui.hud.debug.SystemSpecsDebugHudEntry;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(SystemSpecsDebugHudEntry.class)
public class SystemSpecsMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderSpecs(DebugHudLines lines, World world, WorldChunk clientChunk, WorldChunk serverChunk, CallbackInfo ci) {
        try {
            lines.addLinesToSection(SystemSpecsDebugHudEntry.SECTION_ID, List.of(
                    "CPU: " + DataHolder.getDaCPUName(),
                    "Display: " + DataHolder.getDaGPUName(),
                    "Vendor: " + DataHolder.getDaGPUVendor(),
                    "Driver: " + DataHolder.getDaGPUDriver(),
                    "Backend: " + DataHolder.getDaGPUBackend()));
            ci.cancel();
        } catch (Throwable ignored) {
        }
    }
}
