package pl.mosaicchests;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import java.util.function.Function;

/** Approved compact mythic, native small rods and adjusted rim. Keys/drops remain untouched. */
final class MythicUpgrade {
    static final String MARKER=".mythic-v052-applied";
    static final List<String> MODELS=List.of("assets/mosaicchests/models/item/mityczna_body.json","assets/mosaicchests/models/item/mityczna_lid.json","assets/mosaicchests/models/item/demon_lip.json");
    static Path apply(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(MARKER);CrateFiles.safe(marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid mythic upgrade marker: "+marker);
            return null;
        }
        for(String name:List.of("chests.yml","decorations.json",MODELS.get(0),MODELS.get(1),MODELS.get(2)))CrateFiles.safe(data.resolve(name));
        var loaded=MosaicChests.load(data);var config=ContentPacks.readYaml(data.resolve("chests.yml"));
        Map<String,byte[]> next=new LinkedHashMap<>();Map<String,Double> deltas=new HashMap<>();
        var mythic=loaded.content().definitions().get("mosaicchests:mityczna");
        if(mythic!=null&&mythic.body().equals("mosaicchests:mityczna_body")&&mythic.lid().equals("mosaicchests:mityczna_lid")){
            config.set("chests.mityczna.hinge-y",.125);config.set("chests.mityczna.hinge-z",.35625);config.set("chests.mityczna.lid-angle",78);
            if(mythic.scale()>1.41){config.set("chests.mityczna.scale",1.41);deltas.put(mythic.id(),(1.41-mythic.scale())/2);}
        }
        next.put("chests.yml",config.saveToString().getBytes(StandardCharsets.UTF_8));
        for(String name:MODELS)try(var in=Objects.requireNonNull(resource.apply(name),name)){next.put(name,in.readAllBytes());}
        Path store=data.resolve("decorations.json");
        if(!deltas.isEmpty()&&Files.exists(store,LinkOption.NOFOLLOW_LINKS)){
            var before=LuckyStore.read(store);Map<UUID,LuckyStore.Entry> entries=new HashMap<>();boolean moved=false;
            for(var e:before.entries().values()){
                double delta=deltas.getOrDefault(e.definition(),0.);
                if(delta==0)entries.put(e.id(),e);
                else{entries.put(e.id(),new LuckyStore.Entry(e.id(),e.world(),e.definition(),e.x(),e.y()+delta,e.z(),e.yaw()));moved=true;}
            }
            if(moved){var updated=new LuckyStore(entries);Path temp=Files.createTempFile(data,".shrink-v052-",".json");try{updated.save(temp);next.put("decorations.json",Files.readAllBytes(temp));}finally{Files.deleteIfExists(temp);}}
        }
        Map<String,byte[]> old=new LinkedHashMap<>();
        for(String name:next.keySet()){
            Path p=data.resolve(name);
            if(Files.exists(p,LinkOption.NOFOLLOW_LINKS)){
                if(!Files.isRegularFile(p)||Files.size(p)>32L*1024*1024)throw new IOException("Invalid mythic upgrade file: "+p);
                old.put(name,Files.readAllBytes(p));
            }
        }
        Path backup=Files.createTempDirectory(data,"backup-mythic-0.5.2-");
        for(var row:old.entrySet()){Path p=backup.resolve(row.getKey());Files.createDirectories(p.getParent());Files.write(p,row.getValue());}
        Files.writeString(backup.resolve("README.txt"),"Before approved compact mythic redesign and scale reduction to 1.41. Originals include custom edits. To roll back, stop the server, restore chests.yml and decorations.json together plus the saved mythic models, then restore the matching old JAR/pack. Keys and crate drop files are not touched.\n");
        List<String> written=new ArrayList<>();
        try{
            for(var row:next.entrySet()){written.add(row.getKey());write(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.5.2\nbackup="+backup.getFileName()+"\n");
        }catch(Exception error){
            for(String name:written)try{if(old.containsKey(name))write(data.resolve(name),old.get(name));else Files.deleteIfExists(data.resolve(name));}catch(Exception rollback){error.addSuppressed(rollback);}throw error;
        }
        return backup;
    }
    private static void write(Path target,byte[] bytes)throws IOException{
        Files.createDirectories(target.getParent());Path temp=Files.createTempFile(target.getParent(),".mythic-",".tmp");
        try{Files.write(temp,bytes);try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
}
