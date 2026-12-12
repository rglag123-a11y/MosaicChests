package pl.mosaicchests;

import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.function.Function;

/** Installs the user's approved epic/legend models and improved straight rods exactly once. */
final class RegalUpgrade {
    static final String MARKER=".regal-v051-applied";
    static final List<String> MODELS=List.of("epicka_body","epicka_lid","legendarna_body","legendarna_lid","demon_rods").stream().map(n->"assets/mosaicchests/models/item/"+n+".json").toList();
    static Path apply(Path data,Function<String,InputStream> resource)throws Exception {
        Path marker=data.resolve(MARKER);CrateFiles.safe(marker);
        if(Files.exists(marker,LinkOption.NOFOLLOW_LINKS)){
            if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid regal upgrade marker: "+marker);
            return null;
        }
        Map<String,byte[]> old=new LinkedHashMap<>(),next=new LinkedHashMap<>();
        for(String name:MODELS){
            Path p=data.resolve(name);CrateFiles.safe(p);
            byte[] bytes;try(var in=Objects.requireNonNull(resource.apply(name),name)){bytes=in.readAllBytes();}
            if(Files.exists(p,LinkOption.NOFOLLOW_LINKS)){
                if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>32L*1024*1024)throw new IOException("Invalid regal upgrade file: "+p);
                byte[] previous=Files.readAllBytes(p);if(Arrays.equals(previous,bytes))continue;old.put(name,previous);
            }
            next.put(name,bytes);
        }
        if(next.isEmpty()){SafeFiles.atomicWrite(marker,"0.5.1\nbackup=none\n");return null;}
        Path backup=Files.createTempDirectory(data,"backup-regal-0.5.1-");
        for(var row:old.entrySet()){Path p=backup.resolve(row.getKey());Files.createDirectories(p.getParent());Files.write(p,row.getValue());}
        Files.writeString(backup.resolve("README.txt"),"Before approved epic/legend/rod redesign. Only saved model files are replaced. Placement coordinates, scales, drops, keys and secrets are not edited. Stop server before restoring models and matching old JAR/pack. New textures use separate v051 names; original textures remain present.\n");
        List<String> written=new ArrayList<>();
        try{
            for(var row:next.entrySet()){written.add(row.getKey());write(data.resolve(row.getKey()),row.getValue());}
            SafeFiles.atomicWrite(marker,"0.5.1\nbackup="+backup.getFileName()+"\n");
        }catch(Exception error){
            for(String name:written)try{if(old.containsKey(name))write(data.resolve(name),old.get(name));else Files.deleteIfExists(data.resolve(name));}catch(Exception rollback){error.addSuppressed(rollback);}throw error;
        }
        return backup;
    }
    private static void write(Path target,byte[] bytes)throws IOException{
        Files.createDirectories(target.getParent());Path temp=Files.createTempFile(target.getParent(),".regal-",".tmp");
        try{Files.write(temp,bytes);try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
}
