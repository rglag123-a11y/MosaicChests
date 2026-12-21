package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

final class CrateService implements Listener {
    private final MosaicChests plugin;final CrateFiles files;final CrateMenus menus;private final KeyAuth auth;
    private final NamespacedKey keyId,keySignature;
    private final Map<UUID,Long> clicks=new HashMap<>();
    private final Map<String,Editor> editing=new HashMap<>();

    private static final LegacyComponentSerializer COLORS=LegacyComponentSerializer.builder().character('&').hexColors().build();
    static final class Editor implements InventoryHolder {
        final UUID owner;final CrateFiles.Config original;Inventory inventory;boolean saved;
        final Map<Integer,ItemStack> initialItems=new HashMap<>();final Map<Integer,String> initialData=new HashMap<>();

        final int bar;
        Editor(UUID owner,CrateFiles.Config original){this.owner=owner;this.original=original;bar=(Wyglad.rzedy(original)-1)*9;}
        @Override public Inventory getInventory(){return Objects.requireNonNull(inventory);}
    }
    CrateService(MosaicChests plugin)throws Exception {
        this.plugin=plugin;files=new CrateFiles(plugin.getDataFolder().toPath());auth=KeyAuth.load(Layout.dane(plugin.getDataFolder().toPath()));
        menus=new CrateMenus(plugin,this::openFromMenu);menus.massAction=this::openMany;menus.keyCounter=this::keyCount;
        keyId=new NamespacedKey(plugin,"crate_key");keySignature=new NamespacedKey(plugin,"key_auth");
    }

    String crateFor(LuckyStore.Entry e)throws Exception{
        String legacy=files.legacyCrate(e.id());if(legacy!=null&&files.exists(legacy))return legacy;
        String category=CrateFiles.name(e.definition().substring(e.definition().indexOf(':')+1));
        if(!files.exists(category))files.create(category,category);return category;
    }

    void bind(Collection<LuckyStore.Entry> entries){Map<UUID,String> m=new HashMap<>();for(var e:entries)if(e.crate()!=null)m.put(e.id(),e.crate());files.bind(m);}
    String label(UUID id){var c=files.find(id);return c==null?id.toString():c.name();}
    List<String> names(){return files.all().stream().map(CrateFiles.Config::name).sorted().toList();}
    List<ItemStack> previewItems(UUID id,int limit)throws Exception {
        if(limit<1||limit>6)throw new IllegalArgumentException(Messages.get("cinema.invalid-settings"));
        var known=files.find(id);if(known==null)return List.of();var c=files.read(known.name());if(!c.enabled())return List.of();
        List<ItemStack> items=new ArrayList<>();for(var drop:c.drops())if(drop.weight()>0){items.add(decode(drop.item()).clone());if(items.size()>=limit)break;}
        return List.copyOf(items);
    }
    void close(){menus.close();for(var ed:List.copyOf(editing.values())){Player p=Bukkit.getPlayer(ed.owner);if(p!=null&&p.getOpenInventory().getTopInventory().getHolder()==ed)p.closeInventory();}editing.clear();clicks.clear();}
    private void tell(CommandSender p,String key,Object...args){MosaicChests.tell(p,Messages.get(key,args));}
    private static void error(Player p,Exception e){Wyglad.send(p,"czat.blad",Wyglad.u().domyslna(),Map.of("blad",Tekst.plain(Objects.toString(e.getMessage(),e.getClass().getSimpleName()))));}
    private CrateFiles.Config active(String name)throws Exception {
        return files.read(CrateFiles.name(name));
    }

