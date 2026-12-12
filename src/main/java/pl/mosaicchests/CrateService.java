package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** All inventory, entity and editor operations execute synchronously on the server main thread. */
final class CrateService implements Listener {
    private final MosaicChests plugin;final CrateFiles files;final CrateMenus menus;private final KeyAuth auth;
    private final NamespacedKey keyId,keySignature;
    private final Map<UUID,Long> clicks=new HashMap<>();
    private final Map<UUID,Editor> editing=new HashMap<>();
    private static final LegacyComponentSerializer COLORS=LegacyComponentSerializer.legacyAmpersand();
    static final class Editor implements InventoryHolder {
        final UUID owner;final CrateFiles.Config original;Inventory inventory;boolean saved;
        final Map<Integer,ItemStack> initialItems=new HashMap<>();final Map<Integer,String> initialData=new HashMap<>();
        Editor(UUID owner,CrateFiles.Config original){this.owner=owner;this.original=original;}
        @Override public Inventory getInventory(){return Objects.requireNonNull(inventory);}
    }
    CrateService(MosaicChests plugin)throws Exception {
        this.plugin=plugin;files=new CrateFiles(plugin.getDataFolder().toPath());auth=KeyAuth.load(plugin.getDataFolder().toPath());
        menus=new CrateMenus(plugin,this::openFromMenu);
        keyId=new NamespacedKey(plugin,"crate_key");keySignature=new NamespacedKey(plugin,"key_auth");
    }
    void migrate(Collection<LuckyStore.Entry> placements)throws Exception{for(var e:placements)if(files.find(e.id())==null)files.create(e,null);}
    CrateFiles.Config created(LuckyStore.Entry e,String name)throws Exception{return files.create(e,name);}
    void undoCreate(CrateFiles.Config c)throws Exception{files.discardCreated(c.name());}
    String label(UUID id){var c=files.find(id);return c==null?id.toString():c.name();}
    List<String> names(){return files.all().stream().filter(c->plugin.liveCrate(c.placement())).map(CrateFiles.Config::name).sorted().toList();}
    List<ItemStack> previewItems(UUID id,int limit)throws Exception {
        if(limit<1||limit>6)throw new IllegalArgumentException(Messages.get("cinema.invalid-settings"));
        var known=files.find(id);if(known==null)return List.of();var c=files.read(known.name());
        if(!c.enabled()||!c.placement().equals(id))return List.of();
        List<ItemStack> items=new ArrayList<>();for(var drop:c.drops())if(drop.weight()>0){items.add(decode(drop.item()).clone());if(items.size()>=limit)break;}
        return List.copyOf(items);
    }
    void close(){menus.close();for(var ed:List.copyOf(editing.values())){Player p=Bukkit.getPlayer(ed.owner);if(p!=null&&p.getOpenInventory().getTopInventory().getHolder()==ed)p.closeInventory();}editing.clear();clicks.clear();}
    private void tell(CommandSender p,String key,Object...args){MosaicChests.tell(p,Messages.get(key,args));}
    private CrateFiles.Config active(String name)throws Exception {
        var c=files.read(CrateFiles.name(name));if(!plugin.liveCrate(c.placement()))throw new IllegalArgumentException(Messages.get("crates.inactive",name));return c;
    }
    boolean command(CommandSender sender,String[] args) {
        if(args.length==0||!Set.of("editdrop","givekey","givekeyall").contains(args[0].toLowerCase(Locale.ROOT)))return false;
        try {
            switch(args[0].toLowerCase(Locale.ROOT)) {
                case "editdrop" -> {if(args.length!=2||!(sender instanceof Player p))throw new IllegalArgumentException(Messages.get("crates.edit-usage"));edit(p,active(args[1]));}
                case "givekey" -> {
                    if(args.length<3||args.length>4)throw new IllegalArgumentException(Messages.get("crates.give-usage"));
                    Player target=Bukkit.getPlayerExact(args[1]);if(target==null)throw new IllegalArgumentException(Messages.get("chests.unknown-player"));
                    var c=active(args[2]);int count=count(args,args.length==4?3:-1);grant(target,c,count);tell(sender,"crates.given",count,c.name(),target.getName());
                }
                case "givekeyall" -> {
                    if(args.length<2||args.length>3)throw new IllegalArgumentException(Messages.get("crates.giveall-usage"));
                    var c=active(args[1]);int count=count(args,args.length==3?2:-1);int ok=0,skipped=0;
                    // Validate the key configuration once before giving anything to anyone.
                    key(c,1);
                    for(Player p:Bukkit.getOnlinePlayers())try{grant(p,c,count);ok++;}catch(IllegalStateException full){skipped++;tell(p,"crates.give-full");}
                    tell(sender,"crates.given-all",count,c.name(),ok,skipped);
                }
            }
        }catch(Exception e){tell(sender,"crates.error",Objects.toString(e.getMessage(),e.getClass().getSimpleName()));}
        return true;
    }
    static int count(String[] args,int index){int n=index<0?1:Integer.parseInt(args[index]);if(n<1||n>64)throw new IllegalArgumentException(Messages.get("crates.amount"));return n;}
    private ItemStack key(CrateFiles.Config c,int count)throws Exception {
        Material material=Material.matchMaterial(c.keyMaterial());if(material==null||material.isAir()||!material.isItem())throw new IllegalArgumentException(Messages.get("crates.invalid-key-material"));
        ItemStack key=new ItemStack(material,count);var meta=key.getItemMeta();
        meta.displayName(COLORS.deserialize(c.keyName().replace("{name}",c.name()).replace("{display}",c.title())));
        meta.lore(c.keyLore().stream().map(s->COLORS.deserialize(s.replace("{name}",c.name()).replace("{display}",c.title()))).toList());
        meta.setEnchantmentGlintOverride(true);meta.getPersistentDataContainer().set(keyId,PersistentDataType.STRING,c.placement().toString());
        meta.getPersistentDataContainer().set(keySignature,PersistentDataType.STRING,auth.sign(c.placement()));key.setItemMeta(meta);return key;
    }
    private void grant(Player p,CrateFiles.Config c,int count)throws Exception {
        ItemStack template=key(c,1);ItemStack[] before=InventoryPlan.copy(p.getInventory().getStorageContents()),plan=before;int left=count;
        while(left>0){var chunk=template.clone();int n=Math.min(left,template.getMaxStackSize());chunk.setAmount(n);plan=InventoryPlan.add(plan,chunk);if(plan==null)throw new IllegalStateException(Messages.get("crates.inventory-full"));left-=n;}
        apply(p,before,plan);tell(p,"crates.received",count,c.name());
    }
    private static void apply(Player p,ItemStack[] before,ItemStack[] plan){try{p.getInventory().setStorageContents(plan);}catch(RuntimeException e){try{p.getInventory().setStorageContents(before);}catch(RuntimeException restore){e.addSuppressed(restore);}throw e;}}
    static String encode(ItemStack item){if(InventoryPlan.empty(item)||item.getAmount()>item.getMaxStackSize())throw new IllegalArgumentException(Messages.get("crates.invalid-item"));byte[] bytes=item.serializeAsBytes();if(bytes.length>32768)throw new IllegalArgumentException(Messages.get("crates.item-too-large"));return Base64.getEncoder().encodeToString(bytes);}
    static ItemStack decode(String encoded){byte[] bytes=Base64.getDecoder().decode(encoded);if(bytes.length==0||bytes.length>32768)throw new IllegalArgumentException(Messages.get("crates.invalid-item"));ItemStack item=ItemStack.deserializeBytes(bytes);if(InventoryPlan.empty(item)||item.getAmount()>item.getMaxStackSize())throw new IllegalArgumentException(Messages.get("crates.invalid-item"));return item;}
    private void closeEditor(Player p,Editor ed){Bukkit.getScheduler().runTask(plugin,()->{if(p.getOpenInventory().getTopInventory().getHolder()==ed)p.closeInventory();});}
    private void edit(Player p,CrateFiles.Config c)throws Exception {
        if(editing.containsKey(c.placement()))throw new IllegalStateException(Messages.get("crates.edit-busy"));
        Editor ed=new Editor(p.getUniqueId(),c);Inventory inventory=Bukkit.createInventory(ed,54,COLORS.deserialize(Messages.get("crates.editor-title",c.name())));ed.inventory=inventory;
        for(var drop:c.drops()){int slot=Integer.parseInt(drop.id().substring(5))-1;var item=decode(drop.item());inventory.setItem(slot,item);ed.initialItems.put(slot,item.clone());ed.initialData.put(slot,drop.item());}
        for(int i=45;i<54;i++)inventory.setItem(i,button(Material.GRAY_STAINED_GLASS_PANE,"crates.editor-filler"));
        inventory.setItem(49,button(Material.LIME_DYE,"crates.editor-save"));inventory.setItem(53,button(Material.BARRIER,"crates.editor-cancel"));
        p.closeInventory();editing.put(c.placement(),ed);p.openInventory(inventory);tell(p,"crates.editor-help");
    }
    private ItemStack button(Material m,String title){var item=new ItemStack(m);var meta=item.getItemMeta();meta.displayName(COLORS.deserialize(Messages.get(title)));item.setItemMeta(meta);return item;}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void editorClick(InventoryClickEvent e) {
        if(!(e.getView().getTopInventory().getHolder() instanceof Editor ed))return;e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!ed.owner.equals(p.getUniqueId()))return;
        if(!p.hasPermission("mosaicchests.admin")){closeEditor(p,ed);return;}
        if(ed.saved)return;
        if(e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT&&e.getClick()!=ClickType.SHIFT_LEFT&&e.getClick()!=ClickType.SHIFT_RIGHT)return;
        try {
            int raw=e.getRawSlot();if(raw>=0&&raw<45){ed.inventory.setItem(raw,null);return;}
            if(raw==53){closeEditor(p,ed);return;}
            if(raw==49){
                if(!plugin.liveCrate(ed.original.placement()))throw new IllegalStateException(Messages.get("crates.inactive",ed.original.name()));
                Map<Integer,String> next=new TreeMap<>();for(int i=0;i<45;i++){var item=ed.inventory.getItem(i);if(!InventoryPlan.empty(item))next.put(i,item.equals(ed.initialItems.get(i))?ed.initialData.get(i):encode(item));}
                files.saveDrops(ed.original,next);plugin.refreshVisuals(ed.original.placement());ed.saved=true;tell(p,"crates.saved",ed.original.name());closeEditor(p,ed);return;
            }
            if(raw>=54&&e.getClickedInventory()!=null){var clicked=e.getCurrentItem();if(InventoryPlan.empty(clicked))return;encode(clicked);for(int i=0;i<45;i++)if(InventoryPlan.empty(ed.inventory.getItem(i))){ed.inventory.setItem(i,clicked.clone());return;}tell(p,"crates.editor-full");}
        }catch(Exception error){tell(p,"crates.error",Objects.toString(error.getMessage(),error.getClass().getSimpleName()));}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Editor)e.setCancelled(true);}
    @EventHandler public void editorClose(InventoryCloseEvent e){if(e.getInventory().getHolder() instanceof Editor ed){editing.remove(ed.original.placement(),ed);if(!ed.saved)tell(e.getPlayer(),"crates.discarded");}}
    @EventHandler public void quit(PlayerQuitEvent e){menus.disconnected(e.getPlayer());UUID id=e.getPlayer().getUniqueId();clicks.remove(id);editing.values().removeIf(ed->ed.owner.equals(id));}
    private boolean clickAllowed(Player p){long now=System.nanoTime(),last=clicks.getOrDefault(p.getUniqueId(),Long.MIN_VALUE/2);if(now-last<750_000_000L)return false;clicks.put(p.getUniqueId(),now);return true;}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void attack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e){
        if(!(e.getAttacked() instanceof Interaction target))return;
        // Paper initializes non-attackable targets as cancelled. This branch is read-only, never payout.
        if(e.willAttack()&&e.isCancelled())return;
        String tag=target.getPersistentDataContainer().get(new NamespacedKey(plugin,"lucky_decoration"),PersistentDataType.STRING);if(tag==null)return;
        e.setCancelled(true);Player p=e.getPlayer();
        if(p.getGameMode()==GameMode.SPECTATOR||p.isDead()||!p.hasPermission("mosaicchests.preview"))return;
        if(!p.getWorld().equals(target.getWorld())||p.getEyeLocation().distanceSquared(target.getLocation())>36||!p.hasLineOfSight(target)||!clickAllowed(p))return;
        try{
            UUID id=UUID.fromString(tag);var known=files.find(id);if(known==null||!plugin.liveCrate(id))return;
            var c=files.read(known.name());if(!c.placement().equals(id))throw new IllegalStateException(Messages.get("crates.changed"));menus.preview(p,c);
        }catch(Exception error){tell(p,"crates.error",Objects.toString(error.getMessage(),"error"));}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void interact(PlayerInteractEntityEvent e) {
        var tag=e.getRightClicked().getPersistentDataContainer().get(new NamespacedKey(plugin,"lucky_decoration"),PersistentDataType.STRING);
        if(!(e.getRightClicked() instanceof Interaction)||tag==null)return;e.setCancelled(true);
        if(e.getHand()!=EquipmentSlot.HAND)return;Player p=e.getPlayer();
        if(p.getGameMode()==GameMode.SPECTATOR||p.isDead()||!p.hasPermission("mosaicchests.open"))return;
        if(!p.getWorld().equals(e.getRightClicked().getWorld())||p.getEyeLocation().distanceSquared(e.getRightClicked().getLocation())>36||!p.hasLineOfSight(e.getRightClicked()))return;
        if(!clickAllowed(p))return;
        try{open(p,UUID.fromString(tag));}catch(Exception error){tell(p,"crates.error",Objects.toString(error.getMessage(),error.getClass().getSimpleName()));plugin.getLogger().warning(Messages.get("crates.open-error",p.getName(),tag,Objects.toString(error.getMessage(),"error")));}
    }
    void openFromMenu(Player p,UUID id,boolean animated)throws Exception {
        if(p.isDead()||p.getGameMode()==GameMode.SPECTATOR||!p.hasPermission("mosaicchests.open")){
            tell(p,"menus.cannot-open");return;
        }
        var target=plugin.crateTarget(id);
        if(target==null||!target.isValid()||!p.getWorld().equals(target.getWorld())||p.getEyeLocation().distanceSquared(target.getLocation())>36||!p.hasLineOfSight(target)){
            tell(p,"menus.too-far");return;
        }
        open(p,id,animated);
    }
    void open(Player p,UUID id)throws Exception {open(p,id,true);}
    void open(Player p,UUID id,boolean animated)throws Exception {
        if(menus.busy(p.getUniqueId())){tell(p,"menus.busy");return;}
        var known=files.find(id);if(known==null||!plugin.liveCrate(id))return;var c=files.read(known.name());
        if(!c.placement().equals(id))throw new IllegalStateException(Messages.get("crates.changed"));
        if(!c.enabled()){tell(p,"crates.disabled");return;}if(editing.containsKey(id)){tell(p,"crates.edit-busy");return;}
        if(c.total()<=0){tell(p,"crates.no-drops");return;}
        int slot=p.getInventory().getHeldItemSlot();var held=p.getInventory().getItem(slot);
        if(InventoryPlan.empty(held)||!held.hasItemMeta()||!auth.matches(id,held.getItemMeta().getPersistentDataContainer().get(keyId,PersistentDataType.STRING),held.getItemMeta().getPersistentDataContainer().get(keySignature,PersistentDataType.STRING))){tell(p,"crates.need-key",c.name());return;}
        var before=InventoryPlan.copy(p.getInventory().getStorageContents());Map<String,ItemStack[]> plans=new HashMap<>();Map<String,ItemStack> items=new HashMap<>();
        // Check ALL possible rewards before rolling: a full inventory cannot be used to reject only unwanted wins.
        for(var drop:c.drops())if(drop.weight()>0){var item=decode(drop.item());var plan=InventoryPlan.exchange(before,slot,item);if(plan==null){tell(p,"crates.inventory-full");return;}plans.put(drop.id(),plan);items.put(drop.id(),item);}
        var chosen=RewardRoll.choose(c.drops(),ThreadLocalRandom.current().nextDouble());var item=items.get(chosen.id());
        var reel=animated?menus.prepare(p,c,item,items):null;
        apply(p,before,plans.get(chosen.id()));if(reel!=null)reel.credited=true;
        try{Path log=plugin.getDataFolder().toPath().resolve("openings.log");if(Files.isSymbolicLink(log))throw new java.io.IOException("symlink");Files.writeString(log,Json.write(Map.of("time",java.time.Instant.now().toString(),"player",p.getUniqueId().toString(),"crate",c.name(),"placement",id.toString(),"reward",chosen.id(),"amount",item.getAmount()))+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception logError){plugin.getLogger().warning(Messages.get("crates.audit-error",logError.getMessage()));}
        if(reel!=null)menus.start(p,reel);else {CrateMenus.win(p,c.name(),item);menus.closePreview(p,id);}
    }
}
