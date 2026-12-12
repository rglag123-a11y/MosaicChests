package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;

class LuckyTest {
    @TempDir Path data;
    void write(String path,String content)throws Exception{Path p=data.resolve(path);Files.createDirectories(p.getParent());Files.writeString(p,content);}
    LuckyContent.Settings settings()throws Exception{return LuckyContent.read(data);}
    LuckyContent.Definition definition()throws Exception {
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");
        return LuckyContent.parse("mosaicchests","gold",y,settings());
    }
    LuckyStore.Entry entry(){return new LuckyStore.Entry(UUID.randomUUID(),UUID.randomUUID(),"mosaicchests:gold",-0.5,70.5,-16.5,90);}
    @Test void defaultRadiusAndSeparatePartsMatchRequirements()throws Exception {
        var d=definition();assertEquals(5,d.radius());assertEquals(5.25,d.closeRadius());assertEquals(20,d.openTicks());assertEquals("mosaicchests:body",d.body());assertEquals("mosaicchests:lid",d.lid());assertEquals("mosaicchests:core",d.core());
    }
    @Test void farAwayKeepsClosedButWholeBlockStillRotates()throws Exception {
        var d=definition();var s=LuckyMotion.State.closed(0).step(d,100,2);assertEquals(0,s.progress());assertFalse(s.open());assertEquals(1.6,s.yaw(),1e-8);
    }
    @Test void exactlyFiveBlocksTriggersOpening()throws Exception {
        var s=LuckyMotion.State.closed(0).step(definition(),25,2);assertTrue(s.open());assertEquals(.1,s.progress(),1e-9);
    }
    @Test void outsideFiveDoesNotOpenFromClosedState()throws Exception {assertFalse(LuckyMotion.State.closed(0).step(definition(),25.01,2).open());}
    @Test void fullyOpensInTwentyTicks()throws Exception {
        var d=definition();var s=LuckyMotion.State.closed(0);for(int i=0;i<10;i++)s=s.step(d,0,2);assertEquals(1,s.progress(),1e-9);assertEquals(d.lift()*d.scale(),s.lidOffset(d),1e-9);assertEquals(d.coreLift()*d.scale(),s.coreOffset(d),1e-9);
    }
    @Test void fullyClosesAfterEveryoneLeaves()throws Exception {
        var d=definition();var s=new LuckyMotion.State(1,10,0,true);for(int i=0;i<10;i++)s=s.step(d,Double.POSITIVE_INFINITY,2);assertEquals(0,s.progress(),1e-9);assertEquals(0,s.lidOffset(d),1e-9);assertEquals(0,s.coreOffset(d),1e-9);
    }
    @Test void hysteresisKeepsOpenAtFivePointOne()throws Exception {
        assertTrue(new LuckyMotion.State(1,0,0,true).step(definition(),5.1*5.1,2).open());
        assertFalse(LuckyMotion.State.closed(0).step(definition(),5.1*5.1,2).open());
    }
    @Test void beyondCloseRadiusStartsClosing()throws Exception {var s=new LuckyMotion.State(1,0,0,true).step(definition(),5.3*5.3,2);assertFalse(s.open());assertEquals(.9,s.progress(),1e-9);}
    @Test void changingDirectionMidAnimationDoesNotSnap()throws Exception {
        var d=definition();var s=LuckyMotion.State.closed(0);for(int i=0;i<4;i++)s=s.step(d,1,2);double height=s.lidOffset(d);var reverse=s.step(d,100,2);assertTrue(reverse.lidOffset(d)<height);assertTrue(reverse.lidOffset(d)>0);assertEquals(.3,reverse.progress(),1e-9);
    }
    @Test void smoothstepHasFlatEndpointsAndMonotonicMotion() {
        double previous=-1;for(int i=0;i<=100;i++){double eased=new LuckyMotion.State(i/100.,0,0,true).eased();assertTrue(eased>=previous);previous=eased;}assertEquals(0,new LuckyMotion.State(0,0,0,false).eased());assertEquals(1,new LuckyMotion.State(1,0,0,true).eased());
    }
    @Test void rotationWrapsWithoutUnboundedAngle()throws Exception {var s=LuckyMotion.State.closed(359).step(definition(),0,2);assertEquals(.6,s.yaw(),1e-8);}
    @Test void negativeYawNormalizesAndNegativeSpeedIsSupported()throws Exception {
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");y.set("rotation-degrees-per-tick",-1);
        var d=LuckyContent.parse("mosaicchests","gold",y,settings());assertEquals(358,LuckyMotion.State.closed(0).step(d,100,2).yaw(),1e-8);assertEquals(270,LuckyMotion.State.closed(-90).yaw());
    }
    @Test void progressAlwaysClampsAndDoesNotOvershoot()throws Exception {
        var d=definition();var s=LuckyMotion.State.closed(0);for(int i=0;i<100;i++)s=s.step(d,0,2);assertEquals(1,s.progress());for(int i=0;i<100;i++)s=s.step(d,10000,2);assertEquals(0,s.progress());
    }
    @Test void nonFinitePlayerDistanceDoesNotKeepOpen()throws Exception {assertFalse(new LuckyMotion.State(1,0,0,true).step(definition(),Double.NaN,2).open());}
    @Test void invalidMotionAndTickStepAreRejected()throws Exception {
        assertThrows(IllegalArgumentException.class,()->new LuckyMotion.State(1.1,0,0,false));assertThrows(IllegalArgumentException.class,()->LuckyMotion.State.closed(Double.NaN));assertThrows(IllegalArgumentException.class,()->LuckyMotion.State.closed(0).step(definition(),0,0));
    }
    @Test void definitionOverrideComesFromContentYaml()throws Exception {
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");y.set("open-radius",3);y.set("rotation-degrees-per-tick",2);var d=LuckyContent.parse("mosaicchests","gold",y,settings());assertEquals(3,d.radius());assertEquals(2,d.degreesPerTick());
    }
    @Test void globalDefaultsAreEditableWithoutJavaChanges()throws Exception {
        write("chests.yml","defaults:\n  open-radius: 4\n  close-radius: 4.2\n  lid-lift: 0.9\n");var d=definition();assertEquals(4,d.radius());assertEquals(.9,d.lift());
    }
    @Test void invalidRadiusIntegerOrPartReferenceRejected()throws Exception {
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");y.set("open-radius",6);assertThrows(IllegalArgumentException.class,()->LuckyContent.parse("mosaicchests","gold",y,settings()));
        y.set("open-radius",5);y.set("open-ticks",2.5);assertThrows(IllegalArgumentException.class,()->LuckyContent.parse("mosaicchests","gold",y,settings()));
        y.set("open-ticks",20);y.set("core-item","lid");assertThrows(IllegalArgumentException.class,()->LuckyContent.parse("mosaicchests","gold",y,settings()));
    }
    @Test void stringsDoNotSilentlyReplaceNumbers()throws Exception {
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");y.set("open-radius","oops");assertThrows(IllegalArgumentException.class,()->LuckyContent.parse("mosaicchests","gold",y,settings()));
    }
    @Test void invalidEngineValuesRejected()throws Exception {write("chests.yml","engine:\n  tick-interval: 0\n");assertThrows(IllegalArgumentException.class,this::settings);}
    @Test void modelReferencesMustBeCustomJsonItems()throws Exception {
        assertThrows(IllegalArgumentException.class,()->definition().validate(Map.of()));
        var paper=new PackItem("mosaicchests:body","mosaicchests:item/missing");
        assertThrows(IllegalArgumentException.class,()->definition().validate(Map.of(paper.id(),paper)));
    }



