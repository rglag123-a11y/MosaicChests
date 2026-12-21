package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

final class CrateMenus implements Listener {
    record Settings(boolean enabled,int duration,int hold,boolean sound){
        Settings{if(duration<40||duration>300||hold<0||hold>100)throw new IllegalArgumentException(Messages.get("menus.invalid-settings"));}
        static Settings read(ConfigurationSection c){
            for(String key:List.of("roulette.enabled","roulette.sound"))if(c.contains(key)&&!c.isBoolean(key))throw new IllegalArgumentException(Messages.get("menus.invalid-settings"));
            for(String key:List.of("roulette.duration-ticks","roulette.result-hold-ticks"))if(c.contains(key)&&!c.isInt(key))throw new IllegalArgumentException(Messages.get("menus.invalid-settings"));
            return new Settings(c.getBoolean("roulette.enabled",true),c.getInt("roulette.duration-ticks",100),c.getInt("roulette.result-hold-ticks",20),c.getBoolean("roulette.sound",true));
        }
    }
    static class View implements InventoryHolder {
        final UUID owner;Inventory inventory;
        View(UUID owner){this.owner=owner;}
        @Override public Inventory getInventory(){return Objects.requireNonNull(inventory);}
    }
    static class Preview extends View {
        final UUID crate;boolean pending;Wyglad.Kolory kolory;Map<String,Object> placeholders=Map.of();int rows=6;CrateFiles.Config config;
        Preview(UUID owner,UUID crate){super(owner);this.crate=crate;}
    }

    static final class MassMenu extends Preview {
        MassMenu(UUID owner,UUID crate){super(owner,crate);}
    }
    @FunctionalInterface interface OpenAction {void open(Player player,UUID crate,boolean animated)throws Exception;}

    @FunctionalInterface interface MassAction {void open(Player player,UUID crate,int count)throws Exception;}
    MassAction massAction;java.util.function.ToIntBiFunction<Player,UUID> keyCounter;
    private final MosaicChests plugin;private final OpenAction opener;final Settings settings;
    private final Map<UUID,CrateShow> shows=new HashMap<>(),showsByCrate=new HashMap<>();private final Map<UUID,View> previews=new HashMap<>();
    private final AnimationPrefs prefs;private final java.util.concurrent.atomic.AtomicBoolean saveQueued=new java.util.concurrent.atomic.AtomicBoolean();
    CrateMenus(MosaicChests plugin,OpenAction opener){
        this.plugin=plugin;this.opener=Objects.requireNonNull(opener);settings=Settings.read(plugin.getConfig());
        var folder=plugin.getDataFolder();prefs=new AnimationPrefs(folder==null?null:Layout.animacje(folder.toPath()),plugin.getLogger());
    }
    boolean busy(UUID id){return shows.containsKey(id);}

    String crateHolder(UUID crate){var show=showsByCrate.get(crate);return show==null?null:show.playerName;}

    boolean animationOn(UUID id){return prefs.on(id);}

