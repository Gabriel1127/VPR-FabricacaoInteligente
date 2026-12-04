package br.vpr.fabricacao.mixin;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RecipeBookComponent.class)
public interface RecipeBookMixin {
    @Accessor("book") ClientRecipeBook vpr$getBook();
    @Accessor("filterButton") CycleButton<Boolean> vpr$getFilterButton();
    @Invoker("updateCollections") void vpr$updateCollections(boolean resetPage, boolean filtering);
    @Invoker("updateTabs") void vpr$updateTabs(boolean filtering);
    @Invoker("sendUpdateSettings") void vpr$sendUpdateSettings();
}
