package pl.mosaicchests;

import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.function.Function;
import java.nio.charset.StandardCharsets;

/** One-time requested visual preset, including center correction for already placed gold decorations. */
final class VisualUpgrade {
    static final String MARKER=".visual-v012-applied";
    static final List<String> ASSETS=List.of(
        "assets/mosaicchests/models/item/lucky_body.json","assets/mosaicchests/models/item/lucky_lid.json","assets/mosaicchests/models/item/lucky_core.json",
        "assets/mosaicchests/textures/block/lucky_side.png","assets/mosaicchests/textures/block/lucky_top.png","assets/mosaicchests/textures/block/lucky_inside.png","assets/mosaicchests/textures/block/lucky_core.png");
    static Path apply(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(MARKER);check(data,marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS))return null;
        var loaded=MosaicChests.load(data);var old=loaded.content().definitions().get("mosaicchests:gold");
        // Do not recreate a deliberately deleted gold definition.
        if(old==null){SafeFiles.atomicWrite(marker,"0.1.2: no gold definition\n");return null;}
        var y=ContentPacks.readYaml(data.resolve("chests.yml"));
        y.set("chests.gold.scale",1.5);y.set("chests.gold.hover",0.25);
        y.set("chests.gold.lid-lift",1.0/3);y.set("chests.gold.core-lift",0.10);
        y.set("chests.gold.bob-height",0);
        Map<String,byte[]> next=new LinkedHashMap<>();next.put("chests.yml",y.saveToString().getBytes(StandardCharsets.UTF_8));
        for(String name:ASSETS)try(var in=Objects.requireNonNull(resource.apply(name),name)){next.put(name,in.readAllBytes());}
        Path storeFile=data.resolve("decorations.json");
        if(Files.exists(storeFile,LinkOption.NOFOLLOW_LINKS)) {
            var store=LuckyStore.read(storeFile);var entries=new HashMap<UUID,LuckyStore.Entry>();
            double delta=1.0-(old.scale()/2+old.hover());
            for(var e:store.entries().values())entries.put(e.id(),e.definition().equals("mosaicchests:gold")?
                new LuckyStore.Entry(e.id(),e.world(),e.definition(),e.x(),e.y()+delta,e.z(),e.yaw()):e);
            // Serialize in a temporary separate file before touching any user file.
            Path tmp=Files.createTempFile(data,".visual-store-",".json");
            try{new LuckyStore(entries).save(tmp);next.put("decorations.json",Files.readAllBytes(tmp));}finally{Files.deleteIfExists(tmp);}
        }
        Map<String,byte[]> previous=new LinkedHashMap<>();
        for(String name:next.keySet()) {
            Path p=data.resolve(name);check(data,p);
            if(Files.exists(p,LinkOption.NOFOLLOW_LINKS)){
                if(!Files.isRegularFile(p)||Files.size(p)>32L*1024*1024)throw new IOException("Invalid visual upgrade file: "+p);
                previous.put(name,Files.readAllBytes(p));
            }
        }
        Path backup=Files.createTempDirectory(data,"backup-visual-0.1.2-");
        for(var row:previous.entrySet()){Path p=backup.resolve(row.getKey());Files.createDirectories(p.getParent());Files.write(p,row.getValue());}
        Files.writeString(backup.resolve("README.txt"),"Before MosaicChests 0.1.2 visual preset. Original files are preserved here. To restore: stop server, restore these files and use the previous JAR. Do not restore only decorations.json without its matching chests.yml.\n");
        List<String> written=new ArrayList<>();
        try {
            for(var row:next.entrySet()){written.add(row.getKey());write(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.1.2\nbackup="+backup.getFileName()+"\n");
        }catch(Exception failure){
            for(String name:written)try{if(previous.containsKey(name))write(data.resolve(name),previous.get(name));else Files.deleteIfExists(data.resolve(name));}catch(Exception rollback){failure.addSuppressed(rollback);}
            throw failure;
        }
        return backup;
    }
    /** Further detailing is independent of 0.1.2 placement migration and never moves saved positions. */
    static Path details(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(".visual-v013-applied");check(data,marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS))return null;
        Map<String,byte[]> next=new LinkedHashMap<>(),previous=new LinkedHashMap<>();
        for(String part:List.of("body","lid")) {
            String name="assets/mosaicchests/models/item/lucky_"+part+".json";
            Path file=data.resolve(name);check(data,file);
            if(Files.exists(file,LinkOption.NOFOLLOW_LINKS)) {
                if(!Files.isRegularFile(file)||Files.size(file)>32L*1024*1024)throw new IOException("Invalid detail upgrade file: "+file);
                previous.put(name,Files.readAllBytes(file));
            }
            try(var in=Objects.requireNonNull(resource.apply(name),name)){next.put(name,in.readAllBytes());}
        }
        Path backup=Files.createTempDirectory(data,"backup-details-0.1.3-");
        for(var row:previous.entrySet()){Path file=backup.resolve(row.getKey());Files.createDirectories(file.getParent());Files.write(file,row.getValue());}
        List<String> written=new ArrayList<>();
        try {
            for(var row:next.entrySet()){written.add(row.getKey());write(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.1.3\nbackup="+backup.getFileName()+"\n");
        }catch(Exception e){for(String name:written)try{if(previous.containsKey(name))write(data.resolve(name),previous.get(name));else Files.deleteIfExists(data.resolve(name));}catch(Exception rollback){e.addSuppressed(rollback);}throw e;}
        return backup;
    }
    static Path cinematic(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(".visual-v021-applied");check(data,marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS))return null;
        Map<String,byte[]> next=new LinkedHashMap<>(),previous=new LinkedHashMap<>();
        for(String fileName:List.of("epicka_body","legendarna_body","mityczna_body","lucky_core","epicka_core","legendarna_core","mityczna_core")) {
            String name="assets/mosaicchests/models/item/"+fileName+".json";
            Path file=data.resolve(name);check(data,file);
            if(Files.exists(file,LinkOption.NOFOLLOW_LINKS)) {
                if(!Files.isRegularFile(file)||Files.size(file)>32L*1024*1024)throw new IOException("Invalid detail upgrade file: "+file);
                previous.put(name,Files.readAllBytes(file));
            }
            try(var in=Objects.requireNonNull(resource.apply(name),name)){next.put(name,in.readAllBytes());}
        }
        Path backup=Files.createTempDirectory(data,"backup-details-0.2.1-");
        for(var row:previous.entrySet()){Path file=backup.resolve(row.getKey());Files.createDirectories(file.getParent());Files.write(file,row.getValue());}
        List<String> written=new ArrayList<>();
        try {
            for(var row:next.entrySet()){written.add(row.getKey());write(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.2.1\nbackup="+backup.getFileName()+"\n");
        }catch(Exception e){for(String name:written)try{if(previous.containsKey(name))write(data.resolve(name),previous.get(name));else Files.deleteIfExists(data.resolve(name));}catch(Exception rollback){e.addSuppressed(rollback);}throw e;}
        return backup;
    }
    static final String SKULL_MARKER=".visual-v040-skull-applied";
    static final String SKULL_MODEL="assets/mosaicchests/models/item/inferno_skull.json";
    /** Only the requested mythic skull is replaced. All other existing model files stay untouched. */
    static Path skull(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(SKULL_MARKER),file=data.resolve(SKULL_MODEL);check(data,marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid skull upgrade marker: "+marker);
            return null;
        }
        check(data,file);byte[] next;
        try(var in=Objects.requireNonNull(resource.apply(SKULL_MODEL),SKULL_MODEL)){next=in.readAllBytes();}
        byte[] previous=null;
        if(Files.exists(file,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(file)||Files.size(file)>32L*1024*1024)throw new IOException("Invalid skull upgrade file: "+file);
            previous=Files.readAllBytes(file);
        }
        if(Arrays.equals(previous,next)){SafeFiles.atomicWrite(marker,"0.4.0: current skull already installed\n");return null;}
        Path backup=Files.createTempDirectory(data,"backup-skull-0.4.0-");
        if(previous!=null){Path saved=backup.resolve(SKULL_MODEL);Files.createDirectories(saved.getParent());Files.write(saved,previous);}
        Files.writeString(backup.resolve("README.txt"),"Original skull model before MosaicChests 0.4.0. Stop the server before restoring it. New texture files use separate names. Other chest geometry, configs, placements, drops and keys were not changed.\n");
        try{
            write(file,next);SafeFiles.atomicWrite(marker,"0.4.0\nbackup="+backup.getFileName()+"\n");
        }catch(Exception error){
            try{if(previous==null)Files.deleteIfExists(file);else write(file,previous);}catch(Exception rollback){error.addSuppressed(rollback);}throw error;
        }
        return backup;
    }
    private static void check(Path data,Path file)throws IOException {
        for(Path p=file;p!=null&&p.startsWith(data);p=p.getParent())if(Files.isSymbolicLink(p))throw new IOException("Symlink in visual upgrade: "+p);
    }
    private static void write(Path file,byte[] bytes)throws IOException {
        Files.createDirectories(file.getParent());Path tmp=Files.createTempFile(file.getParent(),".visual-",".tmp");
        try{Files.write(tmp,bytes);try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
}