    private static ItemStack item(Material type,Component name,List<Component> lore){
        var item=new ItemStack(type);var meta=item.getItemMeta();
        if(meta!=null){
            meta.displayName(Tekst.item(name));
            if(!lore.isEmpty())meta.lore(lore.stream().map(Tekst::item).toList());
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES,ItemFlag.HIDE_ADDITIONAL_TOOLTIP,ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack glass(Material type){
        var item=new ItemStack(type);var meta=item.getItemMeta();
        if(meta!=null){meta.displayName(Component.text(" "));meta.setHideTooltip(true);item.setItemMeta(meta);}
        return item;
    }
    private static String number(double v){return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();}

    void preview(Player p,CrateFiles.Config c)throws Exception {
        if(busy(p.getUniqueId())){Wyglad.send(p,"czat.zajety");return;}
        var w=Wyglad.u();var k=Wyglad.kolory(c.category());var nazwa=Wyglad.nazwa(c);int rows=Wyglad.rzedy(c);
        Preview view=new Preview(p.getUniqueId(),c.placement());view.kolory=k;view.rows=rows;view.config=c;
        view.inventory=Bukkit.createInventory(view,rows*9,Wyglad.line("menu.tytul",k,Map.of("nazwa",nazwa)));
        int active=0;
        for(var drop:c.drops()){
            var item=CrateService.decode(drop.item()).clone();var meta=item.getItemMeta();
            var lore=new ArrayList<Component>();if(meta.lore()!=null)lore.addAll(meta.lore());
            Map<String,Object> ph=Map.of("szansa",RouletteMath.percent(drop.weight(),c.total()),"waga",number(drop.weight()),"ilosc",item.getAmount(),"nazwa",nazwa);
            Wyglad.lines("menu.nagroda",k,ph).forEach(l->lore.add(Tekst.item(l)));
            if(drop.weight()==0)Wyglad.lines("menu.nieaktywna",k,ph).forEach(l->lore.add(Tekst.item(l)));
            else active++;
            meta.lore(lore);item.setItemMeta(meta);view.inventory.setItem(Integer.parseInt(drop.id().substring(5))-1,item);
        }
        view.placeholders=Map.of("nazwa",nazwa,"nagrody",active,"klucze",keys(p,c));
        var filler=glass(w.menuWypelnienie());
        for(int i=(rows-1)*9;i<rows*9;i++)view.inventory.setItem(i,filler);
        boolean mass=massAvailable(c);
        view.inventory.setItem(Wyglad.Ustawienia.pasek(w.slotMasowe(),rows),item(w.menuMasowe(),Wyglad.line("menu.masowe-przycisk",k,view.placeholders),Wyglad.lines(mass?"menu.masowe-przycisk-opis":"menu.masowe-przycisk-wylaczone",k,view.placeholders)));
        view.inventory.setItem(Wyglad.Ustawienia.pasek(w.slotZamknij(),rows),item(w.menuZamknij(),Wyglad.line("menu.zamknij",k,view.placeholders),List.of()));
        drawToggle(view);
        show(p,view);
    }
    private void show(Player p,Preview view){
        p.closeInventory();previews.put(p.getUniqueId(),view);
        try{p.openInventory(view.inventory);if(p.getOpenInventory().getTopInventory().getHolder()!=view)previews.remove(p.getUniqueId(),view);}catch(RuntimeException e){previews.remove(p.getUniqueId(),view);throw e;}
    }
    private boolean massAvailable(CrateFiles.Config c){return massAction!=null&&Wyglad.u().masowe().wlaczone()&&c.enabled();}
    private int keys(Player p,CrateFiles.Config c){try{return keyCounter==null?0:keyCounter.applyAsInt(p,c.placement());}catch(RuntimeException ignored){return 0;}}
    private static Material keyMaterial(CrateFiles.Config c){
        Material type=Material.matchMaterial(Objects.requireNonNullElse(c.keyMaterial(),"TRIPWIRE_HOOK"));
        try{if(type==null||type.isAir()||!type.isItem())type=Material.TRIPWIRE_HOOK;}catch(RuntimeException|LinkageError e){if(type==null)type=Material.TRIPWIRE_HOOK;}
        return type;
    }

    void massMenu(Player p,CrateFiles.Config c)throws Exception {
        if(busy(p.getUniqueId())){Wyglad.send(p,"czat.zajety");return;}
        if(!massAvailable(c))return;
        var w=Wyglad.u();var m=w.masowe();var k=Wyglad.kolory(c.category());
        MassMenu view=new MassMenu(p.getUniqueId(),c.placement());view.kolory=k;view.rows=m.rzedy();view.config=c;
        int keys=keys(p,c);view.placeholders=Map.of("nazwa",Wyglad.nazwa(c),"klucze",keys);
        view.inventory=Bukkit.createInventory(view,m.rzedy()*9,Wyglad.line("menu.masowe-tytul",k,view.placeholders));
        var filler=glass(w.menuWypelnienie());for(int i=0;i<m.rzedy()*9;i++)view.inventory.setItem(i,filler);
        Material type=keyMaterial(c);
        var info=item(type,Wyglad.line("menu.masowe-klucze",k,view.placeholders),Wyglad.lines("menu.masowe-klucze-opis",k,view.placeholders));
        CrateService.keyModel(info,c);info.setAmount(Math.max(1,Math.min(keys,info.getMaxStackSize())));view.inventory.setItem(m.slotKlucze(),info);
        for(int i=0;i<m.sloty().size();i++){
            int n=m.ilosci().get(i);Map<String,Object> ph=new HashMap<>(view.placeholders);ph.put("ilosc",n);
            var button=item(type,Wyglad.line("menu.masowe-nazwa",k,ph),Wyglad.lines(keys>=n?"menu.masowe-opis":"menu.masowe-brak",k,ph));
            CrateService.keyModel(button,c);button.setAmount(Math.min(n,Math.max(1,button.getMaxStackSize())));
            if(keys>=n){var meta=button.getItemMeta();if(meta!=null){meta.setEnchantmentGlintOverride(true);button.setItemMeta(meta);}}
            view.inventory.setItem(m.sloty().get(i),button);
        }
        view.inventory.setItem(m.slotPowrot(),item(w.menuPowrot(),Wyglad.line("menu.powrot",k,view.placeholders),List.of()));
        show(p,view);
    }

    private void switchTo(Player p,Preview from,boolean toMass){
        if(from.pending)return;from.pending=true;
        if(settings.sound())safe(()->p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,.4f,1.2f));
        Bukkit.getScheduler().runTask(plugin,()->{
            if(p.getOpenInventory().getTopInventory().getHolder()!=from)return;
            try{if(toMass)massMenu(p,from.config);else preview(p,from.config);}
            catch(Exception e){p.closeInventory();Wyglad.send(p,"czat.blad",from.kolory,Map.of("blad",Tekst.plain(Objects.toString(e.getMessage(),e.getClass().getSimpleName()))));}
        });
    }
    private void mass(Player p,Preview view,int count){
        if(massAction==null||view.pending)return;view.pending=true;
        if(settings.sound())safe(()->p.playSound(p.getLocation(),"ui.button.click",SoundCategory.MASTER,.4f,1.2f));
        Bukkit.getScheduler().runTask(plugin,()->{
            if(p.getOpenInventory().getTopInventory().getHolder()==view)p.closeInventory();
            try{massAction.open(p,view.crate,count);}
            catch(Exception e){Wyglad.send(p,"czat.blad",view.kolory,Map.of("blad",Tekst.plain(Objects.toString(e.getMessage(),e.getClass().getSimpleName()))));}
        });
    }

    private void drawToggle(Preview view){
        var w=Wyglad.u();var k=view.kolory;int slot=Wyglad.Ustawienia.pasek(w.slotAnimacja(),view.rows);
        if(!settings.enabled()){view.inventory.setItem(slot,item(w.menuAnimacjaWyl(),Wyglad.line("menu.animacja-niedostepna",k,view.placeholders),List.of()));return;}
        boolean on=prefs.on(view.owner);
        Map<String,Object> ph=new HashMap<>(view.placeholders);ph.put("stan",Wyglad.line(on?"menu.animacja-wl":"menu.animacja-wyl",k,Map.of()));
        view.inventory.setItem(slot,item(on?w.menuAnimacjaWl():w.menuAnimacjaWyl(),Wyglad.line("menu.animacja-nazwa",k,ph),Wyglad.lines("menu.animacja-info",k,ph)));
    }
    private void toggle(Player p,Preview view){
        if(!settings.enabled()){Wyglad.send(p,"czat.animacja-wylaczona");return;}
        prefs.toggle(p.getUniqueId());drawToggle(view);
        if(settings.sound())safe(()->p.playSound(p.getLocation(),Sound.UI_BUTTON_CLICK,.4f,1.4f));
        if(prefs.persistent()&&saveQueued.compareAndSet(false,true))
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin,()->{saveQueued.set(false);savePrefs();},20);
    }
    private void savePrefs(){
        try{prefs.save();}catch(Exception e){var log=plugin.getLogger();if(log!=null)log.warning(Messages.get("menus.prefs-error",Objects.toString(e.getMessage(),"error")));}
    }

