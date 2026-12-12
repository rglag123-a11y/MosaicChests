package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class StandaloneTest {
    @TempDir Path data;
    void resource(String name)throws Exception{Path p=data.resolve(name);Files.createDirectories(p.getParent());try(var in=getClass().getResourceAsStream("/"+name)){Files.copy(Objects.requireNonNull(in),p);}}
    void install()throws Exception {
        for(String f:List.of("chests.yml","config.yml","messages.yml"))resource(f);
        try(var in=getClass().getResourceAsStream("/assets.txt")){for(String f:new String(Objects.requireNonNull(in).readAllBytes(),StandardCharsets.UTF_8).lines().toList())resource(f);}
    }
    PackBuilder.Artifact build()throws Exception{return new PackBuilder().build(data.resolve("assets"),data.resolve("packs"),MosaicChests.load(data).items());}
    Map<String,byte[]> unzip(Path p)throws Exception{Map<String,byte[]> result=new HashMap<>();try(var in=new ZipInputStream(Files.newInputStream(p))){ZipEntry e;while((e=in.getNextEntry())!=null)result.put(e.getName(),in.readAllBytes());}return result;}
    @Test void defaultsHaveTwentyThreePartsAndSevenDecorations()throws Exception {install();var loaded=MosaicChests.load(data);assertEquals(31,loaded.items().size());assertEquals(7,loaded.content().definitions().size());assertEquals(5,loaded.content().definitions().get("mosaicchests:gold").radius());}
    @Test void packNeverOverridesMosaicItemsOrVanilla()throws Exception {
        install();var files=unzip(build().file());assertTrue(files.containsKey("pack.mcmeta"));assertTrue(files.containsKey("assets/mosaicchests/items/body.json"));
        assertTrue(files.keySet().stream().allMatch(n->n.equals("pack.mcmeta")||n.startsWith("assets/mosaicchests/")));
        assertTrue(files.keySet().stream().noneMatch(n->n.contains("font/")||n.contains("minecraft/")||n.contains("mosaicitems/")||n.contains("mosaic/")));
    }
    @Test void itemModelReferencesPointToExistingGeometry()throws Exception {
        install();var f=unzip(build().file());for(String part:List.of("body","lid","core")) {
            String json=new String(f.get("assets/mosaicchests/items/"+part+".json"),StandardCharsets.UTF_8);
            assertTrue(json.contains("mosaicchests:item/lucky_"+part));assertTrue(f.containsKey("assets/mosaicchests/models/item/lucky_"+part+".json"));
        }
    }
    @Test void buildsAreDeterministicAndHashesDefensive()throws Exception {install();var a=build();var b=build();assertEquals(a.fileName(),b.fileName());assertArrayEquals(a.sha1(),b.sha1());byte[] hash=a.sha1();hash[0]++;assertFalse(Arrays.equals(hash,a.sha1()));}
    @Test void missingGeometryRejected()throws Exception {install();Files.delete(data.resolve("assets/mosaicchests/models/item/lucky_lid.json"));assertThrows(Exception.class,this::build);}
    @Test void malformedPngAndJsonRejected()throws Exception {
        install();Path file=data.resolve("assets/mosaicchests/models/item/lucky_lid.json");String good=Files.readString(file);Files.writeString(file,"{");assertThrows(Exception.class,this::build);Files.writeString(file,good);
        Files.writeString(data.resolve("assets/mosaicchests/textures/block/lucky_top.png"),"broken");assertThrows(Exception.class,this::build);
    }
    @Test void alienAssetNamespaceCannotBePacked()throws Exception {install();Path bad=data.resolve("assets/minecraft/font/default.json");Files.createDirectories(bad.getParent());Files.writeString(bad,"{}");assertThrows(Exception.class,this::build);}
    @Test void symlinkAssetCannotBePacked()throws Exception {install();Path f=data.resolve("assets/mosaicchests/textures/block/alias.png");Files.createSymbolicLink(f,data.resolve("assets/mosaicchests/textures/block/lucky_top.png"));assertThrows(Exception.class,this::build);}
    @Test void metadataHasCorrectAuthorAndNoMosaicItemsDependency()throws Exception {resource("plugin.yml");var y=ContentPacks.readYaml(data.resolve("plugin.yml"));assertEquals("MosaicChests",y.getString("name"));assertEquals("przek0nanie_",y.getString("author"));assertFalse(y.getStringList("depend").contains("MosaicItems"));assertTrue(y.getStringList("softdepend").contains("MosaicItems"));}
    @Test void missingModelReferencesRejectedByConfiguration()throws Exception {install();Path p=data.resolve("chests.yml");var y=ContentPacks.readYaml(p);y.set("chests.gold.lid-item","missing");Files.writeString(p,y.saveToString());assertThrows(Exception.class,()->MosaicChests.load(data));}
    @Test void missingOwnTextureIsRejected()throws Exception {install();Files.delete(data.resolve("assets/mosaicchests/textures/block/lucky_side.png"));assertThrows(Exception.class,this::build);}
    @Test void parentCyclesAreRejected()throws Exception {
        install();Files.writeString(data.resolve("assets/mosaicchests/models/item/lucky_body.json"),"{\"parent\":\"mosaicchests:item/lucky_body\"}");assertThrows(Exception.class,this::build);
    }

}
