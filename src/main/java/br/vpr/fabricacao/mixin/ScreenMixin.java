package br.vpr.fabricacao.mixin;
import br.vpr.fabricacao.BookScreenAccess;
import br.vpr.fabricacao.assist.AssistantScreen;
import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractRecipeBookScreen.class)
public abstract class ScreenMixin extends AbstractContainerScreen<RecipeBookMenu> implements BookScreenAccess {
    @Shadow @Final private RecipeBookComponent<?> recipeBookComponent;
    @Shadow protected abstract ScreenPosition getRecipeBookButtonPosition();
    @Shadow protected abstract void onRecipeBookButtonClick();

    @Unique private ImageButton vpr$blue;
    @Unique private Button vpr$assist;
    @Unique private ImageButton vpr$green;
    @Unique private boolean vpr$active;
    @Unique private boolean vpr$previousFilter;
    @Unique private boolean vpr$previousFilterActive;
    @Unique private static final WidgetSprites vpr$SPRITES = new WidgetSprites(
        Identifier.fromNamespaceAndPath("vpr_fabricacao", "blue_book"),
        Identifier.fromNamespaceAndPath("vpr_fabricacao", "blue_book_highlighted")
    );

    protected ScreenMixin(RecipeBookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique private boolean vpr$isCrafting() {
        Object screen = this;
        return screen instanceof CraftingScreen || screen instanceof InventoryScreen;
    }

    @Inject(method = "initButton", at = @At("TAIL"))
    private void vpr$initButton(CallbackInfo ci) {
        if (!vpr$isCrafting()) return;
        if (vpr$blue != null) removeWidget(vpr$blue);
        if (vpr$assist != null) removeWidget(vpr$assist);
        ScreenPosition pos = getRecipeBookButtonPosition();
        vpr$green = null;
        for (var child : children()) {
            if (child instanceof ImageButton button && button.getX() == pos.x() && button.getY() == pos.y()) {
                vpr$green = button;
                break;
            }
        }
        vpr$blue = new ImageButton(pos.x(), pos.y(), 20, 18, vpr$SPRITES,
            button -> vpr$press(), Component.literal("Receitas fabricáveis"));
        vpr$blue.setTooltip(Tooltip.create(Component.literal("Mostrar somente receitas fabricáveis")));
        addRenderableWidget(vpr$blue);
        vpr$assist = Button.builder(Component.literal("+"), b -> vpr$openAssist()).bounds(pos.x(), pos.y(), 18, 18).build();
        vpr$assist.setTooltip(Tooltip.create(Component.literal("Assistente VPR: esvazie a grade e o cursor antes de abrir")));
        addRenderableWidget(vpr$assist);
        vpr$position();
    }

    @Unique private void vpr$position() {
        if (vpr$blue == null) return;
        ScreenPosition pos = getRecipeBookButtonPosition();
        boolean inventory = ((Object)this) instanceof InventoryScreen;
        vpr$blue.setX(pos.x() + (inventory ? 22 : 0));
        vpr$blue.setY(pos.y() + (inventory ? 0 : -22));
        if (vpr$assist != null) {
            vpr$assist.setX(pos.x() + (inventory ? 44 : 0));
            vpr$assist.setY(pos.y() + (inventory ? 0 : 22));
            boolean clear = menu.getCarried().isEmpty();
            int slots = inventory ? 4 : 9;
            for(int i=1;i<=slots;i++) clear &= !menu.getSlot(i).hasItem();
            vpr$assist.active = clear;
        }
    }

    @Unique private void vpr$openAssist() {
        if (vpr$assist == null || !vpr$assist.active || minecraft.player == null) return;
        var book = ((RecipeBookMixin) recipeBookComponent).vpr$getBook();
        minecraft.gui.setScreen(new AssistantScreen(this, menu, book, ((Object)this) instanceof InventoryScreen ? 2 : 3));
    }

    @Unique private void vpr$press() {
        if (vpr$active && recipeBookComponent.isVisible()) {
            vpr$restoreFilter();
            vpr$toggleBook();
            return;
        }
        if (vpr$active) vpr$restoreFilter();
        RecipeBookMixin access = (RecipeBookMixin) recipeBookComponent;
        var type = menu.getRecipeBookType();
        vpr$previousFilter = access.vpr$getBook().isFiltering(type);
        if (!recipeBookComponent.isVisible()) vpr$toggleBook();
        var filterButton = access.vpr$getFilterButton();
        vpr$previousFilterActive = filterButton.active;
        vpr$active = true;
        access.vpr$getBook().setFiltering(type, true);
        filterButton.setValue(true);
        filterButton.active = false;
        recipeBookComponent.recipesUpdated();
        access.vpr$updateTabs(true);
        access.vpr$updateCollections(true, true);
        access.vpr$sendUpdateSettings();
    }

    @Unique private void vpr$toggleBook() {
        recipeBookComponent.toggleVisibility();
        leftPos = recipeBookComponent.updateScreenPosition(width, imageWidth);
        ScreenPosition pos = getRecipeBookButtonPosition();
        if (vpr$green != null) {
            vpr$green.setX(pos.x());
            vpr$green.setY(pos.y());
        }
        vpr$position();
        onRecipeBookButtonClick();
    }

    @Override
    public void vpr$restoreFilter() {
        if (!vpr$active) return;
        vpr$active = false;
        RecipeBookMixin access = (RecipeBookMixin) recipeBookComponent;
        access.vpr$getBook().setFiltering(menu.getRecipeBookType(), vpr$previousFilter);
        var filterButton = access.vpr$getFilterButton();
        if (filterButton != null) {
            filterButton.setValue(vpr$previousFilter);
            filterButton.active = vpr$previousFilterActive;
        }
        if (recipeBookComponent.isVisible()) {
            recipeBookComponent.recipesUpdated();
            access.vpr$updateTabs(vpr$previousFilter);
            access.vpr$updateCollections(true, vpr$previousFilter);
        }
        access.vpr$sendUpdateSettings();
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void vpr$tick(CallbackInfo ci) {
        if (vpr$active && !recipeBookComponent.isVisible()) vpr$restoreFilter();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void vpr$beforeRender(CallbackInfo ci) {
        if (vpr$blue == null) return;
        if (vpr$active && !recipeBookComponent.isVisible()) vpr$restoreFilter();
        vpr$position();
    }
}