    CrateShow prepare(Player p,CrateFiles.Config c,ItemStack winner,double weight,Map<String,ItemStack> candidates){
        if(!settings.enabled())return null;if(busy(p.getUniqueId()))throw new IllegalStateException(Messages.get("menus.busy"));
        if(showsByCrate.containsKey(c.placement()))throw new IllegalStateException(Messages.get("menus.busy"));
        var stage=plugin.crateStage(c.placement());if(stage==null||stage.center()==null||stage.center().getWorld()==null)return null;
        var a=Wyglad.u().animacja();List<ItemStack> others=new ArrayList<>();
        for(int i=1;i<a.przedmioty();i++){
            var decoration=RewardRoll.choose(c.drops(),ThreadLocalRandom.current().nextDouble());
            others.add(Objects.requireNonNull(candidates.get(decoration.id())));
        }
        var k=Wyglad.kolory(c.category());List<net.kyori.adventure.text.Component> labels=new ArrayList<>();
        List<ItemStack> all=new ArrayList<>();all.add(winner);all.addAll(others);
        for(int i=0;i<all.size();i++){
            if(!a.etykieta(i)){labels.add(null);continue;}var it=all.get(i);
            labels.add(Wyglad.line(c,"wygrana.etykieta",k,Map.of("przedmiot",Tekst.itemName(it),"ilosc",it.getAmount(),"nazwa",Wyglad.nazwa(c))));
        }
        var show=new CrateShow(p.getUniqueId(),c,winner,weight,others,stage,a,settings.duration(),p.getLocation(),labels);
        show.playerName=Objects.requireNonNullElse(p.getName(),"");return show;
    }

