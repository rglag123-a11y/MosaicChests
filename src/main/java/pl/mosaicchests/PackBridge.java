package pl.mosaicchests;

import com.google.gson.*;
import java.nio.file.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** A managed native content package for MosaicItems 0.5+. Never edits its JAR, existing packs, fonts or settings. */
final class PackBridge {
    static final String FOLDER="mosaicchests_bridge";
    private static final String MARKER=".mosaicchests-managed.json";
    Path export(Path zip,Path contents)throws Exception {
        if(Files.isSymbolicLink(contents))throw new IOException(Messages.get("bridge.unsafe",contents));
        Files.createDirectories(contents);Path target=contents.resolve(FOLDER);
        if(Files.exists(target,LinkOption.NOFOLLOW_LINKS))verifyOwned(target);
        Path stage=Files.createTempDirectory(contents,".mosaicchests-export-");Path backup=null;
        try {
            int count=0;long size=0;Map<String,String> hashes=new TreeMap<>();
            try(var in=new ZipInputStream(Files.newInputStream(zip))) {
                ZipEntry e;while((e=in.getNextEntry())!=null) {
                    String name=e.getName();if(++count>10000)throw new IOException(Messages.get("bridge.limit"));
                    if(name.equals("pack.mcmeta")){if(in.readNBytes(4097).length>4096)throw new IOException(Messages.get("bridge.limit"));continue;}
                    if(e.isDirectory()||!name.matches("assets/mosaicchests/(models|textures|items)/[a-z0-9_/-]+\\.(json|png|png\\.mcmeta)")||name.contains("..") )throw new IOException(Messages.get("bridge.unsafe",name));
                    Path file=stage.resolve(name);Files.createDirectories(file.getParent());
                    try(var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)) {
                        byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if((size+=n)>32L*1024*1024)throw new IOException(Messages.get("bridge.limit"));out.write(buffer,0,n);}
                    }
                    hashes.put(name,sha(file));
                }
            }
            if(hashes.keySet().stream().noneMatch(n->n.startsWith("assets/mosaicchests/items/")&&n.endsWith(".json")))throw new IOException(Messages.get("bridge.incomplete"));
            Path meta=stage.resolve("pack.yml");Files.writeString(meta,"namespace: mosaicchests_bridge\nenabled: true\n");hashes.put("pack.yml",sha(meta));
            Files.writeString(stage.resolve(MARKER),Json.write(Map.of("version",1,"files",hashes))+"\n");
            // Recheck immediately before replacing; do not silently overwrite a user's manual edits.
            if(Files.exists(target,LinkOption.NOFOLLOW_LINKS)) {
                verifyOwned(target);backup=contents.resolve(".mosaicchests-old-"+UUID.randomUUID());Files.move(target,backup);
            }
            try{Files.move(stage,target);}catch(Exception e){if(backup!=null){Files.move(backup,target);backup=null;}throw e;}
            if(backup!=null)deleteTree(backup);
            return target;
        }finally{deleteTree(stage);}
    }
    private static void verifyOwned(Path target)throws Exception {
        if(Files.isSymbolicLink(target)||!Files.isDirectory(target,LinkOption.NOFOLLOW_LINKS))throw new IOException(Messages.get("bridge.unsafe",target));
        Path marker=target.resolve(MARKER);
        if(Files.isSymbolicLink(marker)||!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS)||Files.size(marker)>2*1024*1024)throw new IOException(Messages.get("bridge.foreign",target));
        var json=JsonParser.parseString(Files.readString(marker)).getAsJsonObject();if(json.get("version").getAsInt()!=1)throw new IOException(Messages.get("bridge.foreign",target));
        Map<String,String> expected=new TreeMap<>();for(var e:json.getAsJsonObject("files").entrySet())expected.put(e.getKey(),e.getValue().getAsString());
        Set<String> found=new HashSet<>();
        try(var walk=Files.walk(target)){for(Path p:walk.toList()) {
            if(Files.isSymbolicLink(p))throw new IOException(Messages.get("bridge.unsafe",p));
            if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||p.equals(marker))continue;
            String rel=target.relativize(p).toString().replace('\\','/');found.add(rel);
            if(!expected.containsKey(rel)||!sha(p).equals(expected.get(rel)))throw new IOException(Messages.get("bridge.edited",p));
        }}
        if(!found.equals(expected.keySet()))throw new IOException(Messages.get("bridge.edited",target));
    }
    private static String sha(Path file)throws Exception {if(Files.size(file)>32L*1024*1024)throw new IOException(Messages.get("bridge.limit"));var digest=MessageDigest.getInstance("SHA-256");try(var in=Files.newInputStream(file)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)digest.update(b,0,n);}return HexFormat.of().formatHex(digest.digest());}
    private static void deleteTree(Path p)throws IOException {if(Files.exists(p,LinkOption.NOFOLLOW_LINKS))try(var walk=Files.walk(p)){for(Path f:walk.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);}}
}
