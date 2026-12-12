package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Read-only drop viewer and a CS-style horizontal reel. No inventory payout is performed here. */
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
    static final int ANIMATED_SLOT=47, INSTANT_SLOT=51;
    static final class Preview extends View {
        final UUID crate;boolean pending;
        Preview(UUID owner,UUID crate){super(owner);this.crate=crate;}
    }
    @FunctionalInterface interface OpenAction {void open(Player player,UUID crate,boolean animated)throws Exception;}
    static final class Spin extends View {
        final String crate;final ItemStack winner;final List<ItemStack> tape;
        final RouletteMath.Completion completion=new RouletteMath.Completion();
        BukkitTask task;int elapsed,lastCenter=-1;boolean credited;
        Spin(UUID owner,String crate,ItemStack winner,List<ItemStack> tape){super(owner);this.crate=crate;this.winner=winner.clone();this.tape=List.copyOf(tape);}
    }
    private final MosaicChests plugin;private final OpenAction opener;final Settings settings;
    private final Map<UUID,Spin> spins=new HashMap<>();private final Map<UUID,View> previews=new HashMap<>();
    private static final LegacyComponentSerializer COLORS=LegacyComponentSerializer.legacyAmpersand();
    CrateMenus(MosaicChests plugin,OpenAction opener){this.plugin=plugin;this.opener=Objects.requireNonNull(opener);settings=Settings.read(plugin.getConfig());}
    boolean busy(UUID id){return spins.containsKey(id);}
    private static void tell(Player p,String key,Object...args){MosaicChests.tell(p,Messages.get(key,args));}
    private ItemStack button(Material type,String key,Object...args){var item=new ItemStack(type);var meta=item.getItemMeta();meta.displayName(COLORS.deserialize(Messages.get(key,args)));item.setItemMeta(meta);return item;}
    void preview(Player p,CrateFiles.Config c)throws Exception {
        if(busy(p.getUniqueId())){tell(p,"menus.busy");return;}
        Preview view=new Preview(p.getUniqueId(),c.placement());view.inventory=Bukkit.createInventory(view,54,COLORS.deserialize(Messages.get("menus.preview-title",c.name())));
        for(var drop:c.drops()){
            var item=CrateService.decode(drop.item()).clone();var meta=item.getItemMeta();
            var lore=new ArrayList<net.kyori.adventure.text.Component>();if(meta.lore()!=null)lore.addAll(meta.lore());
            lore.add(COLORS.deserialize(Messages.get("menus.chance",RouletteMath.percent(drop.weight(),c.total()))));
            lore.add(COLORS.deserialize(Messages.get("menus.weight",drop.weight())));
            if(drop.weight()==0)lore.add(COLORS.deserialize(Messages.get("menus.inactive-drop")));
            meta.lore(lore);item.setItemMeta(meta);view.inventory.setItem(Integer.parseInt(drop.id().substring(5))-1,item);
        }
        for(int i=45;i<54;i++)view.inventory.setItem(i,button(Material.PURPLE_STAINED_GLASS_PANE,"menus.filler"));
        view.inventory.setItem(49,button(Material.BARRIER,"menus.close"));
        view.inventory.setItem(45,button(Material.BOOK,c.enabled()?"menus.preview-info":"menus.preview-disabled"));
        view.inventory.setItem(ANIMATED_SLOT,button(Material.ENDER_EYE,settings.enabled()?"menus.open-animated":"menus.animation-disabled"));
        view.inventory.setItem(INSTANT_SLOT,button(Material.TRIPWIRE_HOOK,"menus.open-instant"));
        p.closeInventory();previews.put(p.getUniqueId(),view);
        try{p.openInventory(view.inventory);if(p.getOpenInventory().getTopInventory().getHolder()!=view)previews.remove(p.getUniqueId(),view);}catch(RuntimeException e){previews.remove(p.getUniqueId(),view);throw e;}
    }
    Spin prepare(Player p,CrateFiles.Config c,ItemStack winner,Map<String,ItemStack> candidates){
        if(!settings.enabled())return null;if(busy(p.getUniqueId()))throw new IllegalStateException(Messages.get("menus.busy"));
        List<ItemStack> tape=new ArrayList<>();for(int i=0;i<RouletteMath.TAPE_SIZE;i++){
            var decoration=RewardRoll.choose(c.drops(),ThreadLocalRandom.current().nextDouble());tape.add(Objects.requireNonNull(candidates.get(decoration.id())).clone());
        }
        tape.set(RouletteMath.STOP,winner.clone());Spin spin=new Spin(p.getUniqueId(),c.name(),winner,tape);
        spin.inventory=Bukkit.createInventory(spin,27,COLORS.deserialize(Messages.get("menus.spin-title",c.name())));
        for(int i=0;i<27;i++)spin.inventory.setItem(i,button(i<9?Material.PURPLE_STAINED_GLASS_PANE:Material.PINK_STAINED_GLASS_PANE,"menus.filler"));
        spin.inventory.setItem(4,button(Material.LIME_STAINED_GLASS_PANE,"menus.top-marker"));spin.inventory.setItem(22,button(Material.LIME_STAINED_GLASS_PANE,"menus.bottom-marker"));
        render(spin,RouletteMath.START);return spin;
    }
    private void render(Spin spin,int center){for(int i=0;i<9;i++)spin.inventory.setItem(9+i,spin.tape.get(center-4+i).clone());spin.lastCenter=center;}
    /** The key/reward exchange has already succeeded. Closing this GUI never rerolls, refunds or pays twice. */
    void start(Player p,Spin spin){
        if(!spin.credited)throw new IllegalStateException("uncredited roulette");
        try{
            p.closeInventory();spins.put(spin.owner,spin);p.openInventory(spin.inventory);
            if(spin.completion.ended()||p.getOpenInventory().getTopInventory().getHolder()!=spin){end(p,spin,false);return;}
            spin.task=Bukkit.getScheduler().runTaskTimer(plugin,()->tick(p,spin),1,1);
        }catch(RuntimeException e){end(p,spin,true);plugin.getLogger().warning(Messages.get("menus.animation-error",spin.crate,Objects.toString(e.getMessage(),"error")));}
    }
    private void tick(Player p,Spin spin){
        if(spin.completion.ended())return;
        try{
            if(!p.isOnline()||p.getOpenInventory().getTopInventory().getHolder()!=spin){end(p,spin,false);return;}
            int center=RouletteMath.center(++spin.elapsed,settings.duration());
            if(center!=spin.lastCenter){render(spin,center);if(settings.sound())p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,.35f,1.8f-.8f*Math.min(1,(float)spin.elapsed/settings.duration()));}
            if(spin.elapsed>=settings.duration())announce(p,spin);
            if(spin.elapsed>=settings.duration()+settings.hold())end(p,spin,true);
        }catch(RuntimeException e){end(p,spin,true);plugin.getLogger().warning(Messages.get("menus.animation-error",spin.crate,Objects.toString(e.getMessage(),"error")));}
    }
    private void announce(Player p,Spin spin){
        if(spin.credited&&spin.completion.announce()){
            render(spin,RouletteMath.STOP);
            if(p.isOnline()){win(p,spin.crate,spin.winner);if(settings.sound())p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.5f,1.3f);}
        }
    }
    static void win(Player p,String crate,ItemStack item){String title=item.hasItemMeta()&&item.getItemMeta().hasDisplayName()?COLORS.serialize(item.getItemMeta().displayName()):item.getType().name();tell(p,"crates.won",crate,item.getAmount(),title);}
    private void end(Player p,Spin spin,boolean close){
        if(!spin.completion.end())return;if(spin.task!=null)spin.task.cancel();spins.remove(spin.owner,spin);
        announce(p,spin);if(close&&p.getOpenInventory().getTopInventory().getHolder()==spin)p.closeInventory();
    }
    void disconnected(Player p){var spin=spins.get(p.getUniqueId());if(spin!=null)end(p,spin,false);previews.remove(p.getUniqueId());}
    void close(){
        for(var spin:List.copyOf(spins.values())){Player p=Bukkit.getPlayer(spin.owner);if(p!=null)end(p,spin,true);else if(spin.task!=null)spin.task.cancel();}
        for(var view:List.copyOf(previews.values())){Player p=Bukkit.getPlayer(view.owner);if(p!=null&&p.getOpenInventory().getTopInventory().getHolder()==view)p.closeInventory();}
        spins.clear();previews.clear();
    }
    void closePreview(Player p,UUID crate){
        if(p.getOpenInventory().getTopInventory().getHolder() instanceof Preview v&&v.crate.equals(crate))p.closeInventory();
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof View view))return;e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!view.owner.equals(p.getUniqueId()))return;
        if(view instanceof Preview preview&&e.getClick()==ClickType.LEFT&&(e.getRawSlot()==ANIMATED_SLOT||e.getRawSlot()==INSTANT_SLOT)){
            if(preview.pending)return;boolean animated=e.getRawSlot()==ANIMATED_SLOT;
            if(animated&&!settings.enabled()){tell(p,"menus.animation-disabled");return;}
            preview.pending=true;
            try{Bukkit.getScheduler().runTask(plugin,()->{
                try{
                    if(!p.isOnline()||p.getOpenInventory().getTopInventory().getHolder()!=preview)return;
                    opener.open(p,preview.crate,animated);
                }catch(Exception error){tell(p,"crates.error",Objects.toString(error.getMessage(),"error"));}
                finally{preview.pending=false;}
            });}catch(RuntimeException error){preview.pending=false;tell(p,"crates.error",Objects.toString(error.getMessage(),"error"));}
            return;
        }
        if(!(view instanceof Spin)&&e.getRawSlot()==49)Bukkit.getScheduler().runTask(plugin,()->{if(p.getOpenInventory().getTopInventory().getHolder()==view)p.closeInventory();});
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof View)e.setCancelled(true);}
    @EventHandler public void closed(InventoryCloseEvent e){if(!(e.getInventory().getHolder() instanceof View view))return;if(view instanceof Spin spin&&e.getPlayer() instanceof Player p)end(p,spin,false);else previews.remove(view.owner,view);}
}
