package pl.mosaicchests;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class Layout {
    static final String SKRZYNIE="skrzynie",WYGLAD="wyglad",DANE="dane",BACKUP="backup";
    private Layout(){}
    static Path skrzynie(Path data){return data.resolve(SKRZYNIE);}
    static Path wyglad(Path data){return data.resolve(WYGLAD);}
    static Path dane(Path data){return data.resolve(DANE);}
    static Path backup(Path data){return data.resolve(BACKUP);}
    static Path lokacje(Path data){return dane(data).resolve("lokacje.json");}
    static Path otwarcia(Path data){return dane(data).resolve("otwarcia.log");}
    static Path animacje(Path data){return dane(data).resolve("animacje.yml");}
    static Path stareKlucze(Path data){return dane(data).resolve("stare-klucze.yml");}

    static Path stareSkrzynie(Path data){return backup(data).resolve("skrzynie-0.9");}

    static int migrate(Path data)throws IOException {
        if(!Files.isDirectory(data,LinkOption.NOFOLLOW_LINKS))return 0;
        CrateFiles.safe(data);int moved=0;
        Map<String,Path> targets=new LinkedHashMap<>();
        targets.put("chests.yml",wyglad(data).resolve("chests.yml"));
        targets.put("assets",wyglad(data).resolve("assets"));
        targets.put("decorations.json",lokacje(data));
        targets.put("key-secret.txt",dane(data).resolve("key-secret.txt"));
        targets.put(".key-secret-initialized",dane(data).resolve(".key-secret-initialized"));
        targets.put("openings.log",otwarcia(data));
        targets.put("animacje.yml",animacje(data));
        targets.put("crates",stareSkrzynie(data));
        targets.put("categories",backup(data).resolve("szablony-0.9"));
        targets.put("packs",backup(data).resolve("paczki-0.9"));
        for(var row:targets.entrySet())if(move(data.resolve(row.getKey()),row.getValue()))moved++;

        try(var list=Files.list(data)){
            for(Path p:list.sorted().toList()){
                String n=p.getFileName().toString();
                boolean old=n.startsWith("backup-")||n.startsWith(".visual-")||n.startsWith(".scale-")||n.startsWith(".messages-")||n.startsWith(".visual-store-")
                    ||n.equals("messages-stary.yml")||n.equals("README.txt");
                if(old&&move(p,free(backup(data).resolve(n))))moved++;
            }
        }
        return moved;
    }
    private static Path free(Path target){
        if(!Files.exists(target,LinkOption.NOFOLLOW_LINKS))return target;
        for(int i=2;i<1000;i++){Path next=target.resolveSibling(target.getFileName()+"-"+i);if(!Files.exists(next,LinkOption.NOFOLLOW_LINKS))return next;}
        return target;
    }

    static boolean move(Path from,Path to)throws IOException {
        if(!Files.exists(from,LinkOption.NOFOLLOW_LINKS)||Files.exists(to,LinkOption.NOFOLLOW_LINKS))return false;
        if(Files.isSymbolicLink(from))throw new IOException(Messages.get("crates.unsafe",from));
        Files.createDirectories(to.getParent());CrateFiles.safe(to.getParent());
        try{Files.move(from,to,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(from,to);}
        return true;
    }
}
