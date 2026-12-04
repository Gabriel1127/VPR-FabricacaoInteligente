package br.vpr.fabricacao.assist;
import java.util.*;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;
import net.minecraft.world.inventory.RecipeBookMenu;

public final class Catalog {
    public record Entry(Planner.Recipe recipe,ItemStack icon,String name,String category){}
    public static String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Map<String,Integer> stock(Minecraft mc){var stock=new HashMap<String,Integer>();if(mc.player==null)return stock; for(int i=0;i<36;i++){var s=mc.player.getInventory().getItem(i);if(!s.isEmpty())stock.merge(key(s),s.getCount(),Integer::sum);}return stock;}
    public static List<Entry> load(Minecraft mc,ClientRecipeBook book){
        var result=new ArrayList<Entry>(); if(mc.level==null||book==null)return result;var context=SlotDisplayContext.fromLevel(mc.level);var seen=new HashSet<String>();
        for(var group:book.getCollections())for(var entry:group.getRecipes()){
            try{var display=entry.display();int grid;
                if(display instanceof ShapedCraftingRecipeDisplay shaped)grid=Math.max(shaped.width(),shaped.height())<=2?2:3;
                else if(display instanceof ShapelessCraftingRecipeDisplay shapeless)grid=shapeless.ingredients().size()<=4?2:3;
                else continue;
                if(entry.craftingRequirements().isEmpty()||entry.craftingRequirements().get().isEmpty())continue;
                var inputs=new ArrayList<List<String>>();boolean valid=true;
                for(var ingredient:entry.craftingRequirements().get()) {var alternatives=ingredient.items().map(h->BuiltInRegistries.ITEM.getKey(h.value()).toString()).distinct().sorted().toList();if(alternatives.isEmpty()){valid=false;break;}inputs.add(alternatives);}
                if(!valid||inputs.size()>9)continue;
                var outputs=entry.resultItems(context);if(outputs.size()!=1||outputs.getFirst().isEmpty())continue;
                var out=outputs.getFirst().copy();String id=entry.id().toString();if(!seen.add(id))continue;
                result.add(new Entry(new Planner.Recipe(id,key(out),out.getCount(),grid,List.copyOf(inputs)),out,out.getHoverName().getString(),entry.category().toString()));
            }catch(RuntimeException ignored){/* Skip exotic displays rather than invent their contents. */}
        }
        result.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER));return result;
    }
}
