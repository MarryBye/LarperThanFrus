package com.larper.wod.mixins;

import net.minecraft.client.entity.EntityClientPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.larper.wod.client.WodClient;

/** The same on the side of the client: no movement, no poses, no sounds of steps. */
@Mixin(value = EntityClientPlayerMP.class, priority = 1)
public class MixinEntityClientPlayerMP {

    @Inject(method = "onUpdate", at = @At("HEAD"), cancellable = true)
    private void wod$still(CallbackInfo ci) {
        if (WodClient.active) ci.cancel();
    }
}
