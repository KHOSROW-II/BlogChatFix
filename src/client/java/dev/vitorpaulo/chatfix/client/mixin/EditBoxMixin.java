package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.ChatDelayData;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void blogchatfix$blockStaleChatInput(CallbackInfoReturnable<Boolean> cir) {
        if (ChatDelayData.shouldSuppressInput(this)) {
            // Consume the stale character event without inserting it into chat.
            cir.setReturnValue(true);
        }
    }
}
