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
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.nio.file.Path;
import java.util.*;

/** Admin-placed, rotating three-part decorative shulker. All Bukkit access is main-thread only. */
final class LuckyDecorations implements Listener {
    private final MosaicChests plugin;
    private final Path file;
    private final NamespacedKey key;
    private LuckyStore store;
    private LuckyContent content=LuckyContent.EMPTY;
    private final Map<UUID,Active> active=new HashMap<>();
    private final Map<UUID,Long> retryAfter=new HashMap<>();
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
        this.plugin=plugin;file=plugin.getDataFolder().toPath().resolve("decorations.json");store=LuckyStore.read(file);key=new NamespacedKey(plugin,"lucky_decoration");
    }
    Collection<LuckyStore.Entry> placements(){return store.entries().values();}
    void refresh(UUID id){var a=active.get(id);if(a!=null)a.visuals.refresh();}
    Interaction target(UUID id){var a=active.get(id);return a==null?null:a.interaction;}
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
            var frame=ChestCycle.advance(a.cycle,a.motion,d,nearest,content.settings().tickInterval());a.motion=frame.motion();a.cycle=frame.cycle();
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
    boolean command(CommandSender sender,String[] args) {
        if(args.length==0||!args[0].equalsIgnoreCase("lucky"))return false;
        if(!sender.hasPermission("mosaicchests.admin")){MosaicChests.tell(sender,Messages.get("lucky.no-permission"));return true;}
        try {
            if(!ready)throw new IllegalStateException(Messages.get("lucky.not-ready"));
            if(args.length==1||args.length==2&&args[1].equalsIgnoreCase("list")) {
                MosaicChests.tell(sender,Messages.get("lucky.list",String.join(", ",content.definitions().keySet()),store.entries().size(),active.size()));
                for(var e:store.entries().values().stream().sorted(Comparator.comparing(v->v.id().toString())).toList())MosaicChests.tell(sender,Messages.get("crates.placed-line",plugin.crates.label(e.id()),e.id(),e.definition(),e.world(),e.x(),e.y(),e.z()));
                return true;
            }
            if(args[1].equalsIgnoreCase("place")&&(args.length==3||args.length==4)) {
                if(!(sender instanceof Player p))throw new IllegalArgumentException(Messages.get("lucky.player-only"));
                if(plugin.building.get())throw new IllegalStateException(Messages.get("importer.busy"));
                var d=ContentPacks.resolve(content.definitions(),args[2]);if(d==null)throw new IllegalArgumentException(Messages.get("lucky.unknown-definition"));
                if(store.entries().size()>=content.settings().maxPlaced())throw new IllegalArgumentException(Messages.get("lucky.placed-limit",content.settings().maxPlaced()));
                Block block=p.getTargetBlockExact((int)Math.ceil(content.settings().selectDistance()));
                if(block==null||!block.getType().isSolid())throw new IllegalArgumentException(Messages.get("lucky.look-at-floor"));
                double x=block.getX()+0.5,y=block.getY()+1+d.scale()/2+d.hover(),z=block.getZ()+0.5;
                Location loc=new Location(p.getWorld(),x,y,z);
                if(!p.getWorld().getWorldBorder().isInside(loc)||y+LuckyTransforms.upperRadius(d)+d.bobHeight()>=p.getWorld().getMaxHeight())throw new IllegalArgumentException(Messages.get("lucky.outside-world"));
                if(store.entries().values().stream().anyMatch(e->e.world().equals(p.getWorld().getUID())&&sq(e.x()-x)+sq(e.y()-y)+sq(e.z()-z)<1))throw new IllegalArgumentException(Messages.get("lucky.too-close"));
                var e=new LuckyStore.Entry(UUID.randomUUID(),p.getWorld().getUID(),d.id(),x,y,z,LuckyMotion.wrap(p.getYaw()));
                var before=store;var next=store.put(e);var config=plugin.crates.created(e,args.length==4?args[3]:null);
                try{next.save(file);store=next;active.put(e.id(),spawn(e));}
                catch(Exception error){try{before.save(file);store=before;plugin.crates.undoCreate(config);}catch(Exception rollback){error.addSuppressed(rollback);}throw error;}
                MosaicChests.tell(sender,Messages.get("crates.placed",config.name(),config.category(),d.radius()));return true;
            }
            if(Set.of("remove","info").contains(args[1].toLowerCase(Locale.ROOT))&&args.length<=3) {
                LuckyStore.Entry e;
                if(args.length==3){
                    UUID id;try{id=UUID.fromString(args[2]);}catch(IllegalArgumentException ignored){id=plugin.crates.files.read(args[2]).placement();}
                    e=store.entries().get(id);
                }
                else if(sender instanceof Player p) {
                    var at=p.getLocation();double range=content.settings().selectDistance();
                    e=store.entries().values().stream().filter(v->v.world().equals(p.getWorld().getUID())&&sq(v.x()-at.getX())+sq(v.y()-at.getY())+sq(v.z()-at.getZ())<=range*range)
                        .min(Comparator.comparingDouble(v->sq(v.x()-at.getX())+sq(v.y()-at.getY())+sq(v.z()-at.getZ()))).orElse(null);
                }else throw new IllegalArgumentException(Messages.get("lucky.console-id"));
                if(e==null)throw new IllegalArgumentException(Messages.get("lucky.not-found"));
                if(args[1].equalsIgnoreCase("info")) {MosaicChests.tell(sender,Messages.get("crates.placed-line",plugin.crates.label(e.id()),e.id(),e.definition(),e.world(),e.x(),e.y(),e.z()));return true;}
                var next=store.remove(e.id());next.save(file);store=next;var a=active.remove(e.id());if(a!=null)a.remove();retryAfter.remove(e.id());
                MosaicChests.tell(sender,Messages.get("lucky.removed",e.id()));return true;
            }
            MosaicChests.tell(sender,Messages.get("lucky.usage"));
        }catch(Exception e){MosaicChests.tell(sender,Messages.get("lucky.error",Objects.toString(e.getMessage(),e.getClass().getSimpleName())));}
        return true;
    }
    List<String> complete(CommandSender sender,String[] args) {
        if(!sender.hasPermission("mosaicchests.admin"))return List.of();
        if(args.length==1)return List.of("lucky");if(!args[0].equalsIgnoreCase("lucky"))return List.of();
        if(args.length==2)return List.of("list","place","remove","info");
        if(args.length==3&&args[1].equalsIgnoreCase("place"))return List.copyOf(content.definitions().keySet());
        if(args.length==3&&Set.of("remove","info").contains(args[1].toLowerCase(Locale.ROOT)))return plugin.crates.names();return List.of();
    }
    private static double sq(double v){return v*v;}
}
