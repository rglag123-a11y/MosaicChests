package pl.mosaicchests;

import java.nio.file.*;
import java.util.*;

/** Reverses only the automatic 0.4.1 preset, using the saved pre-upgrade scales. */
final class SizeRevert {
    static final String MARKER=".size-v042-restored";
    static Path apply(Path data)throws Exception {
        Path marker=data.resolve(MARKER),previousMarker=data.resolve(SizeUpgrade.MARKER);
        CrateFiles.safe(marker);CrateFiles.safe(previousMarker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException("Invalid size restoration marker: "+marker);
            return null;
        }
        if(!Files.exists(previousMarker,LinkOption.NOFOLLOW_LINKS)){
            SafeFiles.atomicWrite(marker,"0.4.2: no previous automatic enlargement\n");return null;
        }
        if(!Files.isRegularFile(previousMarker,LinkOption.NOFOLLOW_LINKS)||Files.size(previousMarker)>4096)throw new java.io.IOException("Invalid size upgrade marker: "+previousMarker);
        String backupName=Files.readString(previousMarker).lines().filter(s->s.startsWith("backup=")).map(s->s.substring(7)).findFirst().orElse("");
        if(backupName.isEmpty()){
            SafeFiles.atomicWrite(marker,"0.4.2: 0.4.1 made no size changes\n");return null;
        }
        if(!backupName.matches("backup-size-0\\.4\\.1-[a-zA-Z0-9_-]+"))throw new java.io.IOException("Invalid size backup name");
        Path originalConfig=data.resolve(backupName).resolve("chests.yml");CrateFiles.safe(originalConfig);
        if(!Files.isRegularFile(originalConfig,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException(Messages.get("chests.size-backup-missing",originalConfig));
        var original=ContentPacks.readYaml(originalConfig);var current=ContentPacks.readYaml(data.resolve("chests.yml"));
        var loaded=MosaicChests.load(data);Map<String,Double> deltas=new HashMap<>();
        for(String type:SizeUpgrade.TYPES){
            if(!original.isConfigurationSection("chests."+type))continue;
            double old=original.getDouble("chests."+type+".scale",original.getDouble("defaults.scale",1.5));
            if(!Double.isFinite(old)||old<.1||old>3)throw new java.io.IOException("Invalid original size: "+type);
            var definition=loaded.content().definitions().get("mosaicchests:"+type);
            // Do not overwrite later manual changes or originally larger custom sizes.
            if(definition==null||old>=SizeUpgrade.MIN_SCALE||Math.abs(definition.scale()-SizeUpgrade.MIN_SCALE)>1e-9)continue;
            current.set("chests."+type+".scale",old);deltas.put(definition.id(),(old-definition.scale())/2);
        }
        if(deltas.isEmpty()){SafeFiles.atomicWrite(marker,"0.4.2: sizes already restored or manually customized\n");return null;}
        Map<String,String> next=new LinkedHashMap<>();next.put("chests.yml",current.saveToString());Path store=data.resolve("decorations.json");CrateFiles.safe(store);
        if(Files.exists(store,LinkOption.NOFOLLOW_LINKS)){
            var before=LuckyStore.read(store);Map<UUID,LuckyStore.Entry> entries=new HashMap<>();boolean moved=false;
            for(var e:before.entries().values()){
                double delta=deltas.getOrDefault(e.definition(),0.);
                if(delta==0)entries.put(e.id(),e);
                else{entries.put(e.id(),new LuckyStore.Entry(e.id(),e.world(),e.definition(),e.x(),e.y()+delta,e.z(),e.yaw()));moved=true;}
            }
            if(moved){var updated=new LuckyStore(entries);Path tmp=Files.createTempFile(data,".restore-size-",".json");try{updated.save(tmp);next.put("decorations.json",Files.readString(tmp));}finally{Files.deleteIfExists(tmp);}}
        }
        Map<String,String> before=new LinkedHashMap<>();for(String name:next.keySet())before.put(name,Files.readString(data.resolve(name)));
        Path backup=Files.createTempDirectory(data,"backup-size-restore-0.4.2-");
        for(var row:before.entrySet())Files.writeString(backup.resolve(row.getKey()),row.getValue());
        Files.writeString(backup.resolve("README.txt"),"Before reverting the 0.4.1 enlargement. To undo this restoration, stop the server and restore chests.yml and decorations.json together. Drop files and keys were not modified.\n");
        List<String> written=new ArrayList<>();
        try{
            for(var row:next.entrySet()){written.add(row.getKey());SafeFiles.atomicWrite(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.4.2\nbackup="+backup.getFileName()+"\noriginal="+backupName+"\n");
        }catch(Exception error){for(String name:written)try{SafeFiles.atomicWrite(data.resolve(name),before.get(name));}catch(Exception rollback){error.addSuppressed(rollback);}throw error;}
        return backup;
    }
}
