package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MosaicChests extends JavaPlugin implements Listener,TabExecutor {
    private static final UUID PACK=UUID.nameUUIDFromBytes("mosaicchests:decorations".getBytes(StandardCharsets.UTF_8));
    final AtomicBoolean building=new AtomicBoolean();
    Map<String,PackItem> items=Map.of();
    private LuckyDecorations decorations;
    CrateService crates;
    void refreshVisuals(UUID id){if(decorations!=null)decorations.refresh(id);}
    org.bukkit.entity.Interaction crateTarget(UUID id){return decorations==null?null:decorations.target(id);}
    CrateShow.Stage crateStage(UUID id){return decorations==null?null:decorations.stage(id);}
    void holdCrate(UUID id,boolean open){if(decorations!=null)decorations.hold(id,open);}
    boolean liveCrate(UUID id){return decorations!=null&&decorations.has(id);}
    boolean hasLook(String look){return decorations!=null&&decorations.hasLook(look);}
    List<String> looks(){return decorations==null?List.of():decorations.looks();}
    int removeLocations(String crate)throws Exception{return decorations==null?0:decorations.removeAll(crate);}
    private PackHttpServer http;
    private ClientVersions versions;
    private PackBuilder.Artifact artifact;
    private String base;
    private boolean valid,stopping;
    private boolean integrated;
    private Path integrationContents;
    private final ResourcePackRefresh refresh=new ResourcePackRefresh();
    private final Map<UUID,Long> lastSent=new HashMap<>();
    private final Set<UUID> pendingReapply=new HashSet<>();
    record Loaded(Map<String,PackItem> items,LuckyContent content) {}
    static Loaded load(Path data)throws Exception {
        var y=ContentPacks.readYaml(data.resolve("chests.yml"));var settings=LuckyContent.read(data);Map<String,PackItem> items=new LinkedHashMap<>();
        var models=y.getConfigurationSection("models");if(models==null)throw new IllegalArgumentException(Messages.get("chests.invalid-assets","models"));
        for(String id:models.getKeys(false)){String full=ContentPacks.qualify("mosaicchests",id);items.put(full,new PackItem(full,models.getString(id+".model","")));}
        var chests=y.getConfigurationSection("chests");Map<String,LuckyContent.Definition> defs=new LinkedHashMap<>();
        if(chests!=null)for(String id:chests.getKeys(false)){var d=LuckyContent.parse("mosaicchests",id,Objects.requireNonNull(chests.getConfigurationSection(id)),settings);defs.put(d.id(),d);}
        var content=new LuckyContent(settings,defs);content.validate(List.copyOf(items.values()));return new Loaded(Map.copyOf(items),content);
    }
    @Override public void onEnable() {
        try {
            saveDefaultConfig();Path data=getDataFolder().toPath();
            Messages.prune(data.resolve("config.yml"),Messages.OLD_CONFIG);
            Messages.prune(data.resolve("messages.yml"),Messages.OLD_MESSAGES);
            Messages.file(this,"config.yml");reloadConfig();Wyglad.load(getConfig());Messages.file(this,"messages.yml");Messages.load(data.resolve("messages.yml"));
            int moved=Layout.migrate(data);if(moved>0)getLogger().info(Messages.get("case.layout-migrated",moved));
            if(!Bukkit.getMinecraftVersion().equals("1.21.4"))throw new IllegalStateException(Messages.get("chests.engine"));
            installLook(Layout.wyglad(data));
            var manager=Bukkit.getPluginManager().getPlugin("MosaicItems");
            integrated=bridgeMode(getConfig().getString("pack.mode"),manager!=null&&manager.isEnabled());
            if(integrated)integrationContents=manager.getDataFolder().toPath().resolve("contents");
            base=getConfig().getString("public-base-url","").replaceAll("/+$","");
            try{var u=URI.create(base);valid=Set.of("http","https").contains(u.getScheme())&&u.getHost()!=null&&!u.getHost().equals("example.invalid")&&u.getQuery()==null&&u.getFragment()==null&&u.getUserInfo()==null;}catch(RuntimeException ignored){valid=false;}
            if(!integrated&&getConfig().getBoolean("http.enabled")) {
                int port=getConfig().getInt("http.port");if(port<1||port>65535)throw new IllegalArgumentException(Messages.get("chests.invalid-config"));
                http=new PackHttpServer(getConfig().getString("http.bind"),port);
            }
            versions=new ClientVersions(getLogger());decorations=new LuckyDecorations(this);
            int created=CrateFiles.firstRun(getDataFolder().toPath());if(created>0)getLogger().info(Messages.get("case.first-run",created));
            int keys=CrateFiles.refreshKeys(getDataFolder().toPath());if(keys>0)getLogger().info(Messages.get("case.keys-refreshed",keys));
            crates=new CrateService(this);int assigned=decorations.assign(crates);if(assigned>0)getLogger().info(Messages.get("case.assigned",assigned));
            Bukkit.getPluginManager().registerEvents(crates,this);Bukkit.getPluginManager().registerEvents(crates.menus,this);
            Bukkit.getPluginManager().registerEvents(decorations,this);Bukkit.getPluginManager().registerEvents(this,this);
            Objects.requireNonNull(getCommand("mosaicchests")).setExecutor(this);Objects.requireNonNull(getCommand("mosaicchests")).setTabCompleter(this);
            rebuild(Bukkit.getConsoleSender(),false,true);
            if(!integrated&&!valid)getLogger().warning(Messages.get("chests.url"));
        }catch(Exception e){getLogger().log(java.util.logging.Level.SEVERE,Messages.get("chests.error",e.getMessage()),e);Bukkit.getPluginManager().disablePlugin(this);}
    }
    @Override public void onDisable(){stopping=true;refresh.clear();Bukkit.getScheduler().cancelTasks(this);if(crates!=null)crates.close();if(decorations!=null)decorations.close();if(http!=null)http.close();}


    private void installLook(Path look)throws Exception {
        CrateFiles.safe(look);Files.createDirectories(look);Path chests=look.resolve("chests.yml");
        if(!Files.exists(chests,LinkOption.NOFOLLOW_LINKS))copyResource("chests.yml",chests);
        try(var in=Objects.requireNonNull(getResource("chests.yml"))){Messages.mergeFile(chests,in);}
        try(var in=Objects.requireNonNull(getResource("assets.txt"))) {
            for(String path:new String(in.readAllBytes(),StandardCharsets.UTF_8).lines().toList())if(!path.isBlank()&&!Files.exists(look.resolve(path),LinkOption.NOFOLLOW_LINKS))copyResource(path,look.resolve(path));
        }
    }
    private void copyResource(String name,Path target)throws Exception {
        Files.createDirectories(target.getParent());CrateFiles.safe(target);
        try(var in=Objects.requireNonNull(getResource(name),name)){Files.copy(in,target);}
    }
    ItemStack makeItem(PackItem definition,int amount) {
        var stack=new ItemStack(Material.PAPER,amount);var meta=stack.getItemMeta();meta.setItemModel(Objects.requireNonNull(NamespacedKey.fromString(definition.id())));stack.setItemMeta(meta);return stack;
    }
    private void rebuild(CommandSender sender,boolean resend,boolean initial) {
        if(!building.compareAndSet(false,true)){tell(sender,Messages.get("importer.busy"));return;}
        final Loaded next;
        try{Messages.load(getDataFolder().toPath().resolve("messages.yml"));Wyglad.load(Messages.file(this,"config.yml"));next=load(Layout.wyglad(getDataFolder().toPath()));crates.files.reload();decorations.syncLooks(crates.files,next.content());decorations.validate(next.content());}
        catch(Exception e){building.set(false);tell(sender,Messages.get("chests.error",e.getMessage()));if(initial)Bukkit.getPluginManager().disablePlugin(this);return;}
        tell(sender,Messages.get("chests.building"));
        Bukkit.getScheduler().runTaskAsynchronously(this,()->{
            try {
                var pack=new PackBuilder().build(Layout.wyglad(getDataFolder().toPath()).resolve("assets"),Layout.wyglad(getDataFolder().toPath()).resolve("paczka"),next.items());
                if(stopping)return;
                if(integrated)new PackBridge().export(pack.file(),integrationContents);
                if(stopping)return;
                Bukkit.getScheduler().runTask(this,()->{
                    try {
                        if(stopping)return;decorations.validate(next.content());items=next.items();artifact=pack;if(http!=null)http.publish(List.of(pack));decorations.apply(next.content());
                        tell(sender,Messages.get("chests.built",items.size(),next.content().definitions().size(),pack.fileName()));
                        if(integrated) {
                            tell(sender,Messages.get("bridge.ready",integrationContents.resolve(PackBridge.FOLDER)));
                            if(resend)requestItemsRebuild(sender);
                        } else {
                            if(http==null)tell(sender,Messages.get("chests.external"));
                            if(resend||getConfig().getBoolean("pack.send-on-join"))for(Player p:Bukkit.getOnlinePlayers())send(p,false,resend);
                        }
                    }catch(Exception e){tell(sender,Messages.get("chests.error",e.getMessage()));if(initial)Bukkit.getPluginManager().disablePlugin(this);}finally{building.set(false);}
                });
            }catch(Exception e){if(stopping)return;Bukkit.getScheduler().runTask(this,()->{building.set(false);tell(sender,Messages.get("chests.error",e.getMessage()));if(initial)Bukkit.getPluginManager().disablePlugin(this);});}
        });
    }
    static boolean bridgeMode(String mode,boolean available) {
        if(mode==null||!Set.of("auto","mosaicitems","standalone").contains(mode))throw new IllegalArgumentException(Messages.get("bridge.mode"));
        if(mode.equals("mosaicitems")&&!available)throw new IllegalStateException(Messages.get("bridge.no-manager"));
        return available&&!mode.equals("standalone");
    }
    private void requestItemsRebuild(CommandSender sender) {
        var manager=Bukkit.getPluginManager().getPlugin("MosaicItems");
        if(manager==null||!manager.isEnabled()){tell(sender,Messages.get("bridge.no-manager"));return;}
        tell(sender,Messages.get("bridge.build"));
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"mosaicitems texturepack");
    }
    private boolean send(Player p,boolean feedback,boolean replace) {
        if(integrated){
            var manager=Bukkit.getPluginManager().getPlugin("MosaicItems");
            if(manager==null||!manager.isEnabled()){if(feedback)tell(p,Messages.get("bridge.no-manager"));return false;}
            if(feedback)tell(p,Messages.get("bridge.send"));
            return Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"mosaicitems pack "+p.getName());
        }
        if(!valid){if(feedback)tell(p,Messages.get("chests.url"));return false;}
        if(artifact==null){if(feedback)tell(p,Messages.get("chests.no-textures"));return false;}
        int protocol=versions.protocol(p,true);if(protocol!=769){if(feedback)tell(p,Messages.get("chests.client",protocol));return false;}
        Runnable add=()->{if(!p.isOnline())return;p.addResourcePack(PACK,base+"/packs/"+artifact.fileName(),artifact.sha1(),Messages.get("pack.prompt"),getConfig().getBoolean("pack.required"));lastSent.put(p.getUniqueId(),System.currentTimeMillis());if(feedback)tell(p,Messages.get("chests.sent"));};
        if(replace)refresh.request(p.getUniqueId(),()->p.removeResourcePack(PACK),p::isOnline,add,r->Bukkit.getScheduler().runTaskLater(this,r,2));else{refresh.cancel(p.getUniqueId());add.run();}return true;
    }
    @EventHandler public void join(PlayerJoinEvent e){if(!integrated&&getConfig().getBoolean("pack.send-on-join"))Bukkit.getScheduler().runTaskLater(this,()->send(e.getPlayer(),false,false),Math.max(1,Math.min(1200,getConfig().getLong("pack.delay-ticks"))));}
    @EventHandler public void quit(PlayerQuitEvent e){refresh.cancel(e.getPlayer().getUniqueId());lastSent.remove(e.getPlayer().getUniqueId());pendingReapply.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void status(PlayerResourcePackStatusEvent e) {
        if(integrated)return;
        String status=e.getStatus().name();
        if(PACK.equals(e.getID())){if(Set.of("DECLINED","FAILED_DOWNLOAD","INVALID_URL","FAILED_RELOAD").contains(status))tell(e.getPlayer(),Messages.get("chests.failed",status));return;}
        if(!getConfig().getBoolean("pack.reapply-after-other-pack")||!status.equals("SUCCESSFULLY_LOADED")||!pendingReapply.add(e.getPlayer().getUniqueId()))return;
        UUID id=e.getPlayer().getUniqueId();long cooldown=Math.max(20,Math.min(1200,getConfig().getLong("pack.cooldown-ticks")));
        long elapsed=Math.max(0,System.currentTimeMillis()-lastSent.getOrDefault(id,0L));long wait=Math.max(getConfig().getLong("pack.reapply-delay-ticks"),cooldown-(elapsed/50));
        Bukkit.getScheduler().runTaskLater(this,()->{pendingReapply.remove(id);Player p=Bukkit.getPlayer(id);if(p!=null)send(p,false,true);},Math.max(2,Math.min(1200,wait)));
    }

    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if(!sender.hasPermission("mosaicchests.admin")){tell(sender,Messages.get("lucky.no-permission"));return true;}
        String sub=args.length==0?"help":args[0].toLowerCase(Locale.ROOT);
        if(sub.equals("help")){tell(sender,Messages.get("case.help"));return true;}
        if(crates!=null&&crates.command(sender,args))return true;
        if(Set.of("texturepack","reload").contains(sub)){rebuild(sender,sub.equals("texturepack"),false);return true;}
        if(sub.equals("pack")) {
            if(args.length==1&&sender instanceof Player p)send(p,true,true);
            else if(args.length==2&&args[1].equalsIgnoreCase("all"))Bukkit.getOnlinePlayers().forEach(p->send(p,true,true));
            else if(args.length==2){Player p=Bukkit.getPlayerExact(args[1]);if(p==null)tell(sender,Messages.get("chests.unknown-player"));else send(p,true,true);}
            else tell(sender,Messages.get("chests.console-pack"));return true;
        }
        try{
            switch(sub){
                case "setlocation","place" -> {
                    if(args.length!=2||!(sender instanceof Player p))throw new IllegalArgumentException(Messages.get("case.usage-setlocation"));
                    decorations.setLocation(p,crates.files.read(CrateFiles.name(args[1].toLowerCase(Locale.ROOT))));
                }
                case "removelocation","remove" -> {
                    if(args.length>2)throw new IllegalArgumentException(Messages.get("case.usage-removelocation"));
                    decorations.removeLocation(sender,args.length==2?args[1]:null);
                }
                case "locations","info" -> decorations.listLocations(sender,args.length>=2?args[1].toLowerCase(Locale.ROOT):null);
                default -> tell(sender,Messages.get("case.usage"));
            }
        }catch(Exception e){tell(sender,Messages.get("lucky.error",Objects.toString(e.getMessage(),e.getClass().getSimpleName())));}
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender,Command cmd,String alias,String[] args) {
        if(!sender.hasPermission("mosaicchests.admin"))return List.of();List<String> options=new ArrayList<>();
        String sub=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        if(args.length==1)options.addAll(List.of("help","list","locations","setlocation","removelocation","give","giveall","edit","preview","create","delete","enable","disable","reload","texturepack","pack"));
        else if(args.length==2&&Set.of("give","givekey").contains(sub))Bukkit.getOnlinePlayers().forEach(p->options.add(p.getName()));
        else if(args.length==2&&Set.of("setlocation","place","giveall","givekeyall","edit","editdrop","preview","delete","locations","info").contains(sub)&&crates!=null)options.addAll(crates.names());
        else if(args.length==2&&Set.of("enable","disable").contains(sub)&&crates!=null){options.add("*");options.addAll(crates.names());}
        else if(args.length==3&&Set.of("give","givekey").contains(sub)&&crates!=null)options.addAll(crates.names());
        else if(args.length==3&&sub.equals("create"))options.addAll(looks());
        else if(args.length==2&&sub.equals("pack")){options.add("all");Bukkit.getOnlinePlayers().forEach(p->options.add(p.getName()));}
        String prefix=args.length==0?"":args[args.length-1].toLowerCase(Locale.ROOT);return options.stream().filter(v->v.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }

    static void tell(CommandSender target,String message){target.sendMessage(chat(Messages.get("prefix")+message));}
    static net.kyori.adventure.text.Component chat(String text){return Tekst.render(text,Wyglad.u().domyslna(),Map.of());}
}
