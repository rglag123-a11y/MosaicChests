package pl.mosaicchests;

import com.google.gson.*;
import java.nio.file.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;

/** Namespaced item_model pack. Never overrides vanilla items, CMD dispatchers or font/default.json. */
final class PackBuilder {
    record Artifact(Path file,byte[] sha1){Artifact{sha1=sha1.clone();}@Override public byte[] sha1(){return sha1.clone();}String fileName(){return file.getFileName().toString();}}
    Artifact build(Path assets,Path output,Map<String,PackItem> items)throws Exception {
        TreeMap<String,byte[]> files=new TreeMap<>();long total=0;int count=0;
        if(Files.isSymbolicLink(assets)||!Files.isDirectory(assets))throw new IOException(Messages.get("chests.invalid-assets",assets));
        try(var walk=Files.walk(assets)) {for(Path p:walk.sorted().toList()) {
            if(Files.isSymbolicLink(p))throw new IOException(Messages.get("chests.invalid-assets",p));
            if(!Files.isRegularFile(p))continue;
            String path=assets.relativize(p).toString().replace('\\','/');
            // Keep this plugin's assets isolated from MosaicItems and all vanilla namespaces.
            if(!path.matches("mosaicchests/(models|textures)/[a-z0-9_/-]+\\.(json|png|png\\.mcmeta)")||++count>10000||(total+=Files.size(p))>32L*1024*1024)throw new IOException(Messages.get("chests.invalid-assets",path));
            byte[] bytes=Files.readAllBytes(p);
            if(bytes.length>32*1024*1024)throw new IOException(Messages.get("chests.invalid-assets",path));
            if(path.endsWith(".json")||path.endsWith(".mcmeta"))if(!JsonParser.parseString(new String(bytes,java.nio.charset.StandardCharsets.UTF_8)).isJsonObject())throw new IOException(Messages.get("chests.invalid-assets",path));
            if(path.endsWith(".png"))try(var in=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers=ImageIO.getImageReaders(in);if(!readers.hasNext())throw new IOException(Messages.get("chests.invalid-assets",path));var r=readers.next();
                try{r.setInput(in);if(!r.getFormatName().equalsIgnoreCase("png")||r.getWidth(0)>4096||r.getHeight(0)>4096||(long)r.getWidth(0)*r.getHeight(0)>4_194_304)throw new IOException(Messages.get("chests.invalid-assets",path));}finally{r.dispose();}
            }
            files.put("assets/"+path,bytes);
        }}
        for(var row:files.entrySet())if(row.getKey().contains("/models/")&&row.getKey().endsWith(".json")) {
            var j=JsonParser.parseString(new String(row.getValue(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            if(j.has("parent"))reference(files,j.get("parent").getAsString(),"models/",".json");
            if(j.has("textures"))for(var texture:j.getAsJsonObject("textures").entrySet()) {
                String value=texture.getValue().getAsString();if(!value.startsWith("#"))reference(files,value,"textures/",".png");
            }
            Set<String> seen=new HashSet<>();String current=row.getKey();
            while(files.containsKey(current)) {
                if(!seen.add(current))throw new IOException(Messages.get("chests.invalid-assets",current));
                var model=JsonParser.parseString(new String(files.get(current),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                if(!model.has("parent"))break;String parent=model.get("parent").getAsString();if(!parent.startsWith("mosaicchests:"))break;current="assets/"+parent.replace(":","/models/")+".json";
            }
        }
        for(PackItem item:items.values()) {
            String[] model=item.model().split(":",2);if(!files.containsKey("assets/"+model[0]+"/models/"+model[1]+".json"))throw new IOException(Messages.get("chests.invalid-assets",item.model()));
            String[] id=item.id().split(":",2);if(!id[0].equals("mosaicchests"))throw new IOException(Messages.get("chests.invalid-assets",item.id()));
            files.put("assets/mosaicchests/items/"+id[1]+".json",Json.write(Map.of("model",Map.of("type","minecraft:model","model",item.model()))).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        files.put("pack.mcmeta",Json.write(Map.of("pack",Map.of("pack_format",46,"description",Messages.get("chests.pack-description")))).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var bytes=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(bytes)){for(var row:files.entrySet()){var e=new ZipEntry(row.getKey());e.setTime(0);zip.putNextEntry(e);zip.write(row.getValue());zip.closeEntry();}}
        byte[] data=bytes.toByteArray(),sha=MessageDigest.getInstance("SHA-1").digest(data);Files.createDirectories(output);Path file=output.resolve("mosaicchests-"+HexFormat.of().formatHex(sha)+".zip");
        if(!Files.exists(file)){Path tmp=Files.createTempFile(output,"chests-",".tmp");try{Files.write(tmp,data);Files.move(tmp,file);}finally{Files.deleteIfExists(tmp);}}
        return new Artifact(file,sha);
    }
    private static void reference(Map<String,byte[]> files,String ref,String folder,String extension)throws IOException {
        if(!ref.contains(":"))ref="minecraft:"+ref;
        if(!ref.startsWith("minecraft:")&&!files.containsKey("assets/"+ref.replace(":","/"+folder)+extension))throw new IOException(Messages.get("chests.invalid-assets",ref));
    }
}