    void start(Player p,CrateShow show){
        if(!show.credited)throw new IllegalStateException("uncredited animation");
        shows.put(show.owner,show);showsByCrate.put(show.crate,show);closePreview(p,show.crate);
        try{
            plugin.holdCrate(show.crate,true);show.spawn();
            if(show.completion.ended())return;
            sound(show.center(),Wyglad.u().animacja().dzwiekStart(),.8f,1f);
            show.task=Bukkit.getScheduler().runTaskTimer(plugin,()->tick(p,show),CrateShow.STEP,CrateShow.STEP);
        }catch(RuntimeException e){end(p,show);warn(Messages.get("menus.animation-error",show.config.name(),Objects.toString(e.getMessage(),"error")));}
    }
    private void tick(Player p,CrateShow show){
        if(show.completion.ended())return;
        try{
            if(!p.isOnline()||!show.valid()||!plugin.liveCrate(show.crate)){end(p,show);return;}
            var event=show.step(p.getEyeLocation());var a=Wyglad.u().animacja();
            switch(event){
                case TICK->{if(settings.sound())sound(show.center(),a.dzwiekTyk(),.5f,(float)(.7+1.1*Math.min(1,(double)show.elapsed()/show.revealAt())));}
                case REVEAL->{show.glow();announce(p,show);burst(show);}
                case FINISH->{if(settings.sound()&&p.isOnline())safe(()->p.playSound(p.getLocation(),a.dzwiekOdlot(),SoundCategory.MASTER,.8f,1.2f));end(p,show);return;}
                default->{}
            }
            if(show.revealed()&&a.czasteczki()&&show.elapsed()%6==0)safe(()->{
                var at=show.winnerLocation();var w=at.getWorld();
                if(w!=null)w.spawnParticle(Particle.DUST_COLOR_TRANSITION,at,6,.25,.25,.25,0,new Particle.DustTransition(show.kolory.c1(),show.kolory.c2(),1f));
            });
        }catch(RuntimeException e){end(p,show);warn(Messages.get("menus.animation-error",show.config.name(),Objects.toString(e.getMessage(),"error")));}
    }
    private void announce(Player p,CrateShow show){
        if(show.credited&&show.completion.announce())celebrate(p,show.config,show.winner,show.weight,false);
    }
    private void burst(CrateShow show){
        var w=Wyglad.u();
        sound(show.center(),Wyglad.szansa(show.weight,show.config.total())<w.ogloszeniePonizej()?w.dzwiekRzadkiej():w.dzwiekWygranej(),.9f,1.1f);
        if(!w.animacja().czasteczki())return;
        safe(()->{
            var at=show.winnerLocation();var world=at.getWorld();if(world==null)return;
            world.spawnParticle(Particle.DUST_COLOR_TRANSITION,at,40,.45,.45,.45,0,new Particle.DustTransition(show.kolory.c1(),show.kolory.c2(),1.3f));
            world.spawnParticle(Particle.END_ROD,at,20,.1,.1,.1,.08);
        });
    }
    private void sound(Location at,String key,float volume,float pitch){
        if(at==null||key==null||key.isBlank())return;var world=at.getWorld();if(world==null)return;
        safe(()->world.playSound(at,key,SoundCategory.MASTER,volume,pitch));
    }
    private void warn(String message){var log=plugin.getLogger();if(log!=null)log.warning(message);}

