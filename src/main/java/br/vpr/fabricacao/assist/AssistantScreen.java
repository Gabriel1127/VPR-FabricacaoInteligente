package br.vpr.fabricacao.assist;

import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.RecipeBookMenu;

public final class AssistantScreen extends Screen {
    private static final String[] TABS={"Agora","Em cadeia","Planejador","Quase","Favoritos"};
    private final AbstractContainerScreen<?> parent;
    private final RecipeBookMenu menu;
    private final ClientRecipeBook book;
    private final int grid;
    private List<Catalog.Entry> catalog=List.of(), visible=List.of();
    private Map<String,Integer> stock=Map.of();
    private final Map<String,Integer> max=new HashMap<>(),missing=new HashMap<>();
    private final Map<String,Planner.Plan> chains=new HashMap<>();
    private final Set<String> favorites=new HashSet<>();
    private final Path favoritePath=FabricLoader.getInstance().getConfigDir().resolve("vpr_fabricacao_favoritos.txt");
    private Planner planner; private int tab=0,page=0,rows,scan=0,ticks=0,quantity=1,category=0,detailPage=0;
    private boolean initialized=false, detail=false, armorSet=false;
    private String query="";
    private Catalog.Entry selected;
    private List<String> detailLines=List.of(), categories=List.of("Todas");
    private EditBox search; private Button[] resultButtons; private Button prev,next,catButton,starButton,qtyButton,detailNext,detailPrev,backButton,setButton;
    private int left,top,panelW,panelH,listW;
    public AssistantScreen(AbstractContainerScreen<?> parent, RecipeBookMenu menu, ClientRecipeBook book,int grid){super(Component.literal("VPR - Fabricação Inteligente"));this.parent=parent;this.menu=menu;this.book=book;this.grid=grid;try{favorites.addAll(Files.readAllLines(favoritePath));}catch(Exception ignored){}}
    private Button btn(String text,int x,int y,int w,int h,Runnable click){return addRenderableWidget(Button.builder(Component.literal(text),b->click.run()).bounds(x,y,w,h).build());}
    private void save(){try{Files.createDirectories(favoritePath.getParent());Files.write(favoritePath,new TreeSet<>(favorites));}catch(Exception ignored){}}
    @Override protected void init(){
        panelW=Math.min(470,width-12);panelH=Math.min(300,height-8);left=(width-panelW)/2;top=(height-panelH)/2;
        rows=Math.max(1,(panelH-98)/21);listW=panelW-16;
        int w=(panelW-16)/5;for(int i=0;i<5;i++){final int n=i;btn(TABS[i],left+8+i*w,top+19,w-1,20,()->{tab=n;page=0;detail=false;refresh();});}
        search=addRenderableWidget(new EditBox(font,left+8,top+43,Math.max(60,panelW-115),19,Component.literal("Pesquisar")));search.setMaxLength(80);search.setValue(query);search.setResponder(s->{query=s;page=0;detail=false;refresh();});
        catButton=btn("Todas",left+panelW-103,top+43,95,19,()->{category=(category+1)%categories.size();page=0;detail=false;refresh();});
        resultButtons=new Button[rows];for(int i=0;i<rows;i++){final int idx=i;resultButtons[i]=btn("",left+8,top+66+i*21,listW,20,()->{int k=page*rows+idx;if(k<visible.size()){selected=visible.get(k);detail=true;detailPage=0;quantity=1;armorSet=false;makeDetails();refresh();}});}
        prev=btn("<",left+8,top+panelH-25,24,20,()->{page=Math.max(0,page-1);refresh();});
        next=btn(">",left+35,top+panelH-25,24,20,()->{page++;refresh();});
        backButton=btn("Voltar",left+panelW-63,top+panelH-25,55,20,this::onClose);
        starButton=btn("Favoritar",left+8,top+66,76,20,()->{if(selected==null)return;String key=selected.recipe().output();if(!favorites.add(key))favorites.remove(key);save();refresh();});
        qtyButton=btn("Qtd: 1",left+88,top+66,75,20,()->{quantity=switch(quantity){case 1->4;case 4->16;case 16->64;default->1;};detailPage=0;makeDetails();refresh();});
        setButton=btn("Kit armadura",left+167,top+66,80,20,()->{armorSet=!armorSet;detailPage=0;makeDetails();refresh();});
        detailPrev=btn("<",left+8,top+panelH-25,24,20,()->{detailPage=Math.max(0,detailPage-1);refresh();});
        detailNext=btn(">",left+35,top+panelH-25,24,20,()->{detailPage++;refresh();});
        if(!initialized){initialized=true;reload();}else refresh();
    }
    private void reload(){catalog=Catalog.load(minecraft,book);planner=new Planner(catalog.stream().map(Catalog.Entry::recipe).toList());var cats=new TreeSet<String>();for(var e:catalog)cats.add(e.category());var list=new ArrayList<String>();list.add("Todas");list.addAll(cats);categories=list;category=0;recalculate();}
    private void recalculate(){stock=Catalog.stock(minecraft);max.clear();missing.clear();chains.clear();scan=0;for(var e:catalog){var r=e.recipe();int m=r.grid()<=grid?Planner.max(r,stock):0;max.put(r.id(),m);missing.put(r.id(),Planner.allocate(r,stock,1).missing());}if(detail)makeDetails();refresh();}
    private String shortName(String s){String t=s.contains(":")?s.substring(s.indexOf(':')+1):s;return t.replace('_',' ');}
    private String label(String id){for(var e:catalog)if(e.recipe().output().equals(id))return e.name();return shortName(id);}
    private String fit(String s,int pixels){if(font.width(s)<=pixels)return s;while(s.length()>1&&font.width(s+"...")>pixels)s=s.substring(0,s.length()-1);return s+"...";}
    private boolean match(Catalog.Entry e){String q=query.toLowerCase(Locale.ROOT);return (category==0||e.category().equals(categories.get(category)))&&(e.name().toLowerCase(Locale.ROOT).contains(q)||e.recipe().output().toLowerCase(Locale.ROOT).contains(q));}
    private void refresh(){if(resultButtons==null||starButton==null)return;var filtered=new ArrayList<Catalog.Entry>();for(var e:catalog){var r=e.recipe();if(!match(e))continue;int m=max.getOrDefault(r.id(),0);boolean ok=switch(tab){case 0->m>0;case 1->chains.containsKey(r.id());case 2->true;case 3->r.grid()<=grid&&m==0&&missing.getOrDefault(r.id(),999)<=3;default->favorites.contains(r.output());};if(ok)filtered.add(e);}if(tab==3)filtered.sort(Comparator.comparingInt(e->missing.get(e.recipe().id())));visible=filtered;page=Math.min(page,Math.max(0,(visible.size()-1)/rows));
        catButton.setMessage(Component.literal(fit(category==0?"Todas":shortName(categories.get(category)),88)));catButton.visible=!detail;search.visible=!detail;
        for(int i=0;i<rows;i++){int k=page*rows+i;Button b=resultButtons[i];b.visible=!detail&&k<visible.size();if(k<visible.size()){var e=visible.get(k);var r=e.recipe();int m=max.getOrDefault(r.id(),0);String suffix=tab==1?" | cadeia":m>0?" | até "+m:r.grid()>grid?" | bancada":" | faltam "+missing.get(r.id());b.setMessage(Component.literal(fit((favorites.contains(r.output())?"* ":"")+e.name()+suffix,listW-38)));}}
        prev.visible=next.visible=!detail;prev.active=page>0;next.active=(page+1)*rows<visible.size();starButton.visible=qtyButton.visible=detail;detailPrev.visible=detailNext.visible=detail;
        setButton.visible=detail&&selected!=null&&armorRecipes().size()==4&&panelW>=260;
        setButton.setMessage(Component.literal(armorSet?"Peça única":"Kit armadura"));
        if(detail&&selected!=null){starButton.setMessage(Component.literal(favorites.contains(selected.recipe().output())?"Desfavoritar":"Favoritar"));qtyButton.setMessage(Component.literal("Qtd: "+quantity));int per=detailRows();detailPage=Math.min(detailPage,Math.max(0,(detailLines.size()-1)/per));detailPrev.active=detailPage>0;detailNext.active=(detailPage+1)*per<detailLines.size();}
        backButton.setMessage(Component.literal(detail?"Lista":"Voltar"));
    }
    private int detailRows(){return Math.max(1,(panelH-137)/12);}
    private List<Planner.Recipe> armorRecipes(){
        if(selected==null)return List.of();String output=selected.recipe().output();String suffix=Arrays.stream(new String[]{"_helmet","_chestplate","_leggings","_boots"}).filter(output::endsWith).findFirst().orElse("");if(suffix.isEmpty())return List.of();String prefix=output.substring(0,output.length()-suffix.length());var result=new ArrayList<Planner.Recipe>();for(String part:List.of("_helmet","_chestplate","_leggings","_boots")){var match=catalog.stream().filter(e->e.recipe().output().equals(prefix+part)).findFirst();if(match.isEmpty())return List.of();result.add(match.get().recipe());}return result;
    }
    private void makeDetails(){if(selected==null||planner==null)return;var r=selected.recipe();var lines=new ArrayList<String>();
        if(armorSet&&armorRecipes().size()==4){var pieces=armorRecipes();var ingredients=new ArrayList<List<String>>();for(var piece:pieces)ingredients.addAll(piece.ingredients());var combined=new Planner.Recipe("kit",r.output(),1,3,ingredients);var allocation=Planner.allocate(combined,stock,quantity);lines.add("Kit completo: "+quantity+" conjunto(s)");if(grid<3)lines.add("Requer bancada 3x3");lines.add("Materiais usados diretamente:");allocation.used().forEach((id,n)->lines.add("  "+n+" x "+label(id)));lines.add(allocation.missing()==0?"Materiais suficientes.":"Faltam (sem transformação):");allocation.absent().forEach((id,n)->lines.add("  "+n+" x "+id));detailLines=lines;return;}
        int batches=(quantity+r.amount()-1)/r.amount();lines.add("Produção: "+(batches*r.amount())+" | Máximo direto: "+max.getOrDefault(r.id(),0));lines.add("Grade: "+r.grid()+"x"+r.grid());if(r.grid()>grid)lines.add("Abra uma bancada para fabricar.");var allocation=Planner.allocate(r,stock,batches);lines.add("Materiais usados diretamente:");allocation.used().forEach((id,n)->lines.add("  "+n+" x "+label(id)));if(allocation.missing()>0){lines.add("Faltam (sem transformar materiais):");allocation.absent().forEach((id,n)->{var opts=Arrays.stream(id.split(" \\| ")).map(this::label).toList();lines.add("  "+n+" x "+String.join(" OU ",opts));});}
        var plan=planner.plan(r,stock,quantity,grid);if(plan!=null){lines.add("Sequência possível:");for(String step:plan.steps()){int p=step.indexOf(" x ");lines.add("  "+step.substring(0,p+3)+label(step.substring(p+3)));}}else lines.add("Nenhuma cadeia encontrada nesta busca limitada.");detailLines=lines;
    }
    @Override public void tick(){if(minecraft.player==null||minecraft.player.containerMenu!=menu){minecraft.gui.setScreen(null);return;}if(++ticks%20==0&&!stock.equals(Catalog.stock(minecraft)))recalculate();if(tab==1&&!detail&&scan<catalog.size()){for(int j=0;j<4&&scan<catalog.size();j++){var e=catalog.get(scan++);var r=e.recipe();if(r.grid()<=grid&&max.getOrDefault(r.id(),0)==0){var p=planner.plan(r,stock,r.amount(),grid);if(p!=null)chains.put(r.id(),p);}}refresh();}}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float a){g.fill(0,0,width,height,0xD0101820);g.fill(left,top,left+panelW,top+panelH,0xFF293A4D);g.outline(left,top,panelW,panelH,0xFF6EA8EE);super.extractRenderState(g,mx,my,a);g.centeredText(font,"VPR - Fabricação Inteligente ("+grid+"x"+grid+")",width/2,top+6,0xFFFFFFFF);
        if(detail&&selected!=null){g.item(selected.icon(),left+8,top+89);g.text(font,fit(selected.name(),panelW-40),left+28,top+93,0xFFFFFFFF);int start=detailPage*detailRows();for(int j=0;j<detailRows()&&start+j<detailLines.size();j++)g.text(font,fit(detailLines.get(start+j),panelW-18),left+8,top+110+j*12,0xFFE4EEFF);}
        else{for(int j=0;j<rows&&page*rows+j<visible.size();j++)g.item(visible.get(page*rows+j).icon(),left+11,top+68+j*21);String status=visible.size()+" receitas | "+(page+1)+"/"+Math.max(1,(visible.size()+rows-1)/rows);if(tab==1&&scan<catalog.size())status="Analisando "+scan+"/"+catalog.size();g.text(font,fit(status,panelW-135),left+64,top+panelH-19,0xFFFFFFFF);if(visible.isEmpty())g.text(font,tab==1&&scan<catalog.size()?"Procurando cadeias...":"Nenhuma receita encontrada.",left+10,top+75,0xFFFFFFFF);}}
    @Override public void onClose(){if(detail){detail=false;refresh();return;}if(minecraft.player!=null&&minecraft.player.containerMenu==menu)minecraft.gui.setScreen(parent);else minecraft.gui.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}
}
