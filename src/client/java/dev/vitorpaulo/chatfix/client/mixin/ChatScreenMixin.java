package dev.vitorpaulo.chatfix.client.mixin;

import dev.vitorpaulo.chatfix.client.data.ChatDelayData;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Shadow
    protected TextFieldWidget chatField;

    @Inject(method = "init()V", at = @At("TAIL"))
    private void blogchatfix$startInputGuard(CallbackInfo ci) {
        ChatDelayData.markChatOpened(chatField);
    }

    @Inject(method = "removed()V", at = @At("HEAD"))
    private void blogchatfix$clearInputGuard(CallbackInfo ci) {
        ChatDelayData.clearChatInput(chatField);
    }
}