    boolean command(CommandSender sender,String[] args) {
        if(args.length==0)return false;
        String sub=switch(args[0].toLowerCase(Locale.ROOT)){case "givekey"->"give";case "givekeyall"->"giveall";case "editdrop"->"edit";default->args[0].toLowerCase(Locale.ROOT);};
        if(!Set.of("give","giveall","edit","preview","create","delete","enable","disable","list").contains(sub))return false;
        try {
            switch(sub) {
                case "edit" -> {if(args.length!=2||!(sender instanceof Player p))throw new IllegalArgumentException(Messages.get("case.usage-edit"));edit(p,active(args[1]));}
                case "preview" -> {if(args.length!=2||!(sender instanceof Player p))throw new IllegalArgumentException(Messages.get("case.usage-preview"));menus.preview(p,active(args[1]));}
                case "give" -> {
                    if(args.length<3||args.length>4)throw new IllegalArgumentException(Messages.get("case.usage-give"));
                    Player target=Bukkit.getPlayerExact(args[1]);if(target==null)throw new IllegalArgumentException(Messages.get("chests.unknown-player"));
                    var c=active(args[2]);int count=count(args,args.length==4?3:-1);grant(target,c,count);tell(sender,"crates.given",count,c.name(),target.getName());
                }
                case "giveall" -> {
                    if(args.length<2||args.length>3)throw new IllegalArgumentException(Messages.get("case.usage-giveall"));
                    var c=active(args[1]);int count=count(args,args.length==3?2:-1);int ok=0,skipped=0;

                    key(c,1);
                    for(Player p:Bukkit.getOnlinePlayers())try{grant(p,c,count);ok++;}catch(IllegalStateException full){skipped++;Wyglad.send(p,"czat.klucze-pelny",Wyglad.kolory(c.category()),Map.of("nazwa",Wyglad.nazwa(c)));}
                    tell(sender,"crates.given-all",count,c.name(),ok,skipped);
                }
                case "create" -> {
                    if(args.length<2||args.length>3)throw new IllegalArgumentException(Messages.get("case.usage-create"));
                    String category=args.length==3?args[2].toLowerCase(Locale.ROOT):plugin.hasLook(args[1])?args[1]:"epicka";
                    if(!plugin.hasLook(category))throw new IllegalArgumentException(Messages.get("case.unknown-look",category,String.join(", ",plugin.looks())));
                    var c=files.create(args[1],category);tell(sender,"case.created",c.name(),c.category());
                }
                case "delete" -> {
                    if(args.length!=2)throw new IllegalArgumentException(Messages.get("case.usage-delete"));
                    var c=active(args[1]);if(editing.containsKey(c.name()))throw new IllegalStateException(Messages.get("crates.edit-busy"));
                    int removed=plugin.removeLocations(c.name());files.delete(c.name());tell(sender,"case.deleted",c.name(),removed);
                }
                case "enable","disable" -> {
                    if(args.length!=2)throw new IllegalArgumentException(Messages.get("case.usage-enable"));boolean on=sub.equals("enable");
                    List<String> targets=args[1].equals("*")?names():List.of(active(args[1]).name());
                    for(String n:targets){files.setEnabled(n,on);for(UUID loc:files.locationsOf(n))plugin.refreshVisuals(loc);}
                    tell(sender,on?"case.enabled":"case.disabled",String.join(", ",targets));
                }
                case "list" -> {
                    tell(sender,"case.list",files.all().size());
                    for(var c:files.all())tell(sender,"case.list-line",c.name(),c.category(),files.locationsOf(c.name()).size(),c.drops().size(),c.enabled()?Messages.get("case.status-on"):Messages.get("case.status-off"));
                }
                default -> {return false;}
            }
        }catch(Exception e){tell(sender,"crates.error",Objects.toString(e.getMessage(),e.getClass().getSimpleName()));}
        return true;
    }
    static int count(String[] args,int index){int n=index<0?1:Integer.parseInt(args[index]);if(n<1||n>64)throw new IllegalArgumentException(Messages.get("crates.amount"));return n;}
    private ItemStack key(CrateFiles.Config c,int count)throws Exception {
        Material material=Material.matchMaterial(c.keyMaterial());if(material==null||material.isAir()||!material.isItem())throw new IllegalArgumentException(Messages.get("crates.invalid-key-material"));
        ItemStack key=new ItemStack(material,count);var meta=key.getItemMeta();
        meta.displayName(keyText(c,c.keyName()));
        meta.lore(c.keyLore().stream().map(s->keyText(c,s)).toList());
        var model=keyModel(c);if(model!=null)meta.setItemModel(model);
        meta.setEnchantmentGlintOverride(true);meta.getPersistentDataContainer().set(keyId,PersistentDataType.STRING,KeyAuth.tag(c.name()));
        meta.getPersistentDataContainer().set(keySignature,PersistentDataType.STRING,auth.sign(c.name()));key.setItemMeta(meta);return key;
    }
    static NamespacedKey keyModel(CrateFiles.Config c){
        if(c==null||c.keyModel()==null||c.keyModel().isBlank())return null;
        try{return NamespacedKey.fromString(ContentPacks.qualify("mosaicchests",c.keyModel()));}catch(RuntimeException e){return null;}
    }
    static void keyModel(ItemStack item,CrateFiles.Config c){
        var model=keyModel(c);if(model==null||InventoryPlan.empty(item))return;
        var meta=item.getItemMeta();if(meta==null)return;meta.setItemModel(model);item.setItemMeta(meta);
    }
    void refreshKeys(Player p){
        var inv=p.getInventory();var items=inv.getContents();
        for(int i=0;i<items.length;i++){
            var item=items[i];if(InventoryPlan.empty(item)||!item.hasItemMeta())continue;
            var meta=item.getItemMeta();String tag=meta.getPersistentDataContainer().get(keyId,PersistentDataType.STRING);
            if(tag==null||!tag.startsWith("skrzynia:"))continue;
            var c=files.byName(tag.substring(9));if(c==null||!isKey(item,c.name()))continue;
            var model=keyModel(c);if(Objects.equals(model,meta.hasItemModel()?meta.getItemModel():null))continue;
            meta.setItemModel(model);item.setItemMeta(meta);inv.setItem(i,item);
        }
    }
    static net.kyori.adventure.text.Component keyText(CrateFiles.Config c,String raw){
        String s=raw.replace("{name}",c.name()).replace("{display}",c.title());
        if(s.indexOf('<')<0)return Tekst.item(COLORS.deserialize(s));
        return Tekst.item(Tekst.render(s,Wyglad.kolory(c.category()),Map.of()));
    }
    private void grant(Player p,CrateFiles.Config c,int count)throws Exception {
        ItemStack template=key(c,1);ItemStack[] before=InventoryPlan.copy(p.getInventory().getStorageContents()),plan=before;int left=count;
        while(left>0){var chunk=template.clone();int n=Math.min(left,template.getMaxStackSize());chunk.setAmount(n);plan=InventoryPlan.add(plan,chunk);if(plan==null)throw new IllegalStateException(Messages.get("crates.inventory-full"));left-=n;}
        apply(p,before,plan);Wyglad.send(p,c,"czat.klucze",Wyglad.kolory(c.category()),Map.of("ilosc",count,"nazwa",Wyglad.nazwa(c)));
    }
    private static void apply(Player p,ItemStack[] before,ItemStack[] plan){try{p.getInventory().setStorageContents(plan);}catch(RuntimeException e){try{p.getInventory().setStorageContents(before);}catch(RuntimeException restore){e.addSuppressed(restore);}throw e;}}
    static String encode(ItemStack item){if(InventoryPlan.empty(item)||item.getAmount()>item.getMaxStackSize())throw new IllegalArgumentException(Messages.get("crates.invalid-item"));byte[] bytes=item.serializeAsBytes();if(bytes.length>32768)throw new IllegalArgumentException(Messages.get("crates.item-too-large"));return Base64.getEncoder().encodeToString(bytes);}
    static ItemStack decode(String encoded){byte[] bytes=Base64.getDecoder().decode(encoded);if(bytes.length==0||bytes.length>32768)throw new IllegalArgumentException(Messages.get("crates.invalid-item"));ItemStack item=ItemStack.deserializeBytes(bytes);if(InventoryPlan.empty(item)||item.getAmount()>item.getMaxStackSize())throw new IllegalArgumentException(Messages.get("crates.invalid-item"));return item;}
    private void closeEditor(Player p,Editor ed){Bukkit.getScheduler().runTask(plugin,()->{if(p.getOpenInventory().getTopInventory().getHolder()==ed)p.closeInventory();});}
    private void edit(Player p,CrateFiles.Config c)throws Exception {
        if(editing.containsKey(c.name()))throw new IllegalStateException(Messages.get("crates.edit-busy"));
        Editor ed=new Editor(p.getUniqueId(),c);Inventory inventory=Bukkit.createInventory(ed,ed.bar+9,MosaicChests.chat(Messages.get("crates.editor-title",c.name())));ed.inventory=inventory;
        for(var drop:c.drops()){int slot=Integer.parseInt(drop.id().substring(5))-1;var item=decode(drop.item());inventory.setItem(slot,item);ed.initialItems.put(slot,item.clone());ed.initialData.put(slot,drop.item());}
        for(int i=ed.bar;i<ed.bar+9;i++)inventory.setItem(i,button(Material.GRAY_STAINED_GLASS_PANE,"crates.editor-filler"));
        inventory.setItem(ed.bar+4,button(Material.LIME_DYE,"crates.editor-save"));inventory.setItem(ed.bar+8,button(Material.BARRIER,"crates.editor-cancel"));
        p.closeInventory();editing.put(c.name(),ed);p.openInventory(inventory);tell(p,"crates.editor-help");
    }
    private ItemStack button(Material m,String title){var item=new ItemStack(m);var meta=item.getItemMeta();meta.displayName(Tekst.item(MosaicChests.chat(Messages.get(title))));item.setItemMeta(meta);return item;}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void editorClick(InventoryClickEvent e) {
        if(!(e.getView().getTopInventory().getHolder() instanceof Editor ed))return;e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!ed.owner.equals(p.getUniqueId()))return;
        if(!p.hasPermission("mosaicchests.admin")){closeEditor(p,ed);return;}
        if(ed.saved)return;
        if(e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT&&e.getClick()!=ClickType.SHIFT_LEFT&&e.getClick()!=ClickType.SHIFT_RIGHT)return;
        try {
            int raw=e.getRawSlot();if(raw>=0&&raw<ed.bar){ed.inventory.setItem(raw,null);return;}
            if(raw==ed.bar+8){closeEditor(p,ed);return;}
            if(raw==ed.bar+4){
                Map<Integer,String> next=new TreeMap<>();for(int i=0;i<ed.bar;i++){var item=ed.inventory.getItem(i);if(!InventoryPlan.empty(item))next.put(i,item.equals(ed.initialItems.get(i))?ed.initialData.get(i):encode(item));}
                files.saveDrops(ed.original,next);for(UUID loc:files.locationsOf(ed.original.name()))plugin.refreshVisuals(loc);ed.saved=true;tell(p,"case.saved",ed.original.name());closeEditor(p,ed);return;
            }
            if(raw>=ed.bar+9&&e.getClickedInventory()!=null){var clicked=e.getCurrentItem();if(InventoryPlan.empty(clicked))return;encode(clicked);for(int i=0;i<ed.bar;i++)if(InventoryPlan.empty(ed.inventory.getItem(i))){ed.inventory.setItem(i,clicked.clone());return;}tell(p,"crates.editor-full");}
        }catch(Exception error){tell(p,"crates.error",Objects.toString(error.getMessage(),error.getClass().getSimpleName()));}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Editor)e.setCancelled(true);}
    @EventHandler public void editorClose(InventoryCloseEvent e){if(e.getInventory().getHolder() instanceof Editor ed){editing.remove(ed.original.name(),ed);if(!ed.saved)tell(e.getPlayer(),"crates.discarded");}}
    @EventHandler public void join(PlayerJoinEvent e){var p=e.getPlayer();Bukkit.getScheduler().runTaskLater(plugin,()->{if(p.isOnline())refreshKeys(p);},20L);}
    @EventHandler public void quit(PlayerQuitEvent e){menus.disconnected(e.getPlayer());UUID id=e.getPlayer().getUniqueId();clicks.remove(id);editing.values().removeIf(ed->ed.owner.equals(id));}
    private boolean clickAllowed(Player p){long now=System.nanoTime(),last=clicks.getOrDefault(p.getUniqueId(),Long.MIN_VALUE/2);if(now-last<750_000_000L)return false;clicks.put(p.getUniqueId(),now);return true;}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false) public void attack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e){
        if(!(e.getAttacked() instanceof Interaction target))return;

        if(e.willAttack()&&e.isCancelled())return;
        String tag=target.getPersistentDataContainer().get(new NamespacedKey(plugin,"lucky_decoration"),PersistentDataType.STRING);if(tag==null)return;
        e.setCancelled(true);Player p=e.getPlayer();
        if(p.getGameMode()==GameMode.SPECTATOR||p.isDead()||!p.hasPermission("mosaicchests.preview"))return;
        if(!p.getWorld().equals(target.getWorld())||p.getEyeLocation().distanceSquared(target.getLocation())>36||!p.hasLineOfSight(target)||!clickAllowed(p))return;
        try{
            UUID id=UUID.fromString(tag);var known=files.find(id);if(known==null||!plugin.liveCrate(id))return;
            var c=files.read(known.name()).at(id);if(!c.placement().equals(id))throw new IllegalStateException(Messages.get("crates.changed"));menus.preview(p,c);
        }catch(Exception error){error(p,error);}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void interact(PlayerInteractEntityEvent e) {
        var tag=e.getRightClicked().getPersistentDataContainer().get(new NamespacedKey(plugin,"lucky_decoration"),PersistentDataType.STRING);
        if(!(e.getRightClicked() instanceof Interaction)||tag==null)return;e.setCancelled(true);
        if(e.getHand()!=EquipmentSlot.HAND)return;Player p=e.getPlayer();
        if(p.getGameMode()==GameMode.SPECTATOR||p.isDead()||!p.hasPermission("mosaicchests.open"))return;
        if(!p.getWorld().equals(e.getRightClicked().getWorld())||p.getEyeLocation().distanceSquared(e.getRightClicked().getLocation())>36||!p.hasLineOfSight(e.getRightClicked()))return;
        if(!clickAllowed(p))return;
        try{open(p,UUID.fromString(tag),menus.animationOn(p.getUniqueId()));}catch(Exception error){error(p,error);plugin.getLogger().warning(Messages.get("crates.open-error",p.getName(),tag,Objects.toString(error.getMessage(),"error")));}
    }
    void openFromMenu(Player p,UUID id,boolean animated)throws Exception {
        if(p.isDead()||p.getGameMode()==GameMode.SPECTATOR||!p.hasPermission("mosaicchests.open")){
            Wyglad.send(p,"czat.nie-mozesz");return;
        }
        if(!reachable(p,id)){Wyglad.send(p,"czat.za-daleko");return;}
        open(p,id,animated);
    }
    private boolean reachable(Player p,UUID id){
        var target=plugin.crateTarget(id);
        return target!=null&&target.isValid()&&p.getWorld().equals(target.getWorld())&&p.getEyeLocation().distanceSquared(target.getLocation())<=36&&p.hasLineOfSight(target);
    }

    private boolean isKey(ItemStack item,String crate){
        try{
            if(crate==null||InventoryPlan.empty(item)||!item.hasItemMeta())return false;var tags=item.getItemMeta().getPersistentDataContainer();
            String id=tags.get(keyId,PersistentDataType.STRING),signature=tags.get(keySignature,PersistentDataType.STRING);
            if(auth.matches(crate,id,signature))return true;
            if(id==null||id.startsWith("skrzynia:"))return false;
            UUID old=UUID.fromString(id);String now=files.legacyCrate(old);if(now==null)now=files.crateAt(old);
            return crate.equals(now)&&auth.matches(old,id,signature);
        }catch(Exception e){return false;}
    }

    int keyCount(Player p,UUID id){
        var c=id==null?null:files.find(id);if(c==null)return 0;
        int n=0;for(var item:p.getInventory().getStorageContents())if(isKey(item,c.name()))n+=item.getAmount();return n;
    }

    void openMany(Player p,UUID id,int count)throws Exception {
        if(count<1||count>64)throw new IllegalArgumentException(Messages.get("crates.amount"));
        if(p.isDead()||p.getGameMode()==GameMode.SPECTATOR||!p.hasPermission("mosaicchests.open")){Wyglad.send(p,"czat.nie-mozesz");return;}
        if(!Wyglad.u().masowe().wlaczone())return;
        if(!reachable(p,id)){Wyglad.send(p,"czat.za-daleko");return;}
        if(menus.busy(p.getUniqueId())){Wyglad.send(p,"czat.zajety");return;}
        var known=files.find(id);if(known==null||!plugin.liveCrate(id))return;var c=files.read(known.name()).at(id);
        if(!c.placement().equals(id))throw new IllegalStateException(Messages.get("crates.changed"));
        var k=Wyglad.kolory(c.category());Map<String,Object> ph=Map.of("nazwa",Wyglad.nazwa(c));
        if(!c.enabled()){Wyglad.send(p,"czat.wylaczona",k,ph);return;}if(editing.containsKey(c.name())){Wyglad.send(p,"czat.edytowana",k,ph);return;}
        if(c.total()<=0){Wyglad.send(p,"czat.brak-dropu",k,ph);return;}
        String holder=menus.crateHolder(id);if(holder!=null){Wyglad.send(p,c,"czat.skrzynia-zajeta",k,Map.of("nazwa",Wyglad.nazwa(c),"gracz",holder));return;}
        var before=InventoryPlan.copy(p.getInventory().getStorageContents());
        int keys=0;for(var item:before)if(isKey(item,c.name()))keys+=item.getAmount();
        if(keys<count){Wyglad.send(p,"masowe.za-malo-kluczy",k,Map.of("nazwa",Wyglad.nazwa(c),"ilosc",count,"klucze",keys));return;}
        Map<String,ItemStack> items=new HashMap<>();for(var drop:c.drops())if(drop.weight()>0)items.put(drop.id(),decode(drop.item()));
        var state=before;List<CrateFiles.Drop> won=new ArrayList<>();
        for(int i=0;i<count;i++){
            int slot=-1;for(int s=0;s<state.length;s++)if(isKey(state[s],c.name())){slot=s;break;}
            if(slot<0)break;
            Map<String,ItemStack[]> plans=new HashMap<>();boolean fits=true;
            for(var e:items.entrySet()){var plan=InventoryPlan.exchange(state,slot,e.getValue());if(plan==null){fits=false;break;}plans.put(e.getKey(),plan);}
            if(!fits)break;
            var chosen=RewardRoll.choose(c.drops(),ThreadLocalRandom.current().nextDouble());state=plans.get(chosen.id());won.add(chosen);
        }
        if(won.isEmpty()){Wyglad.send(p,"czat.pelny-ekwipunek",k,ph);return;}
        apply(p,before,state);
        try{
            Path log=Layout.otwarcia(plugin.getDataFolder().toPath());Files.createDirectories(log.getParent());if(Files.isSymbolicLink(log))throw new java.io.IOException("symlink");
            StringBuilder lines=new StringBuilder();String now=java.time.Instant.now().toString();
            for(var d:won)lines.append(Json.write(Map.of("time",now,"player",p.getUniqueId().toString(),"crate",c.name(),"placement",id.toString(),"reward",d.id(),"amount",items.get(d.id()).getAmount(),"mass",won.size()))).append("\n");
            Files.writeString(log,lines.toString(),StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        }catch(Exception logError){plugin.getLogger().warning(Messages.get("crates.audit-error",logError.getMessage()));}
        List<ItemStack> rewards=new ArrayList<>();List<Double> weights=new ArrayList<>();
        for(var d:won){rewards.add(items.get(d.id()));weights.add(d.weight());}
        menus.celebrateMany(p,c,rewards,weights,count);
    }

    void push(Player p,UUID id){
        try{
            var o=Wyglad.u().odpychanie();if(!o.wlaczone()||(o.sila()<=0&&o.wysokosc()<=0)||p.isInsideVehicle()||p.isGliding()||p.isFlying())return;
            var target=plugin.crateTarget(id);if(target==null)return;
            Location from=target.getLocation(),at=p.getLocation();if(from==null||at==null||from.getWorld()!=at.getWorld())return;
            Vector away=at.toVector().subtract(from.toVector()).setY(0);
            if(away.lengthSquared()<1e-4){var dir=at.getDirection();away=dir==null?new Vector(1,0,0):dir.multiply(-1).setY(0);}
            if(away.lengthSquared()<1e-4)away=new Vector(1,0,0);
            p.setVelocity(away.normalize().multiply(o.sila()).setY(o.wysokosc()));
            if(!o.dzwiek().isBlank())p.playSound(at,o.dzwiek(),SoundCategory.PLAYERS,.6f,1f);
        }catch(RuntimeException e){var log=plugin.getLogger();if(log!=null)log.fine("MosaicChests odpychanie: "+e);}
    }
    void open(Player p,UUID id,boolean animated)throws Exception {
        if(menus.busy(p.getUniqueId())){Wyglad.send(p,"czat.zajety");return;}
        var known=files.find(id);if(known==null||!plugin.liveCrate(id))return;var c=files.read(known.name()).at(id);
        if(!c.placement().equals(id))throw new IllegalStateException(Messages.get("crates.changed"));
        var k=Wyglad.kolory(c.category());Map<String,Object> ph=Map.of("nazwa",Wyglad.nazwa(c));
        if(!c.enabled()){Wyglad.send(p,"czat.wylaczona",k,ph);return;}if(editing.containsKey(c.name())){Wyglad.send(p,"czat.edytowana",k,ph);return;}
        if(c.total()<=0){Wyglad.send(p,"czat.brak-dropu",k,ph);return;}
        String holder=menus.crateHolder(id);if(holder!=null){Wyglad.send(p,c,"czat.skrzynia-zajeta",k,Map.of("nazwa",Wyglad.nazwa(c),"gracz",holder));return;}
        int slot=p.getInventory().getHeldItemSlot();var held=p.getInventory().getItem(slot);
        if(!isKey(held,c.name())){Wyglad.send(p,c,"czat.brak-klucza",k,ph);push(p,id);return;}
        var before=InventoryPlan.copy(p.getInventory().getStorageContents());Map<String,ItemStack[]> plans=new HashMap<>();Map<String,ItemStack> items=new HashMap<>();

        for(var drop:c.drops())if(drop.weight()>0){var item=decode(drop.item());var plan=InventoryPlan.exchange(before,slot,item);if(plan==null){Wyglad.send(p,"czat.pelny-ekwipunek",k,ph);return;}plans.put(drop.id(),plan);items.put(drop.id(),item);}
        var chosen=RewardRoll.choose(c.drops(),ThreadLocalRandom.current().nextDouble());var item=items.get(chosen.id());
        var show=animated?menus.prepare(p,c,item,chosen.weight(),items):null;
        apply(p,before,plans.get(chosen.id()));if(show!=null)show.credited=true;
        try{Path log=Layout.otwarcia(plugin.getDataFolder().toPath());Files.createDirectories(log.getParent());if(Files.isSymbolicLink(log))throw new java.io.IOException("symlink");Files.writeString(log,Json.write(Map.of("time",java.time.Instant.now().toString(),"player",p.getUniqueId().toString(),"crate",c.name(),"placement",id.toString(),"reward",chosen.id(),"amount",item.getAmount()))+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception logError){plugin.getLogger().warning(Messages.get("crates.audit-error",logError.getMessage()));}
        if(show!=null)menus.start(p,show);else {menus.celebrate(p,c,item,chosen.weight(),true);menus.closePreview(p,id);}
    }
}
