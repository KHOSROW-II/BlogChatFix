package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.InputTransitionData;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs ahead of other input callbacks so held-key state is captured even when
 * another compatibility mod cancels the same GLFW event later in the method.
 */
@Mixin(value = Keyboard.class, priority = 2000)
public abstract class KeyboardMixin {
    @Inject(
            method = "onKey(JILnet/minecraft/client/input/KeyInput;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void blogchatfix$trackAndBlockInheritedKeys(
            long window,
            int action,
            KeyInput input,
            CallbackInfo ci
    ) {
        InputTransitionData.onKeyEvent(input.key(), action, System.nanoTime());

        if (InputTransitionData.shouldSuppressKeyEvent(input.key(), action)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "onChar(JLnet/minecraft/client/input/CharInput;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void blogchatfix$blockInheritedCharacterInput(
            long window,
            CharInput input,
            CallbackInfo ci
    ) {
        if (InputTransitionData.shouldSuppressCharacterInput(System.nanoTime())) {
            ci.cancel();
        }
    }
}
