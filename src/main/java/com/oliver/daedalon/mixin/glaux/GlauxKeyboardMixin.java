package com.oliver.daedalon.mixin.glaux;

import com.oliver.daedalon.client.glaux.interaction.GlauxInteraction;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class GlauxKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void daedalon$glauxKey(long window, int action, net.minecraft.client.input.KeyEvent event, CallbackInfo ci) {
        if (GlauxInteraction.onKey(window, event.key(), event.keycode(), action, event.modifiers())) ci.cancel();
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void daedalon$glauxCharacter(long window, net.minecraft.client.input.CharacterEvent event, CallbackInfo ci) {
        if (GlauxInteraction.onChar(window, event.codepoint(), 0)) ci.cancel();
    }
}
