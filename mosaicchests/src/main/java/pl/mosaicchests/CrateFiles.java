package pl.mosaicchests;

import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class CrateFiles {
    record Drop(String id,double weight,String item) {}

    record Config(String name,UUID placement,String category,boolean enabled,String title,String keyMaterial,String keyModel,String keyName,List<String> keyLore,List<Drop> drops,String revision,Map<String,String> messages,int rows,List<String> hologram) {
        Config {keyLore=List.copyOf(keyLore);drops=List.copyOf(drops);messages=Map.copyOf(messages);hologram=hologram==null?null:List.copyOf(hologram);}
        double total(){return drops.stream().mapToDouble(Drop::weight).sum();}
        Config at(UUID location){return new Config(name,location,category,enabled,title,keyMaterial,keyModel,keyName,keyLore,drops,revision,messages,rows,hologram);}
    }

    static final List<String> DEFAULTS=List.of("epicka","legendarna","mityczna");
    static final String DEFAULT_KEY_NAME="&dKlucz &f{name}";
    static final Map<String,String> DEFAULT_KEY_MODELS=Map.of("epicka","klucz_epicki","legendarna","klucz_legendarny","mityczna","klucz_mityczny");
    private final Path data,dir;
    private Map<String,Config> names=Map.of();
    private Map<UUID,String> locations=Map.of(),legacy=Map.of();
    CrateFiles(Path data)throws Exception {
        this.data=data;dir=Layout.skrzynie(data);safe(dir);Files.createDirectories(dir);legacy=readLegacy(Layout.stareKlucze(data));reload();
    }
    static String name(String s){if(s==null||!s.matches("[a-z0-9][a-z0-9_-]{0,39}"))throw new IllegalArgumentException(Messages.get("crates.invalid-name"));return s;}
    static void safe(Path p)throws IOException{for(Path a=p;a!=null;a=a.getParent())if(Files.isSymbolicLink(a))throw new IOException(Messages.get("crates.unsafe",p));}
    Path path(String name){return dir.resolve(name(name)+".yml");}
    Collection<Config> all(){return names.values();}
    boolean exists(String name){return names.containsKey(name);}
    Config byName(String name){return name==null?null:names.get(name);}

    Config find(UUID location){if(location==null)return null;String n=locations.get(location);var c=n==null?null:names.get(n);return c==null?null:c.at(location);}
    String crateAt(UUID location){return location==null?null:locations.get(location);}

    String legacyCrate(UUID oldPlacement){return oldPlacement==null?null:legacy.get(oldPlacement);}
    void bind(Map<UUID,String> next){locations=Map.copyOf(next);}
    List<UUID> locationsOf(String name){return locations.entrySet().stream().filter(e->e.getValue().equals(name)).map(Map.Entry::getKey).sorted().toList();}
    void reload()throws Exception {
        safe(dir);Map<String,Config> next=new TreeMap<>();
        try(var list=Files.list(dir)){for(Path file:list.sorted().toList()){
            safe(file);if(!file.getFileName().toString().endsWith(".yml"))continue;
            String n=file.getFileName().toString().replaceFirst("\\.yml$","");Config c=read(n);
            if(next.put(n,c)!=null||next.size()>1000)throw new IOException(Messages.get("crates.duplicate"));
        }}names=Map.copyOf(next);
    }
    Config read(String name)throws Exception {Path p=path(name);safe(p);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new IllegalArgumentException(Messages.get("case.unknown",name));return parse(name,ContentPacks.readYaml(p),hash(p));}
    static Config parse(String filename,YamlConfiguration y,String revision)throws Exception {
        name(filename);
        String category;try{category=name(y.getString("wyglad",filename));}catch(IllegalArgumentException e){throw new IOException(Messages.get("crates.invalid-file",filename));}
        if(y.contains("enabled")&&!y.isBoolean("enabled"))throw new IOException(Messages.get("crates.invalid-file",filename));
        String material=y.getString("key.material","TRIPWIRE_HOOK"),keyName=y.getString("key.name",DEFAULT_KEY_NAME);
        String keyModel=y.getString("key.model",DEFAULT_KEY_MODELS.getOrDefault(category,"")).trim();
        if(!keyModel.isEmpty()&&!keyModel.matches("([a-z0-9_]+:)?[a-z0-9_]+"))throw new IOException(Messages.get("crates.invalid-file",filename));
        var root=y.getConfigurationSection("drops");if(y.contains("drops")&&root==null)throw new IOException(Messages.get("crates.invalid-file",filename));List<Drop> drops=new ArrayList<>();
        if(root!=null)for(String key:root.getKeys(false)){
            if(!key.matches("slot_(0[1-9]|[1-3][0-9]|4[0-5])")||!root.isConfigurationSection(key)||!(root.get(key+".weight") instanceof Number))throw new IOException(Messages.get("crates.invalid-drop",key));
            double weight=root.getDouble(key+".weight");String encoded=root.getString(key+".item","");
            if(!Double.isFinite(weight)||weight<0||weight>1e9||encoded.length()>43692)throw new IOException(Messages.get("crates.invalid-drop",key));
            byte[] bytes=Base64.getDecoder().decode(encoded);if(bytes.length==0||bytes.length>32768)throw new IOException(Messages.get("crates.invalid-drop",key));
            drops.add(new Drop(key,weight,encoded));
        }
        if(drops.size()>45)throw new IOException(Messages.get("crates.limit"));
        drops.sort(Comparator.comparing(Drop::id));
        Map<String,String> messages=new HashMap<>();var texts=y.getConfigurationSection("wiadomosci");
        if(texts!=null)for(String key:texts.getKeys(true)){if(texts.isString(key))messages.put(key,texts.getString(key));else if(texts.isList(key))messages.put(key,String.join("\n",texts.getStringList(key)));}

        int rows=0;if(y.contains("rzedy")){if(!y.isInt("rzedy")||y.getInt("rzedy")<2||y.getInt("rzedy")>6)throw new IOException(Messages.get("case.invalid-rows",filename));rows=y.getInt("rzedy");}

        List<String> hologram=y.isList("hologram")?y.getStringList("hologram"):null;
        return new Config(filename,null,category,y.getBoolean("enabled",true),y.getString("display-name",filename),material,keyModel,keyName,y.getStringList("key.lore"),drops,revision,messages,rows,hologram);
    }

    static YamlConfiguration template(String name,String category)throws Exception {
        name(name);name(category);var y=new YamlConfiguration();
        try(var in=CrateFiles.class.getResourceAsStream("/categories/"+category+".yml")){if(in!=null)y.load(new InputStreamReader(in,StandardCharsets.UTF_8));}
        var out=new YamlConfiguration();out.set("wyglad",category);out.set("enabled",y.getBoolean("enabled",true));
        out.set("display-name",y.getString("display-name",Character.toUpperCase(name.charAt(0))+name.substring(1)));
        out.set("key.material",y.getString("key.material","TRIPWIRE_HOOK"));if(y.isString("key.model"))out.set("key.model",y.getString("key.model"));out.set("key.name",y.getString("key.name",DEFAULT_KEY_NAME));
        if(y.isList("key.lore"))out.set("key.lore",y.getStringList("key.lore"));
        out.createSection("drops");return out;
    }
    Config create(String n,String category)throws Exception {
        name(n);name(category);Path p=path(n);safe(p);
        if(names.containsKey(n)||Files.exists(p,LinkOption.NOFOLLOW_LINKS))throw new IOException(Messages.get("case.exists",n));
        var y=template(n,category);parse(n,y,"");SafeFiles.atomicWrite(p,y.saveToString());
        try{reload();return names.get(n);}catch(Exception ex){Files.deleteIfExists(p);throw ex;}
    }

    void delete(String n)throws Exception {
        Path p=path(n);safe(p);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new IllegalArgumentException(Messages.get("case.unknown",n));
        Path target=Layout.backup(data).resolve("usuniete").resolve(n+"-"+System.currentTimeMillis()+".yml");Layout.move(p,target);reload();
    }
    Config setEnabled(String n,boolean on)throws Exception {
        Path p=path(n);safe(p);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new IllegalArgumentException(Messages.get("case.unknown",n));
        var y=ContentPacks.readYaml(p);y.set("enabled",on);parse(n,y,"");SafeFiles.atomicWrite(p,y.saveToString());reload();return names.get(n);
    }
    Config saveDrops(Config original,Map<Integer,String> items)throws Exception {
        if(items.size()>45)throw new IOException(Messages.get("crates.limit"));
        Path p=path(original.name());safe(p);if(!hash(p).equals(original.revision()))throw new IOException(Messages.get("crates.changed"));
        var y=ContentPacks.readYaml(p);Map<String,Drop> before=new HashMap<>();original.drops().forEach(d->before.put(d.id(),d));y.set("drops",null);y.createSection("drops");
        for(var row:new TreeMap<>(items).entrySet()){
            if(row.getKey()<0||row.getKey()>=45)throw new IOException(Messages.get("crates.limit"));
            String id=String.format(Locale.ROOT,"slot_%02d",row.getKey()+1);var old=before.get(id);double weight=old!=null&&old.item().equals(row.getValue())?old.weight():100;
            y.set("drops."+id+".weight",weight);y.set("drops."+id+".item",row.getValue());
        }
        parse(original.name(),y,"");if(!hash(p).equals(original.revision()))throw new IOException(Messages.get("crates.changed"));SafeFiles.atomicWrite(p,y.saveToString());reload();return names.get(original.name()).at(original.placement());
    }
    static String hash(Path file)throws Exception {safe(file);if(Files.size(file)>2*1024*1024)throw new IOException(Messages.get("crates.limit"));return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));}

    private static Map<UUID,String> readLegacy(Path file)throws Exception {
        safe(file);if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))return Map.of();
        var y=ContentPacks.readYaml(file);Map<UUID,String> out=new HashMap<>();
        for(String key:y.getKeys(false)){try{out.put(UUID.fromString(key),name(y.getString(key)));}catch(RuntimeException ignored){}}
        return Map.copyOf(out);
    }
    private static void copy(YamlConfiguration from,YamlConfiguration to,String k){
        var section=from.getConfigurationSection(k);if(section==null){to.set(k,from.get(k));return;}
        to.createSection(k);
        for(String leaf:section.getKeys(true)){String path=k+"."+leaf;if(from.isConfigurationSection(path))to.createSection(path);else to.set(path,from.get(path));}
    }

    static int refreshKeys(Path data)throws Exception {
        Path marker=Layout.dane(data).resolve(".klucze-v2");safe(marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS))return 0;
        Path dir=Layout.skrzynie(data);int changed=0;
        for(String n:DEFAULTS){
            Path p=dir.resolve(n+".yml");safe(p);
            if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))continue;
            var y=ContentPacks.readYaml(p);if(!n.equals(y.getString("wyglad",n)))continue;
            var t=template(n,n);
            Path backup=Layout.backup(data).resolve("klucze").resolve(n+".yml");safe(backup);
            if(!Files.exists(backup,LinkOption.NOFOLLOW_LINKS)){Files.createDirectories(backup.getParent());Files.copy(p,backup);}
            y.set("key.name",t.getString("key.name"));y.set("key.lore",t.getStringList("key.lore"));
            parse(n,y,"");SafeFiles.atomicWrite(p,y.saveToString());changed++;
        }
        SafeFiles.atomicWrite(marker,"1\n");return changed;
    }
    static int firstRun(Path data)throws Exception {
        Path dir=Layout.skrzynie(data);safe(dir);if(Files.exists(dir,LinkOption.NOFOLLOW_LINKS))return -1;
        Path old=Layout.stareSkrzynie(data);safe(old);Map<String,List<Path>> groups=new TreeMap<>();Map<String,String> keys=new TreeMap<>();
        if(Files.isDirectory(old,LinkOption.NOFOLLOW_LINKS))try(var list=Files.list(old)){for(Path file:list.sorted().toList()){
            if(!file.getFileName().toString().endsWith(".yml")||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))continue;
            var y=ContentPacks.readYaml(file);String category=y.getString("category","");if(!category.matches("[a-z0-9][a-z0-9_-]{0,39}"))continue;
            groups.computeIfAbsent(category,k->new ArrayList<>()).add(file);
            try{keys.put(UUID.fromString(Objects.requireNonNull(y.getString("placement"))).toString(),category);}catch(RuntimeException ignored){}
        }}
        Files.createDirectories(dir);int created=0;
        for(var g:groups.entrySet()){
            String category=g.getKey();Path primary=g.getValue().stream().filter(f->f.getFileName().toString().equals(category+".yml")).findFirst().orElse(g.getValue().getFirst());
            var y=ContentPacks.readYaml(primary);var out=new YamlConfiguration();out.set("wyglad",category);
            for(String k:List.of("enabled","display-name","key","rzedy","hologram","wiadomosci","drops"))if(y.contains(k))copy(y,out,k);
            for(String k:y.getKeys(false))if(!out.contains(k)&&!Set.of("format","name","placement","category","wyglad-wersja").contains(k))copy(y,out,k);
            if(!out.contains("drops"))out.createSection("drops");
            parse(category,out,"");SafeFiles.atomicWrite(dir.resolve(category+".yml"),out.saveToString());created++;
        }
        for(String n:DEFAULTS){Path p=dir.resolve(n+".yml");if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS)){SafeFiles.atomicWrite(p,template(n,n).saveToString());created++;}}
        if(!keys.isEmpty()){
            var y=new YamlConfiguration();keys.forEach(y::set);
            Files.createDirectories(Layout.dane(data));SafeFiles.atomicWrite(Layout.stareKlucze(data),y.saveToString());
        }
        return created;
    }
}
