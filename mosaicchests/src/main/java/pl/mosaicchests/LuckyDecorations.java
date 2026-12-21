package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.world.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import java.nio.file.Path;
import java.util.*;

final class LuckyDecorations implements Listener {
    private final MosaicChests plugin;
    private final Path file;
    private final NamespacedKey key;
    private LuckyStore store;
    private LuckyContent content=LuckyContent.EMPTY;
    private final Map<UUID,Active> active=new HashMap<>();
    private final Map<UUID,Long> retryAfter=new HashMap<>();

    private final Set<UUID> held=new HashSet<>();
    private BukkitTask task;
    private long clock;
    private boolean ready;
    private static final class Active {
        final List<ItemDisplay> displays;
        final Interaction interaction;
        LuckyMotion.State motion;
        ChestCycle.State cycle=ChestCycle.State.closed();
        final ChestVisuals visuals;
        Active(List<ItemDisplay> displays,Interaction interaction,ChestVisuals visuals,double yaw){this.displays=List.copyOf(displays);this.interaction=interaction;this.visuals=visuals;motion=LuckyMotion.State.closed(yaw);}
        void remove(){displays.forEach(Entity::remove);interaction.remove();visuals.close();}
    }
    LuckyDecorations(MosaicChests plugin)throws Exception {
        this.plugin=plugin;file=Layout.lokacje(plugin.getDataFolder().toPath());store=LuckyStore.read(file);key=new NamespacedKey(plugin,"lucky_decoration");
    }

    List<String> looks(){return content.definitions().keySet().stream().map(k->k.substring(k.indexOf(':')+1)).sorted().toList();}
    boolean hasLook(String look){return ContentPacks.resolve(content.definitions(),look)!=null;}

    int assign(CrateService crates)throws Exception {
        var next=store;int changed=0;
        for(var e:store.entries().values())if(e.crate()==null){next=next.put(e.withCrate(crates.crateFor(e)));changed++;}
        if(changed>0){next.save(file);store=next;}
        crates.bind(store.entries().values());return changed;
    }

    void syncLooks(CrateFiles files,LuckyContent next)throws Exception {
        var updated=store;boolean changed=false;
        for(var e:store.entries().values()){
            var c=files.find(e.id());if(c==null)continue;var d=ContentPacks.resolve(next.definitions(),c.category());
            if(d!=null&&!d.id().equals(e.definition())){updated=updated.put(e.withDefinition(d.id()));changed=true;}
        }
        if(changed){updated.save(file);store=updated;}
    }
    void refresh(UUID id){var a=active.get(id);if(a!=null)a.visuals.refresh();}
    Interaction target(UUID id){var a=active.get(id);return a==null?null:a.interaction;}