    void celebrate(Player p,CrateFiles.Config c,ItemStack item,double weight,boolean personalSound){
        var w=Wyglad.u();var k=Wyglad.kolory(c.category());
        Map<String,Object> ph=Map.of("nazwa",Wyglad.nazwa(c),"przedmiot",Tekst.itemName(item),"ilosc",item.getAmount(),
                "szansa",RouletteMath.percent(Math.max(0,Math.min(weight,c.total())),c.total()),"gracz",Objects.requireNonNullElse(p.getName(),""));
        boolean rare=Wyglad.szansa(weight,c.total())<w.ogloszeniePonizej();
        if(p.isOnline()){
            safe(()->Wyglad.send(p,c,"wygrana.czat",k,ph));
            if(w.tytul())safe(()->p.showTitle(Title.title(Wyglad.line(c,"wygrana.tytul",k,ph),Wyglad.line(c,"wygrana.podtytul",k,ph),
                    Title.Times.times(Duration.ofMillis(w.fadeIn()*50L),Duration.ofMillis(w.stay()*50L),Duration.ofMillis(w.fadeOut()*50L)))));
            if(personalSound&&settings.sound())safe(()->{var loc=p.getLocation();if(loc!=null)p.playSound(loc,rare?w.dzwiekRzadkiej():w.dzwiekWygranej(),SoundCategory.MASTER,.8f,1.2f);});
            if(personalSound&&w.efekty())safe(()->{
                World world=p.getWorld();Location loc=p.getLocation();if(world==null||loc==null)return;
                world.spawnParticle(Particle.DUST_COLOR_TRANSITION,loc.clone().add(0,1.1,0),45,.5,.6,.5,0,new Particle.DustTransition(k.c1(),k.c2(),1.4f));
            });
        }
        if(w.ogloszenia()&&rare)safe(()->{
            var lines=Wyglad.lines(c,"wygrana.ogloszenie",k,ph);
            for(Player o:Bukkit.getOnlinePlayers())lines.forEach(o::sendMessage);
            var console=Bukkit.getConsoleSender();if(console!=null)lines.forEach(console::sendMessage);
        });
    }

