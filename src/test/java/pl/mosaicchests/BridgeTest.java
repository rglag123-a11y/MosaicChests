package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class BridgeTest {
    @TempDir Path data;
    void resource(String name)throws Exception {Path p=data.resolve("chests").resolve(name);Files.createDirectories(p.getParent());try(var in=getClass().getResourceAsStream("/"+name)){Files.copy(Objects.requireNonNull(in),p);}}
    PackBuilder.Artifact pack()throws Exception {
        if(!Files.exists(data.resolve("chests/chests.yml"))) {
            resource("chests.yml");try(var in=getClass().getResourceAsStream("/assets.txt")){for(String n:new String(Objects.requireNonNull(in).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().toList())resource(n);}
        }
        return new PackBuilder().build(data.resolve("chests/assets"),data.resolve("chests/packs"),MosaicChests.load(data.resolve("chests")).items());
    }
    Path target(){return data.resolve("items/contents/"+PackBridge.FOLDER);}
    Path export()throws Exception {return new PackBridge().export(pack().file(),data.resolve("items/contents"));}
    Path zip(String name,String entry,String content)throws Exception {
        Path p=data.resolve(name);try(var out=new ZipOutputStream(Files.newOutputStream(p))){out.putNextEntry(new ZipEntry(entry));out.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));out.closeEntry();}return p;
    }
    @Test void exportIncludesNamespacedItemModelsGeometryAndTextures()throws Exception {
        Path p=export();assertEquals(target(),p);assertTrue(Files.exists(p.resolve("assets/mosaicchests/items/body.json")));assertTrue(Files.exists(p.resolve("assets/mosaicchests/models/item/lucky_lid.json")));assertTrue(Files.exists(p.resolve("assets/mosaicchests/textures/block/lucky_core.png")));assertFalse(Files.exists(p.resolve("pack.mcmeta")));assertFalse(Files.exists(p.resolve("assets/minecraft")));
        var meta=ContentPacks.readYaml(p.resolve("pack.yml"));assertEquals("mosaicchests_bridge",meta.getString("namespace"));assertTrue(meta.getBoolean("enabled"));assertFalse(meta.contains("items"));
    }
    @Test void managedUpdatesAreIdempotentAndKeepOtherPacks()throws Exception {
        Path other=data.resolve("items/contents/rangi/config.yml");Files.createDirectories(other.getParent());Files.writeString(other,"USER CONTENT");export();export();assertEquals("USER CONTENT",Files.readString(other));assertTrue(Files.exists(target().resolve("assets/mosaicchests/items/core.json")));
    }
    @Test void editedSourceCanUpdateUnmodifiedManagedExport()throws Exception {
        export();Path source=data.resolve("chests/assets/mosaicchests/models/item/lucky_body.json");Files.writeString(source,Files.readString(source)+"\n ");export();assertEquals(Files.readString(source),Files.readString(target().resolve("assets/mosaicchests/models/item/lucky_body.json")));
    }
    @Test void refusesForeignTargetWithoutTouchingIt()throws Exception {
        Files.createDirectories(target());Files.writeString(target().resolve("mine.txt"),"KEEP");assertThrows(Exception.class,this::export);assertEquals("KEEP",Files.readString(target().resolve("mine.txt")));
    }
    @Test void manualEditsInExportAreNotOverwritten()throws Exception {
        export();Path p=target().resolve("assets/mosaicchests/items/body.json");Files.writeString(p,"manual edit");assertThrows(Exception.class,this::export);assertEquals("manual edit",Files.readString(p));
    }
    @Test void extraOrMissingFilesCauseSafeRefusal()throws Exception {
        export();Path p=target().resolve("custom.txt");Files.writeString(p,"KEEP");assertThrows(Exception.class,this::export);Files.delete(p);Files.delete(target().resolve("assets/mosaicchests/items/core.json"));assertThrows(Exception.class,this::export);
    }
    @Test void symlinkTargetIsRejected()throws Exception {
        Path outside=data.resolve("outside");Files.createDirectories(outside);Files.createDirectories(target().getParent());Files.createSymbolicLink(target(),outside);assertThrows(Exception.class,this::export);try(var files=Files.list(outside)){assertEquals(0,files.count());}
    }
    @Test void symlinkContentsIsRejected()throws Exception {
        Files.createDirectories(data.resolve("items"));Files.createDirectories(data.resolve("outside"));Files.createSymbolicLink(data.resolve("items/contents"),data.resolve("outside"));assertThrows(Exception.class,this::export);
    }
    @Test void zipTraversalIsRejectedAndDoesNotEscape()throws Exception {
        Path p=zip("bad.zip","../../escape.txt","bad");assertThrows(Exception.class,()->new PackBridge().export(p,data.resolve("items/contents")));assertFalse(Files.exists(data.resolve("escape.txt")));assertFalse(Files.exists(target()));
    }
    @Test void foreignNamespaceAndFontsAreRejected()throws Exception {
        Path p=zip("bad.zip","assets/minecraft/font/default.json","{}");assertThrows(Exception.class,()->new PackBridge().export(p,data.resolve("items/contents")));assertFalse(Files.exists(target()));
    }
    @Test void missingItemDefinitionsAreRejected()throws Exception {
        Path p=zip("incomplete.zip","assets/mosaicchests/models/item/body.json","{}");assertThrows(Exception.class,()->new PackBridge().export(p,data.resolve("items/contents")));assertFalse(Files.exists(target()));
    }
    @Test void stagingIsCleanedAfterRefusal()throws Exception {
        Path p=zip("bad.zip","wrong.json","{}");assertThrows(Exception.class,()->new PackBridge().export(p,data.resolve("items/contents")));try(var list=Files.list(data.resolve("items/contents"))){assertFalse(list.anyMatch(v->v.getFileName().toString().startsWith(".mosaicchests-")));}
    }
    @Test void autoUsesMosaicItemsOnlyWhenAvailable() {assertTrue(MosaicChests.bridgeMode("auto",true));assertFalse(MosaicChests.bridgeMode("auto",false));}
    @Test void forcedAndStandaloneModesAreExplicit() {assertThrows(IllegalStateException.class,()->MosaicChests.bridgeMode("mosaicitems",false));assertTrue(MosaicChests.bridgeMode("mosaicitems",true));assertFalse(MosaicChests.bridgeMode("standalone",true));assertThrows(IllegalArgumentException.class,()->MosaicChests.bridgeMode("invalid",true));}
}
