package pl.mosaicchests;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** One-time size preset for the four original types; preserves each placement's bottom height. */
final class SizeUpgrade {
    static final String MARKER=".size-v041-applied";
    static final double MIN_SCALE=1.8;
    static final List<String> TYPES=List.of("gold","epicka","legendarna","mityczna");
    static Path apply(Path data)throws Exception {
        Path marker=data.resolve(MARKER),config=data.resolve("chests.yml"),store=data.resolve("decorations.json");
        for(Path p:List.of(marker,config,store))CrateFiles.safe(p);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Invalid size upgrade marker: "+marker);
            return null;
        }
        var loaded=MosaicChests.load(data);var y=ContentPacks.readYaml(config);Map<String,Double> deltas=new HashMap<>();
        for(String name:TYPES){
            var definition=loaded.content().definitions().get("mosaicchests:"+name);
            if(definition==null||definition.scale()>=MIN_SCALE)continue;
            y.set("chests."+name+".scale",MIN_SCALE);
            deltas.put(definition.id(),(MIN_SCALE-definition.scale())/2);
        }
        if(deltas.isEmpty()){SafeFiles.atomicWrite(marker,"0.4.1: no undersized original types\n");return null;}
        Map<String,String> next=new LinkedHashMap<>();next.put("chests.yml",y.saveToString());
        if(Files.exists(store,LinkOption.NOFOLLOW_LINKS)){
            var before=LuckyStore.read(store);Map<UUID,LuckyStore.Entry> entries=new HashMap<>();boolean moved=false;
            for(var e:before.entries().values()){
                double delta=deltas.getOrDefault(e.definition(),0.);
                if(delta==0)entries.put(e.id(),e);
                else {entries.put(e.id(),new LuckyStore.Entry(e.id(),e.world(),e.definition(),e.x(),e.y()+delta,e.z(),e.yaw()));moved=true;}
            }
            if(moved){
                // Validate all positions before any user file is changed.
                var updated=new LuckyStore(entries);Path tmp=Files.createTempFile(data,".size-upgrade-",".json");
                try{updated.save(tmp);next.put("decorations.json",Files.readString(tmp));}finally{Files.deleteIfExists(tmp);}
            }
        }
        Map<String,String> previous=new LinkedHashMap<>();
        for(String name:next.keySet())previous.put(name,Files.readString(data.resolve(name),StandardCharsets.UTF_8));
        Path backup=Files.createTempDirectory(data,"backup-size-0.4.1-");
        for(var row:previous.entrySet())Files.writeString(backup.resolve(row.getKey()),row.getValue(),StandardCharsets.UTF_8);
        Files.writeString(backup.resolve("README.txt"),"Before original chest size upgrade to at least 1.8. Stop the server and restore chests.yml AND decorations.json together if rolling back. UUIDs, worlds, X/Z, yaw, drops and keys are not changed. The Y adjustment keeps bottom height constant.\n");
        List<String> written=new ArrayList<>();
        try{
            for(var row:next.entrySet()){written.add(row.getKey());SafeFiles.atomicWrite(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.4.1\nbackup="+backup.getFileName()+"\n");
        }catch(Exception error){
            for(String name:written)try{SafeFiles.atomicWrite(data.resolve(name),previous.get(name));}catch(Exception rollback){error.addSuppressed(rollback);}throw error;
        }
        return backup;
    }
}