    void celebrateMany(Player p,CrateFiles.Config c,List<ItemStack> items,List<Double> weights,int requested){
        var w=Wyglad.u();var k=Wyglad.kolory(c.category());var nazwa=Wyglad.nazwa(c);String gracz=Objects.requireNonNullElse(p.getName(),"");
        record Row(ItemStack item,double weight,int amount,int times){}
        Map<String,Row> rows=new LinkedHashMap<>();int best=-1;boolean rareAny=false;
        for(int i=0;i<items.size();i++){
            var it=items.get(i);double weight=weights.get(i);String id=i+"";
            for(var e:rows.entrySet())if(e.getValue().item()==it||e.getValue().item().isSimilar(it)&&e.getValue().weight()==weight){id=e.getKey();break;}
            var old=rows.get(id);rows.put(id,old==null?new Row(it,weight,it.getAmount(),1):new Row(old.item(),weight,old.amount()+it.getAmount(),old.times()+1));
            if(best<0||weight<weights.get(best))best=i;
        }
        var top=items.get(best);double topWeight=weights.get(best);
        Map<String,Object> sum=Map.of("nazwa",nazwa,"ilosc",items.size(),"proba",requested,"gracz",gracz,"przedmiot",Tekst.itemName(top),
                "sztuk",top.getAmount(),"szansa",RouletteMath.percent(Math.max(0,Math.min(topWeight,c.total())),c.total()));
        if(p.isOnline()){
            safe(()->{
                Wyglad.lines(c,"masowe.naglowek",k,sum).forEach(p::sendMessage);
                for(var r:rows.values()){
                    Map<String,Object> ph=Map.of("przedmiot",Tekst.itemName(r.item()),"ilosc",r.amount(),"razy",r.times(),"nazwa",nazwa,
                            "szansa",RouletteMath.percent(Math.max(0,Math.min(r.weight(),c.total())),c.total()));
                    Wyglad.lines(c,"masowe.linia",k,ph).forEach(p::sendMessage);
                }
                Wyglad.lines(c,"masowe.stopka",k,sum).forEach(p::sendMessage);
                if(items.size()<requested)Wyglad.send(p,c,"masowe.przerwane",k,sum);
            });
            if(w.tytul())safe(()->p.showTitle(Title.title(Wyglad.line(c,"masowe.tytul",k,sum),Wyglad.line(c,"masowe.podtytul",k,sum),
                    Title.Times.times(Duration.ofMillis(w.fadeIn()*50L),Duration.ofMillis(w.stay()*50L),Duration.ofMillis(w.fadeOut()*50L)))));
            for(double weight:weights)if(Wyglad.szansa(weight,c.total())<w.ogloszeniePonizej())rareAny=true;
            boolean rare=rareAny;
            if(settings.sound())safe(()->{var loc=p.getLocation();if(loc!=null)p.playSound(loc,rare?w.dzwiekRzadkiej():w.dzwiekWygranej(),SoundCategory.MASTER,.8f,1.2f);});
            if(w.efekty())safe(()->{
                World world=p.getWorld();Location loc=p.getLocation();if(world==null||loc==null)return;
                world.spawnParticle(Particle.DUST_COLOR_TRANSITION,loc.clone().add(0,1.1,0),60,.6,.7,.6,0,new Particle.DustTransition(k.c1(),k.c2(),1.5f));
            });
        }
        if(w.ogloszenia())for(int i=0;i<items.size();i++){
            if(Wyglad.szansa(weights.get(i),c.total())>=w.ogloszeniePonizej())continue;var it=items.get(i);double weight=weights.get(i);
            Map<String,Object> ph=Map.of("nazwa",nazwa,"przedmiot",Tekst.itemName(it),"ilosc",it.getAmount(),"gracz",gracz,
                    "szansa",RouletteMath.percent(Math.max(0,Math.min(weight,c.total())),c.total()));
            safe(()->{
                var lines=Wyglad.lines(c,"wygrana.ogloszenie",k,ph);
                for(Player o:Bukkit.getOnlinePlayers())lines.forEach(o::sendMessage);
                var console=Bukkit.getConsoleSender();if(console!=null)lines.forEach(console::sendMessage);
            });
        }
    }
    private void safe(Runnable action){
        try{action.run();}catch(RuntimeException|LinkageError e){var log=plugin.getLogger();if(log!=null)log.fine("MosaicChests efekt: "+e);}
    }