    CrateShow.Stage stage(UUID id){
        var a=active.get(id);var e=store.entries().get(id);if(a==null||e==null||!a.interaction.isValid())return null;
        var d=content.definitions().get(e.definition());World w=Bukkit.getWorld(e.world());if(d==null||w==null)return null;
        return new CrateShow.Stage(new Location(w,e.x(),e.y(),e.z()),d.scale(),content.settings().viewDistance());
    }
    void hold(UUID id,boolean open){if(open)held.add(id);else held.remove(id);}
    boolean has(UUID id){return store.entries().containsKey(id);}
    void validate(LuckyContent next){store.validate(next);}
    void apply(LuckyContent next) {
        validate(next);close();content=next;ready=true;clock=0;
        reconcileLoaded();
        task=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1L,content.settings().tickInterval());
    }
    void close(){ready=false;if(task!=null){task.cancel();task=null;}active.values().forEach(Active::remove);active.clear();retryAfter.clear();}
    private boolean loaded(LuckyStore.Entry e) {
        World w=Bukkit.getWorld(e.world());return w!=null&&w.isChunkLoaded(e.chunkX(),e.chunkZ());
    }
    private void reconcileLoaded() {
        if(!ready)return;
        for(var e:store.entries().values())if(loaded(e)&&!active.containsKey(e.id())&&retryAfter.getOrDefault(e.id(),0L)<=clock) {
            try{active.put(e.id(),spawn(e));retryAfter.remove(e.id());}
            catch(Exception error){retryAfter.put(e.id(),clock+content.settings().defaults().getInt("engine.retry-ticks"));plugin.getLogger().warning(Messages.get("lucky.spawn-failed",e.id(),error.getMessage()));}
        }
    }
    private Active spawn(LuckyStore.Entry e) {
        var d=content.definitions().get(e.definition());if(d==null)throw new IllegalStateException(Messages.get("lucky.not-ready"));
        World world=Objects.requireNonNull(Bukkit.getWorld(e.world()));Location at=new Location(world,e.x(),e.y(),e.z());
        List<ItemDisplay> displays=new ArrayList<>();Interaction hitbox=null;
        try {
            int partIndex=0;
            for(String id:List.of(d.body(),d.lid(),d.core())) {
                final int part=partIndex++;
                ItemStack stack=plugin.makeItem(plugin.items.get(id),1);
                var display=world.spawn(at,ItemDisplay.class,it->{
                    it.setPersistent(false);it.setInvulnerable(true);it.setGravity(false);it.setSilent(true);
                    it.setItemStack(stack);it.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);it.setBillboard(Display.Billboard.FIXED);
                    it.setBrightness(new Display.Brightness(d.blockLight(),d.skyLight()));it.setShadowRadius(0);it.setShadowStrength(0);
                    it.setViewRange((float)(content.settings().viewDistance()/64.0));it.setDisplayWidth((float)(d.scale()*3));it.setDisplayHeight((float)(d.scale()*3+d.lift()));
                    it.setInterpolationDelay(0);it.setInterpolationDuration(0);
                    it.setTransformation(LuckyTransforms.create(d,e.yaw(),part,LuckyMotion.State.closed(e.yaw())));
                    it.getPersistentDataContainer().set(key,PersistentDataType.STRING,e.id().toString());
                });displays.add(display);
            }
            hitbox=world.spawn(at.clone().subtract(0,d.scale()/2,0),Interaction.class,it->{
                it.setPersistent(false);it.setInvulnerable(true);it.setGravity(false);
                it.setInteractionWidth((float)(d.scale()*1.42));it.setInteractionHeight((float)(d.scale()/2+LuckyTransforms.upperRadius(d)+d.bobHeight()));
                it.setResponsive(true);it.getPersistentDataContainer().set(key,PersistentDataType.STRING,e.id().toString());
            });
            return new Active(displays,hitbox,new ChestVisuals(plugin,e,d,content.settings().viewDistance(),at,OrnamentVisuals.Options.read(content.settings().defaults())),e.yaw());
        }catch(RuntimeException error){displays.forEach(Entity::remove);if(hitbox!=null)hitbox.remove();throw error;}
    }
    private void tick() {
        if(!ready||store.entries().isEmpty())return;clock+=content.settings().tickInterval();
        for(var row:new ArrayList<>(active.entrySet())) {
            var e=store.entries().get(row.getKey());
            if(e==null||!loaded(e)||(!row.getValue().interaction.isValid()||row.getValue().displays.stream().anyMatch(d->!d.isValid()))) {
                row.getValue().remove();active.remove(row.getKey());
                if(e!=null&&loaded(e))retryAfter.put(e.id(),clock+content.settings().defaults().getInt("engine.retry-ticks"));
            }
        }
        reconcileLoaded();
        Map<UUID,List<Location>> players=new HashMap<>();
        for(Player p:Bukkit.getOnlinePlayers()) {
            if(!content.settings().spectators()&&p.getGameMode()==GameMode.SPECTATOR||!content.settings().invisible()&&p.isInvisible())continue;
            players.computeIfAbsent(p.getWorld().getUID(),k->new ArrayList<>()).add(p.getLocation());
        }
        for(var row:active.entrySet()) {
            var e=store.entries().get(row.getKey());var d=content.definitions().get(e.definition());var a=row.getValue();double nearest=Double.POSITIVE_INFINITY;
            for(Location p:players.getOrDefault(e.world(),List.of())) {double x=p.getX()-e.x(),y=p.getY()-e.y(),z=p.getZ()-e.z();nearest=Math.min(nearest,x*x+y*y+z*z);}
            if(held.contains(row.getKey())){a.motion=a.motion.step(d,0,content.settings().tickInterval());a.cycle=new ChestCycle.State(ChestCycle.Phase.HOLD,d.holdTicks(),true);}
            else{var frame=ChestCycle.advance(a.cycle,a.motion,d,nearest,content.settings().tickInterval());a.motion=frame.motion();a.cycle=frame.cycle();}
            for(int i=0;i<3;i++) {
                ItemDisplay display=a.displays.get(i);
                DisplayUpdates.apply(display,LuckyTransforms.create(d,a.motion.yaw(),i,a.motion),content.settings().tickInterval());
            }
            a.visuals.tick(a.motion,clock,content.settings().tickInterval(),a.cycle.nearby());
        }
    }
    @EventHandler public void chunkLoad(ChunkLoadEvent event){if(ready)reconcileLoaded();}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void chunkUnload(ChunkUnloadEvent event) {
        var c=event.getChunk();dropRuntime(e->e.world().equals(c.getWorld().getUID())&&e.chunkX()==c.getX()&&e.chunkZ()==c.getZ());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void worldUnload(WorldUnloadEvent event){dropRuntime(e->e.world().equals(event.getWorld().getUID()));}
    @EventHandler public void worldLoad(WorldLoadEvent event){if(ready)Bukkit.getScheduler().runTask(plugin,this::reconcileLoaded);}
    private void dropRuntime(java.util.function.Predicate<LuckyStore.Entry> predicate) {
        for(var e:store.entries().values())if(predicate.test(e)){var a=active.remove(e.id());if(a!=null)a.remove();retryAfter.remove(e.id());}
    }
    private void ready(){if(!ready)throw new IllegalStateException(Messages.get("lucky.not-ready"));}
    private void changed(){plugin.crates.bind(store.entries().values());}

    void setLocation(Player p,CrateFiles.Config c)throws Exception {
        ready();if(plugin.building.get())throw new IllegalStateException(Messages.get("importer.busy"));
        var d=ContentPacks.resolve(content.definitions(),c.category());if(d==null)throw new IllegalArgumentException(Messages.get("case.unknown-look",c.category(),String.join(", ",looks())));
        if(store.entries().size()>=content.settings().maxPlaced())throw new IllegalArgumentException(Messages.get("lucky.placed-limit",content.settings().maxPlaced()));
        Block block=p.getTargetBlockExact((int)Math.ceil(content.settings().selectDistance()));
        if(block==null||!block.getType().isSolid())throw new IllegalArgumentException(Messages.get("lucky.look-at-floor"));

        var placeConfig=plugin.getConfig();boolean ground=placeConfig==null||placeConfig.getBoolean("stawianie.na-ziemi",true);
        double x=block.getX()+0.5,y=block.getY()+1+d.scale()/2+(ground?0:d.hover()),z=block.getZ()+0.5;
        Location loc=new Location(p.getWorld(),x,y,z);
        if(!p.getWorld().getWorldBorder().isInside(loc)||y+LuckyTransforms.upperRadius(d)+d.bobHeight()>=p.getWorld().getMaxHeight())throw new IllegalArgumentException(Messages.get("lucky.outside-world"));
        if(store.entries().values().stream().anyMatch(e->e.world().equals(p.getWorld().getUID())&&sq(e.x()-x)+sq(e.y()-y)+sq(e.z()-z)<1))throw new IllegalArgumentException(Messages.get("lucky.too-close"));
        var e=new LuckyStore.Entry(UUID.randomUUID(),p.getWorld().getUID(),d.id(),x,y,z,LuckyMotion.wrap(p.getYaw()),c.name());
        var before=store;var next=store.put(e);
        next.save(file);store=next;changed();
        try{active.put(e.id(),spawn(e));}
        catch(Exception error){try{before.save(file);store=before;changed();}catch(Exception rollback){error.addSuppressed(rollback);}throw error;}
        MosaicChests.tell(p,Messages.get("case.location-set",c.name(),store.entries().values().stream().filter(v->c.name().equals(v.crate())).count()));
    }

    void removeLocation(CommandSender sender,String arg)throws Exception {
        ready();LuckyStore.Entry e;
        if(arg!=null){UUID id;try{id=UUID.fromString(arg);}catch(IllegalArgumentException bad){throw new IllegalArgumentException(Messages.get("case.usage-removelocation"));}e=store.entries().get(id);}
        else if(sender instanceof Player p)e=nearest(p);
        else throw new IllegalArgumentException(Messages.get("case.usage-removelocation"));
        if(e==null)throw new IllegalArgumentException(Messages.get("lucky.not-found"));
        remove(e);MosaicChests.tell(sender,Messages.get("case.location-removed",Objects.toString(e.crate(),"?"),e.id()));
    }
    private LuckyStore.Entry nearest(Player p){
        var at=p.getLocation();double range=content.settings().selectDistance();
        return store.entries().values().stream().filter(v->v.world().equals(p.getWorld().getUID())&&sq(v.x()-at.getX())+sq(v.y()-at.getY())+sq(v.z()-at.getZ())<=range*range)
            .min(Comparator.comparingDouble(v->sq(v.x()-at.getX())+sq(v.y()-at.getY())+sq(v.z()-at.getZ()))).orElse(null);
    }
    private void remove(LuckyStore.Entry e)throws Exception {
        var next=store.remove(e.id());next.save(file);store=next;var a=active.remove(e.id());if(a!=null)a.remove();retryAfter.remove(e.id());held.remove(e.id());changed();
    }

    int removeAll(String crate)throws Exception {
        var list=store.entries().values().stream().filter(e->crate.equals(e.crate())).toList();
        if(list.isEmpty())return 0;var next=store;for(var e:list)next=next.remove(e.id());next.save(file);store=next;
        for(var e:list){var a=active.remove(e.id());if(a!=null)a.remove();retryAfter.remove(e.id());held.remove(e.id());}
        changed();return list.size();
    }

    void listLocations(CommandSender sender,String crate){
        var list=store.entries().values().stream().filter(e->crate==null||crate.equals(e.crate())).sorted(Comparator.comparing((LuckyStore.Entry v)->Objects.toString(v.crate(),"")).thenComparing(v->v.id().toString())).toList();
        MosaicChests.tell(sender,Messages.get("case.locations",list.size(),active.size()));
        for(var e:list){World w=Bukkit.getWorld(e.world());MosaicChests.tell(sender,Messages.get("case.location-line",Objects.toString(e.crate(),"?"),w==null?e.world().toString():w.getName(),Math.round(e.x()*10)/10.0,Math.round(e.y()*10)/10.0,Math.round(e.z()*10)/10.0,e.id()));}
    }
    private static double sq(double v){return v*v;}
}
