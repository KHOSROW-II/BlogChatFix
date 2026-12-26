package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.InputTransitionData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(
            method = "setScreen(Lnet/minecraft/client/gui/screen/Screen;)V",
            at = @At("HEAD")
    )
    private void blogchatfix$trackScreenTransition(Screen screen, CallbackInfo ci) {
        if (screen == null) {
            InputTransitionData.onScreenClosed();
        } else {
            InputTransitionData.onScreenOpened();
        }
    }

    @Inject(method = "onWindowFocusChanged(Z)V", at = @At("HEAD"))
    private void blogchatfix$clearKeysOnFocusLoss(boolean focused, CallbackInfo ci) {
        if (!focused) {
            InputTransitionData.onWindowFocusLost();
        }
    }
}
