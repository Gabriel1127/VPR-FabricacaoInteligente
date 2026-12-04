package br.vpr.fabricacao.mixin;
import br.vpr.fabricacao.BookScreenAccess;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class CloseMixin {
    @Inject(method = "removed", at = @At("HEAD"))
    private void vpr$onClose(CallbackInfo ci) {
        if ((Object)this instanceof BookScreenAccess access) access.vpr$restoreFilter();
    }
}
