package pl.mosaicchests;

import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.security.MessageDigest;

/** A physical placement owns one named YAML file, independently of its visual category. */
final class CrateFiles {
    record Drop(String id,double weight,String item) {}
    record Config(String name,UUID placement,String category,boolean enabled,String title,String keyMaterial,String keyName,List<String> keyLore,List<Drop> drops,String revision) {
        Config {keyLore=List.copyOf(keyLore);drops=List.copyOf(drops);}
        double total(){return drops.stream().mapToDouble(Drop::weight).sum();}
    }
    private final Path data,instances,categories;
    private Map<String,Config> names=Map.of();private Map<UUID,String> ids=Map.of();
    CrateFiles(Path data)throws Exception {
        this.data=data;instances=data.resolve("crates");categories=data.resolve("categories");safe(instances);safe(categories);Files.createDirectories(instances);Files.createDirectories(categories);reload();
    }
    static String name(String s){if(s==null||!s.matches("[a-z0-9][a-z0-9_-]{0,39}"))throw new IllegalArgumentException(Messages.get("crates.invalid-name"));return s;}
    static void safe(Path p)throws IOException{for(Path a=p;a!=null;a=a.getParent())if(Files.isSymbolicLink(a))throw new IOException(Messages.get("crates.unsafe",p));}
    Path path(String name){return instances.resolve(name(name)+".yml");}
    Collection<Config> all(){return names.values();}
    Config find(UUID placement){String n=ids.get(placement);return n==null?null:names.get(n);}
    String autoName(String category){String base=name(category);if(!names.containsKey(base)&&!Files.exists(path(base)))return base;for(int i=2;i<=10000;i++){String candidate=base.substring(0,Math.min(33,base.length()))+"-"+i;if(!names.containsKey(candidate)&&!Files.exists(path(candidate)))return candidate;}throw new IllegalStateException(Messages.get("crates.limit"));}
    void reload()throws Exception {
        safe(instances);Map<String,Config> next=new TreeMap<>();Map<UUID,String> byId=new HashMap<>();
        try(var list=Files.list(instances)){for(Path file:list.sorted().toList()){
            safe(file);if(!file.getFileName().toString().endsWith(".yml"))continue;
            String n=file.getFileName().toString().replaceFirst("\\.yml$","");Config c=read(n);
            if(next.put(n,c)!=null||byId.put(c.placement(),n)!=null||next.size()>1000)throw new IOException(Messages.get("crates.duplicate"));
        }}names=Map.copyOf(next);ids=Map.copyOf(byId);
    }
    Config read(String name)throws Exception {Path p=path(name);safe(p);return parse(name,ContentPacks.readYaml(p),hash(p));}
    static Config parse(String filename,YamlConfiguration y,String revision)throws Exception {
        name(filename);if(!filename.equals(y.getString("name"))||!y.isInt("format")||y.getInt("format")!=1)throw new IOException(Messages.get("crates.invalid-file",filename));
        UUID id=UUID.fromString(Objects.requireNonNull(y.getString("placement")));String category=name(y.getString("category"));
        if(!y.isBoolean("enabled"))throw new IOException(Messages.get("crates.invalid-file",filename));
        String material=y.getString("key.material","TRIPWIRE_HOOK"),keyName=y.getString("key.name","&dKlucz &f{name}");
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
        return new Config(filename,id,category,y.getBoolean("enabled"),y.getString("display-name",filename),material,keyName,y.getStringList("key.lore"),drops,revision);
    }
    Config create(LuckyStore.Entry e,String requested)throws Exception {
        if(find(e.id())!=null)throw new IOException(Messages.get("crates.duplicate"));
        String category=e.definition().substring(e.definition().indexOf(':')+1);name(category);String n=requested==null?autoName(category):name(requested);Path p=path(n);safe(p);
        if(names.containsKey(n)||Files.exists(p,LinkOption.NOFOLLOW_LINKS))throw new IOException(Messages.get("crates.name-used",n));
        Path template=categories.resolve(category+".yml");safe(template);
        var y=Files.exists(template)?ContentPacks.readYaml(template):new YamlConfiguration();
        y.set("format",1);y.set("name",n);y.set("placement",e.id().toString());y.set("category",category);
        if(!y.contains("enabled"))y.set("enabled",true);if(!y.contains("display-name"))y.set("display-name",n);
        if(!y.contains("key.material"))y.set("key.material","TRIPWIRE_HOOK");if(!y.contains("key.name"))y.set("key.name","&dKlucz &f{name}");
        if(!y.contains("drops"))y.createSection("drops");parse(n,y,"");
        // Files are prepared atomically. This method is only called on the server main thread.
        SafeFiles.atomicWrite(p,y.saveToString());
        try{reload();return names.get(n);}catch(Exception ex){Files.deleteIfExists(p);throw ex;}
    }
    void discardCreated(String n)throws Exception{Files.delete(path(n));reload();}
    Config saveDrops(Config original,Map<Integer,String> items)throws Exception {
        if(items.size()>45)throw new IOException(Messages.get("crates.limit"));
        Path p=path(original.name());safe(p);if(!hash(p).equals(original.revision()))throw new IOException(Messages.get("crates.changed"));
        var y=ContentPacks.readYaml(p);Map<String,Drop> before=new HashMap<>();original.drops().forEach(d->before.put(d.id(),d));y.set("drops",null);y.createSection("drops");
        for(var row:new TreeMap<>(items).entrySet()){
            if(row.getKey()<0||row.getKey()>=45)throw new IOException(Messages.get("crates.limit"));
            String id=String.format(Locale.ROOT,"slot_%02d",row.getKey()+1);var old=before.get(id);double weight=old!=null&&old.item().equals(row.getValue())?old.weight():100;
            y.set("drops."+id+".weight",weight);y.set("drops."+id+".item",row.getValue());
        }
        parse(original.name(),y,"");if(!hash(p).equals(original.revision()))throw new IOException(Messages.get("crates.changed"));SafeFiles.atomicWrite(p,y.saveToString());reload();return names.get(original.name());
    }
    static String hash(Path file)throws Exception {safe(file);if(Files.size(file)>2*1024*1024)throw new IOException(Messages.get("crates.limit"));return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));}
}