    @Test void storeRoundTripPreservesIdsWorldAndCoordinates()throws Exception {
        var e=entry();var s=LuckyStore.empty().put(e);Path p=data.resolve("lucky.json");s.save(p);assertEquals(s,LuckyStore.read(p));assertTrue(LuckyStore.read(data.resolve("absent.json")).entries().isEmpty());
    }
    @Test void chunksUseFloorDivisionForNegativeCoordinates(){var e=entry();assertEquals(-1,e.chunkX());assertEquals(-2,e.chunkZ());}
    @Test void storeRemoveKeepsOtherEntries(){var a=entry();var b=entry();var s=LuckyStore.empty().put(a).put(b).remove(a.id());assertEquals(Map.of(b.id(),b),s.entries());}
    @Test void corruptStoreIsNotSilentlyRecreated()throws Exception {
        write("bad.json","{");assertThrows(IOException.class,()->LuckyStore.read(data.resolve("bad.json")));write("bad.json","{\"version\":2,\"decorations\":[]}");assertThrows(IOException.class,()->LuckyStore.read(data.resolve("bad.json")));
    }
    @Test void duplicateUuidAndSymlinkStoresAreRejected()throws Exception {
        var e=entry();Path p=data.resolve("lucky.json");LuckyStore.empty().put(e).save(p);var j=JsonParser.parseString(Files.readString(p)).getAsJsonObject();j.getAsJsonArray("decorations").add(j.getAsJsonArray("decorations").get(0).deepCopy());Files.writeString(p,j.toString());assertThrows(IOException.class,()->LuckyStore.read(p));
        Path link=data.resolve("link.json");Files.createSymbolicLink(link,p);assertThrows(IOException.class,()->LuckyStore.read(link));
    }
    @Test void removingInUseDefinitionIsRejectedBeforeReload()throws Exception {
        var e=entry();assertThrows(IllegalArgumentException.class,()->LuckyStore.empty().put(e).validate(new LuckyContent(settings(),Map.of())));
        var d=definition();assertDoesNotThrow(()->LuckyStore.empty().put(e).validate(new LuckyContent(settings(),Map.of(d.id(),d))));
    }
    @Test void placementAndMapKeyValidationPreventsCorruptState(){
        assertThrows(IllegalArgumentException.class,()->new LuckyStore.Entry(UUID.randomUUID(),UUID.randomUUID(),"mosaicchests:gold",Double.NaN,0,0,0));var e=entry();assertThrows(IllegalArgumentException.class,()->new LuckyStore(Map.of(UUID.randomUUID(),e)));
    }
    @Test void bobbingIsOptionalAndBounded()throws Exception {
        var d=definition();assertEquals(0,new LuckyMotion.State(0,0,.25,false).bob(d));
        var y=new YamlConfiguration();y.set("body-item","body");y.set("lid-item","lid");y.set("core-item","core");y.set("bob-height",.1);var b=LuckyContent.parse("mosaicchests","gold",y,settings());assertEquals(.1,new LuckyMotion.State(0,0,.25,false).bob(b),1e-9);
    }
}
