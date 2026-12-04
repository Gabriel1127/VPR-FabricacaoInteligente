package br.vpr.fabricacao.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.lang.reflect.*;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Unique private static boolean vpr$crafting(Screen s) {
        String n=s.getClass().getSimpleName();
        return n.equals("CraftingScreen") || n.equals("InventoryScreen");
    }
    @Unique private static Object vpr$book(Screen s) throws Exception {
        for(Class<?> c=s.getClass();c!=null;c=c.getSuperclass()) for(Field f:c.getDeclaredFields()) {
            if(RecipeBookMixin.class.isAssignableFrom(f.getType())) { f.setAccessible(true); return f.get(s); }
        }
        throw new IllegalStateException("Livro de receitas não encontrado");
    }
    @Unique private static Object vpr$call(Object o,String name,Object... args) throws Exception {
        for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()) for(Method m:c.getDeclaredMethods()) {
            if(m.getName().equals(name)&&m.getParameterCount()==args.length) {m.setAccessible(true); return m.invoke(o,args);}
        }
        throw new NoSuchMethodException(name);
    }
    @Inject(method="init(Lnet/minecraft/client/Minecraft;II)V",at=@At("TAIL"),require=0)
    private void vpr$init(CallbackInfo ci) { vpr$add(); }
    @Unique private void vpr$add() {
        Screen s=(Screen)(Object)this;
        if(!vpr$crafting(s)) return;
        try {
            Button b=Button.builder(Component.literal("§9▣"), button -> {
                try {
                    Object book=vpr$book(s);
                    if(!Boolean.TRUE.equals(vpr$call(book,"isVisible"))) ((RecipeBookMixin)book).vpr$toggle();
                    Object mc=vpr$call(s,"getMinecraft");
                    Object player=mc.getClass().getField("player").get(mc);
                    Object recipes=vpr$call(player,"getRecipeBook");
                    Object menu=player.getClass().getField("containerMenu").get(player);
                    Object type=vpr$call(menu,"getRecipeBookType");
                    vpr$call(recipes,"setFiltering",type,true);
                    vpr$call(book,"recipesUpdated");
                } catch(Exception e) { System.err.println("[VPR] "+e); }
            }).bounds(4,4,20,20).build();
            vpr$call(s,"addRenderableWidget",b);
        } catch(Exception e) {System.err.println("[VPR] "+e);}
    }
}
