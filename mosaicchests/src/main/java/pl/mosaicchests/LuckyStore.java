package pl.mosaicchests;

import com.google.gson.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;

record LuckyStore(Map<UUID,Entry> entries) {
    record Entry(UUID id,UUID world,String definition,double x,double y,double z,double yaw,String crate) {
        Entry {
            Objects.requireNonNull(id);Objects.requireNonNull(world);WorldContent.validId(definition);
            if(crate!=null)CrateFiles.name(crate);
            if(!LuckyContent.finite(x,-30_000_000,30_000_000)||!LuckyContent.finite(y,-2048,2047)||!LuckyContent.finite(z,-30_000_000,30_000_000)||!LuckyContent.finite(yaw,0,360))
                throw new IllegalArgumentException(Messages.get("lucky.invalid-placement"));
        }
        Entry withCrate(String name){return new Entry(id,world,definition,x,y,z,yaw,name);}
        Entry withDefinition(String def){return new Entry(id,world,def,x,y,z,yaw,crate);}
        int chunkX(){return Math.floorDiv((int)Math.floor(x),16);}int chunkZ(){return Math.floorDiv((int)Math.floor(z),16);}
    }
    LuckyStore {entries=Map.copyOf(entries);if(entries.size()>1000)throw new IllegalArgumentException(Messages.get("lucky.store-limit"));for(var row:entries.entrySet())if(!row.getKey().equals(row.getValue().id()))throw new IllegalArgumentException(Messages.get("lucky.invalid-placement"));}
    static LuckyStore empty(){return new LuckyStore(Map.of());}
    LuckyStore put(Entry e){var next=new HashMap<>(entries);next.put(e.id(),e);return new LuckyStore(next);}
    LuckyStore remove(UUID id){var next=new HashMap<>(entries);next.remove(id);return new LuckyStore(next);}
    void validate(LuckyContent content) {
        if(entries.size()>content.settings().maxPlaced())throw new IllegalArgumentException(Messages.get("lucky.lowered-limit",entries.size()));
        for(var e:entries.values())if(!content.definitions().containsKey(e.definition()))throw new IllegalArgumentException(Messages.get("case.look-in-use",e.definition(),e.id()));
    }
    void save(Path file)throws IOException {
        List<Object> list=new ArrayList<>();for(var e:entries.values().stream().sorted(Comparator.comparing(v->v.id().toString())).toList())
        {Map<String,Object> row=new LinkedHashMap<>();row.put("id",e.id().toString());if(e.crate()!=null)row.put("crate",e.crate());row.put("world",e.world().toString());row.put("definition",e.definition());
            row.put("x",e.x());row.put("y",e.y());row.put("z",e.z());row.put("yaw",e.yaw());list.add(row);}
        SafeFiles.atomicWrite(file,Json.write(Map.of("version",1,"decorations",list))+"\n");
    }
    static LuckyStore read(Path file)throws IOException {
        if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS))return empty();
        if(Files.isSymbolicLink(file)||!Files.isRegularFile(file)||Files.size(file)>2*1024*1024)throw new IOException(Messages.get("case.invalid-store"));
        try {
            var root=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if(!root.has("version")||root.get("version").getAsDouble()!=1)throw new IOException(Messages.get("case.invalid-store"));
            var map=new HashMap<UUID,Entry>();for(var value:root.getAsJsonArray("decorations")) {
                var r=value.getAsJsonObject();var e=new Entry(UUID.fromString(r.get("id").getAsString()),UUID.fromString(r.get("world").getAsString()),r.get("definition").getAsString(),r.get("x").getAsDouble(),r.get("y").getAsDouble(),r.get("z").getAsDouble(),r.get("yaw").getAsDouble(),r.has("crate")&&!r.get("crate").isJsonNull()?r.get("crate").getAsString():null);
                if(map.putIfAbsent(e.id(),e)!=null||map.size()>1000)throw new IOException(Messages.get("case.invalid-store"));
            }return new LuckyStore(map);
        }catch(RuntimeException e){throw new IOException(Messages.get("case.invalid-store"),e);}
    }
}
