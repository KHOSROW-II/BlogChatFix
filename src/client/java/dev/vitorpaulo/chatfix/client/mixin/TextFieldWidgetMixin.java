package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.ChatDelayData;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void blogchatfix$blockStaleChatInput(
            CharInput input,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (ChatDelayData.shouldSuppressInput(this)) {
            // Consume only the stale character event for the tracked chat field.
            cir.setReturnValue(true);
        }
    }
}
