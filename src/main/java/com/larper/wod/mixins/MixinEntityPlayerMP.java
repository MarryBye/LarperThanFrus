package com.larper.wod.mixins;

import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.larper.wod.Host;

/** The body of a player at the table stands still: no hunger, no potions, nothing that mods add to its tick. */
@Mixin(value = EntityPlayerMP.class, priority = 1)
public class MixinEntityPlayerMP {

    @Inject(method = "onUpdateEntity", at = @At("HEAD"), cancellable = true)
    private void wod$still(CallbackInfo ci) {
        if (Host.INSTANCE.session != null && Host.INSTANCE.plays((EntityPlayerMP) (Object) this)) ci.cancel();
    }
}
