package com.larper.wod.mixins;

import net.minecraft.client.renderer.EntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.larper.wod.client.WodClient;

/** While the campaign runs Minecraft draws nothing at all: no world, no hand, no HUD, no hooks of other mods. */
@Mixin(value = EntityRenderer.class, priority = 1)
public class MixinEntityRenderer {

    @Inject(method = "updateCameraAndRender", at = @At("HEAD"), cancellable = true)
    private void wod$frame(float partial, CallbackInfo ci) {
        if (WodClient.frame(partial)) ci.cancel();
    }

    @Inject(method = "updateRenderer", at = @At("HEAD"), cancellable = true)
    private void wod$still(CallbackInfo ci) {
        if (WodClient.active) ci.cancel();
    }
}
