package com.larper.wod.mixins;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.larper.wod.Quiet;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventBus;

/** Other mods hear nothing of those who sit at the table. */
@Mixin(value = EventBus.class, remap = false, priority = 1)
public class MixinEventBus {

    @Shadow
    @Final
    private int busID;

    @Inject(method = "post", at = @At("HEAD"), cancellable = true, remap = false)
    private void wod$quiet(Event e, CallbackInfoReturnable<Boolean> ci) {
        if (!Quiet.mutes(e)) return;
        Quiet.post(e, e.getListenerList()
            .getListeners(busID));
        ci.setReturnValue(e.isCancelable() && e.isCanceled());
    }
}
