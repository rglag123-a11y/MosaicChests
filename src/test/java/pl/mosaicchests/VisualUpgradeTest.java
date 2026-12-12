package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import com.google.gson.*;
import static org.junit.jupiter.api.Assertions.*;

class VisualUpgradeTest {
 @TempDir Path data;
 InputStream resource(String name){return getClass().getResourceAsStream("/"+name);}
 void setup()throws Exception{
  try(var in=resource("chests.yml")){Files.copy(in,data.resolve("chests.yml"));}
  var y=ContentPacks.readYaml(data.resolve("chests.yml"));
  y.set("defaults.scale",1);y.set("defaults.hover",0.15);y.set("defaults.lid-lift",0.65);y.set("defaults.core-lift",0.16);
  Files.writeString(data.resolve("chests.yml"),y.saveToString());
 }
 Path upgrade()throws Exception{return VisualUpgrade.apply(data,this::resource);}
 @Test void setsRequestedGoldDimensionsAndGap()throws Exception{
  setup();upgrade();var d=MosaicChests.load(data).content().definitions().get("mosaicchests:gold");
  assertEquals(1.5,d.scale());assertEquals(.25,d.hover());assertEquals(2,d.scale()*(1+d.lift()),1e-9);assertEquals(0,d.bobHeight());
 }
 @Test void repositionsExistingGoldWithoutChangingItsWorldOrId()throws Exception{
  setup();UUID id=UUID.randomUUID(),world=UUID.randomUUID();var old=new LuckyStore.Entry(id,world,"mosaicchests:gold",1.5,64.65,3.5,32);
  new LuckyStore(Map.of(id,old)).save(data.resolve("decorations.json"));upgrade();var e=LuckyStore.read(data.resolve("decorations.json")).entries().get(id);
  assertEquals(65,e.y(),1e-9);assertEquals(.25,e.y()-.75-64,1e-9);assertEquals(world,e.world());assertEquals(old.x(),e.x());assertEquals(old.z(),e.z());assertEquals(old.yaw(),e.yaw());
 }
 @Test void preservesOldFilesInBackup()throws Exception{
  setup();String previous=Files.readString(data.resolve("chests.yml"));Path file=data.resolve(VisualUpgrade.ASSETS.getFirst());Files.createDirectories(file.getParent());Files.writeString(file,"CUSTOM OLD MODEL");
  Path backup=upgrade();assertEquals(previous,Files.readString(backup.resolve("chests.yml")));assertEquals("CUSTOM OLD MODEL",Files.readString(backup.resolve(VisualUpgrade.ASSETS.getFirst())));assertNotEquals("CUSTOM OLD MODEL",Files.readString(file));
 }
 @Test void onlyRunsOnceAndPreservesLaterEdits()throws Exception{
  setup();upgrade();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.gold.scale",1.7);Files.writeString(data.resolve("chests.yml"),y.saveToString());assertNull(upgrade());assertEquals(1.7,MosaicChests.load(data).content().definitions().get("mosaicchests:gold").scale());
 }
 @Test void keepsActivationRotationAndOtherDefinitions()throws Exception{
  setup();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.gold.rotation-degrees-per-tick",.4);y.set("chests.gold.open-radius",6);y.set("chests.gold.close-radius",6.5);
  y.set("chests.other.body-item","body");y.set("chests.other.lid-item","lid");y.set("chests.other.core-item","core");Files.writeString(data.resolve("chests.yml"),y.saveToString());upgrade();var defs=MosaicChests.load(data).content().definitions();assertEquals(6,defs.get("mosaicchests:gold").radius());assertEquals(.4,defs.get("mosaicchests:gold").degreesPerTick());assertEquals(1,defs.get("mosaicchests:other").scale());
 }
 @Test void missingResourceDoesNotPartiallyChangeConfiguration()throws Exception{
  setup();String old=Files.readString(data.resolve("chests.yml"));assertThrows(Exception.class,()->VisualUpgrade.apply(data,n->null));assertEquals(old,Files.readString(data.resolve("chests.yml")));assertFalse(Files.exists(data.resolve(VisualUpgrade.MARKER)));
 }
 @Test void refusesSymlinkAssetsWithoutChangingConfiguration()throws Exception{
  setup();Path outside=data.resolve("outside");Files.createDirectories(outside);Files.createSymbolicLink(data.resolve("assets"),outside);String old=Files.readString(data.resolve("chests.yml"));assertThrows(Exception.class,this::upgrade);assertEquals(old,Files.readString(data.resolve("chests.yml")));
 }
 @Test void doesNotRecreateDeliberatelyRemovedDefinition()throws Exception{
  setup();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.gold",null);Files.writeString(data.resolve("chests.yml"),y.saveToString());assertNull(upgrade());assertFalse(MosaicChests.load(data).content().definitions().containsKey("mosaicchests:gold"));
 }
 @Test void actualGeometryMatchesClosedAndOpenedExtents()throws Exception{
  double[] low={999,999,999},high={-999,-999,-999};double openedHigh=-999;
  for(String part:List.of("body","lid","core"))try(var in=resource("assets/mosaicchests/models/item/lucky_"+part+".json")){
   var model=JsonParser.parseString(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
   for(var v:model.getAsJsonArray("elements")){var e=v.getAsJsonObject();for(int a=0;a<3;a++){double min=e.getAsJsonArray("from").get(a).getAsDouble(),max=e.getAsJsonArray("to").get(a).getAsDouble();assertTrue(min>=0&&max<=16);low[a]=Math.min(low[a],min);high[a]=Math.max(high[a],max);}openedHigh=Math.max(openedHigh,e.getAsJsonArray("to").get(1).getAsDouble()/16*1.5+(part.equals("lid")?.5:part.equals("core")?.15:0));}
  }
  for(int a=0;a<3;a++)assertEquals(1.5,(high[a]-low[a])/16*1.5,1e-9);assertEquals(2,openedHigh,1e-9);
 }
 @Test void newPresetKeepsCoreHiddenInsideClosedLid()throws Exception{
  double maxY=0;try(var in=resource("assets/mosaicchests/models/item/lucky_core.json")){var j=JsonParser.parseString(new String(in.readAllBytes())).getAsJsonObject();for(var v:j.getAsJsonArray("elements"))maxY=Math.max(maxY,v.getAsJsonObject().getAsJsonArray("to").get(1).getAsDouble());}assertTrue(maxY<12);
 }
}
