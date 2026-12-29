package com.larper.wod.mixins;

import net.minecraft.client.gui.achievement.GuiAchievement;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.larper.wod.client.WodClient;

/** Achievements of Minecraft are drawn after the frame; they wait until the campaign is over. */
@Mixin(value = GuiAchievement.class, priority = 1)
public class MixinGuiAchievement {

    @Inject(method = "func_146254_a", at = @At("HEAD"), cancellable = true)
    private void wod$wait(CallbackInfo ci) {
        if (WodClient.active) ci.cancel();
    }
}