    private void end(Player p,CrateShow show){
        if(!show.completion.end())return;
        if(show.task!=null)safe(show.task::cancel);
        shows.remove(show.owner,show);showsByCrate.remove(show.crate,show);
        safe(show::remove);safe(()->plugin.holdCrate(show.crate,false));
        announce(p,show);
    }
    void disconnected(Player p){var show=shows.get(p.getUniqueId());if(show!=null)end(p,show);previews.remove(p.getUniqueId());}
    void close(){
        for(var show:List.copyOf(shows.values())){Player p=Bukkit.getPlayer(show.owner);if(p!=null)end(p,show);else{show.completion.end();if(show.task!=null)safe(show.task::cancel);safe(show::remove);safe(()->plugin.holdCrate(show.crate,false));}}
        for(var view:List.copyOf(previews.values())){Player p=Bukkit.getPlayer(view.owner);if(p!=null&&p.getOpenInventory().getTopInventory().getHolder()==view)p.closeInventory();}
        shows.clear();showsByCrate.clear();previews.clear();
        if(prefs.persistent())savePrefs();
    }

    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void chunkUnload(org.bukkit.event.world.ChunkUnloadEvent e){
        var chunk=e.getChunk();
        for(var show:List.copyOf(shows.values())){
            var at=show.center();
            if(at.getWorld()!=null&&at.getWorld().equals(chunk.getWorld())&&(at.getBlockX()>>4)==chunk.getX()&&(at.getBlockZ()>>4)==chunk.getZ()){
                Player p=Bukkit.getPlayer(show.owner);if(p!=null)end(p,show);else{show.completion.end();if(show.task!=null)safe(show.task::cancel);shows.remove(show.owner,show);showsByCrate.remove(show.crate,show);safe(show::remove);safe(()->plugin.holdCrate(show.crate,false));}
            }
        }
    }
    void closePreview(Player p,UUID crate){
        if(p.getOpenInventory().getTopInventory().getHolder() instanceof Preview v&&crate!=null&&crate.equals(v.crate))p.closeInventory();
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof View view))return;e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!view.owner.equals(p.getUniqueId()))return;
        if(!(view instanceof Preview preview)||e.getClick()==ClickType.DOUBLE_CLICK)return;
        var w=Wyglad.u();int raw=e.getRawSlot();
        if(preview instanceof MassMenu menu){
            if(raw<0||raw>=menu.rows*9)return;
            if(raw==w.masowe().slotPowrot()){switchTo(p,menu,false);return;}
            int count=w.masowe().ilosc(raw);if(count>0&&massAction!=null&&w.masowe().wlaczone())mass(p,menu,count);
            return;
        }
        int bar=(preview.rows-1)*9;if(raw<bar||raw>=bar+9)return;int slot=raw-bar+45;
        if(slot==w.slotAnimacja()){toggle(p,preview);return;}
        if(slot==w.slotMasowe()){if(preview.config!=null&&massAvailable(preview.config))switchTo(p,preview,true);return;}
        if(slot==w.slotZamknij())Bukkit.getScheduler().runTask(plugin,()->{if(p.getOpenInventory().getTopInventory().getHolder()==view)p.closeInventory();});
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof View)e.setCancelled(true);}
    @EventHandler public void closed(InventoryCloseEvent e){if(e.getInventory().getHolder() instanceof View view)previews.remove(view.owner,view);}
}
