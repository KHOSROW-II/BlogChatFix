package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.InputTransitionData;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks inherited keys before vanilla dispatches input. The GLFW state poll
 * repairs missed key-release callbacks so text input cannot remain locked.
 */
@Mixin(value = Keyboard.class, priority = 900)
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
        long nowNanos = System.nanoTime();
        InputTransitionData.onKeyEvent(input.key(), action, nowNanos);
        blogchatfix$reconcilePhysicalKeyState(window, nowNanos);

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
        long nowNanos = System.nanoTime();
        blogchatfix$reconcilePhysicalKeyState(window, nowNanos);

        if (InputTransitionData.shouldSuppressCharacterInput(nowNanos)) {
            ci.cancel();
        }
    }

    private static void blogchatfix$reconcilePhysicalKeyState(long window, long nowNanos) {
        InputTransitionData.reconcileInheritedKeys(
                keyCode -> GLFW.glfwGetKey(window, keyCode) == GLFW.GLFW_PRESS,
                nowNanos
        );
    }
}
