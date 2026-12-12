package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.joml.*;
import org.bukkit.util.Transformation;
import com.google.gson.*;
import static org.junit.jupiter.api.Assertions.*;

class ChestVariantsTest {
 @TempDir Path data;
 static final List<String> NAMES=List.of("epicka","legendarna","mityczna");
 void resource(String name)throws Exception{Path p=data.resolve(name);Files.createDirectories(p.getParent());try(var in=getClass().getResourceAsStream("/"+name)){Files.copy(Objects.requireNonNull(in),p);}}
 void install()throws Exception{resource("chests.yml");try(var in=getClass().getResourceAsStream("/assets.txt")){for(String n:new String(in.readAllBytes()).lines().toList())resource(n);}}
 LuckyContent.Definition def(String name)throws Exception{return MosaicChests.load(data).content().definitions().get("mosaicchests:"+name);}
 Vector3f point(Transformation t,Vector3f p){return new Vector3f(-p.x,p.y,-p.z).rotate(t.getRightRotation()).mul(t.getScale()).rotate(t.getLeftRotation()).add(t.getTranslation());}
 LuckyMotion.State open(){return new LuckyMotion.State(1,0,0,true);}
 void near(Vector3f expected,Vector3f actual){assertEquals(expected.x,actual.x,1e-5);assertEquals(expected.y,actual.y,1e-5);assertEquals(expected.z,actual.z,1e-5);}
 @Test void allSevenDefinitionsAndTwentyThreeItemModelsAreInstalled()throws Exception{install();assertEquals(7,MosaicChests.load(data).content().definitions().size());assertEquals(31,MosaicChests.load(data).items().size());for(String n:NAMES)assertNotNull(def(n));}
 @Test void threeChestsHingeButLuckyblockKeepsRisingLid()throws Exception{install();assertFalse(def("gold").hinged());for(String n:NAMES){assertTrue(def(n).hinged());assertEquals(n.equals("mityczna")?78:82,def(n).lidAngle());assertEquals(0,def(n).degreesPerTick());}}
 @Test void allVariantsReactToApproachAndDeparture()throws Exception{install();for(String n:NAMES){var d=def(n);var s=LuckyMotion.State.closed(35);for(int i=0;i<10;i++)s=s.step(d,4,2);assertEquals(1,s.progress(),1e-9);assertEquals(35,s.yaw());for(int i=0;i<10;i++)s=s.step(d,100,2);assertEquals(0,s.progress(),1e-9);}}
 @Test void rearHingeStaysFixedAtAllProgressValues()throws Exception{install();var d=def("epicka");Vector3f pivot=new Vector3f(0,(float)d.hingeY(),(float)d.hingeZ());for(int i=0;i<=20;i++){var s=new LuckyMotion.State(i/20.,0,0,true);near(new Vector3f(pivot).mul(1.5f),point(LuckyTransforms.create(d,0,1,s),pivot));}}
 @Test void frontLidEdgeRisesRatherThanSinks()throws Exception{install();var d=def("legendarna");var front=new Vector3f(0,.125f,-.375f);var closed=point(LuckyTransforms.create(d,0,1,LuckyMotion.State.closed(0)),front);var opened=point(LuckyTransforms.create(d,0,1,open()),front);assertTrue(opened.y>closed.y+.9);assertTrue(opened.z>closed.z);}
 @Test void bodyDoesNotTiltWhenLidOpens()throws Exception{install();var d=def("mityczna");var p=new Vector3f(.3f,.25f,-.2f);near(point(LuckyTransforms.create(d,0,0,LuckyMotion.State.closed(0)),p),point(LuckyTransforms.create(d,0,0,open()),p));}
 @Test void closedTransformsAlignAllThreeParts()throws Exception{install();var d=def("epicka");var p=new Vector3f(.25f,.1f,.4f);var s=LuckyMotion.State.closed(37);for(int part=1;part<3;part++)near(point(LuckyTransforms.create(d,37,0,s),p),point(LuckyTransforms.create(d,37,part,s),p));}
 @Test void hingeRemainsCorrectWhenWholeChestIsTurned()throws Exception{install();var d=def("epicka");var pivot=new Vector3f(0,.125f,.3125f);for(double yaw:List.of(0.,37.,90.,180.,359.)){var expected=new Vector3f(pivot).mul(1.5f).rotateY((float)java.lang.Math.toRadians(-yaw));near(expected,point(LuckyTransforms.create(d,yaw,1,open()),pivot));}}
 @Test void classicLuckyblockStillLiftsHalfBlockWithoutTilting()throws Exception{install();var d=def("gold");var t=LuckyTransforms.create(d,0,1,open());assertEquals(.5,t.getTranslation().y,1e-6);near(new Vector3f(0,.5f,0),point(t,new Vector3f()));near(new Vector3f(.3f,.5f,0),point(t,new Vector3f(.2f,0,0)));}
 @Test void reversingHalfOpenLidIsContinuous()throws Exception{install();var d=def("epicka");var s=new LuckyMotion.State(.5,0,0,true);var p=new Vector3f(0,.125f,-.375f);var a=point(LuckyTransforms.create(d,0,1,s),p);var next=s.step(d,100,2);var b=point(LuckyTransforms.create(d,0,1,next),p);assertTrue(a.distance(b)<.3);assertTrue(b.y<a.y);assertTrue(b.y>.125*1.5);}
 @Test void allVerticesRemainFiniteAcrossAnimationAndYaw()throws Exception{install();for(String n:NAMES){var d=def(n);for(int i=0;i<=10;i++)for(int part=0;part<3;part++){var t=LuckyTransforms.create(d,359,part,new LuckyMotion.State(i/10.,359,0,true));var p=point(t,new Vector3f(.5f,.5f,-.5f));assertTrue(p.isFinite());}}}
 @Test void everyNewDefinitionHasThreeDistinctGeometryAssets()throws Exception{install();Set<String> refs=new HashSet<>();for(String n:NAMES)for(String part:List.of("body","lid","core")){String name=n+"_"+part;assertTrue(refs.add(name));var json=JsonParser.parseString(Files.readString(data.resolve("assets/mosaicchests/models/item/"+name+".json"))).getAsJsonObject();if(part.equals("core"))assertEquals(0,json.getAsJsonArray("elements").size());else assertTrue(json.getAsJsonArray("elements").size()>0);}}
 @Test void allNewGeometryIsWithinMinecraftElementBounds()throws Exception{install();for(String n:NAMES)for(String part:List.of("body","lid","core")){var model=JsonParser.parseString(Files.readString(data.resolve("assets/mosaicchests/models/item/"+n+"_"+part+".json"))).getAsJsonObject();for(var el:model.getAsJsonArray("elements")){var e=el.getAsJsonObject();for(int axis=0;axis<3;axis++){double a=e.getAsJsonArray("from").get(axis).getAsDouble(),b=e.getAsJsonArray("to").get(axis).getAsDouble();assertTrue(a>=-16&&b<=32&&a<b,n+part+axis);}}}}
 @Test void newModelsDoNotReferenceQuestionMarkTextures()throws Exception{install();for(String n:NAMES)for(String part:List.of("body","lid","core")){String json=Files.readString(data.resolve("assets/mosaicchests/models/item/"+n+"_"+part+".json"));assertFalse(json.contains("lucky_"));}}
 @Test void assembledZipIncludesEveryNewDefinitionAndAllTextures()throws Exception{install();var pack=new PackBuilder().build(data.resolve("assets"),data.resolve("packs"),MosaicChests.load(data).items());try(var zip=new ZipFile(pack.file().toFile())){for(String n:NAMES){for(String part:List.of("body","lid","core"))assertNotNull(zip.getEntry("assets/mosaicchests/items/"+n+"_"+part+".json"));for(String tex:List.of("panel","inside","metal","gem","top"))assertNotNull(zip.getEntry("assets/mosaicchests/textures/block/"+n+"_"+tex+".png"));}}}
 @Test void invalidAnimationIsRejected()throws Exception{install();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.epicka.animation","invented");Files.writeString(data.resolve("chests.yml"),y.saveToString());assertThrows(Exception.class,()->MosaicChests.load(data));}
 @Test void invalidPivotAndAngleAreRejected()throws Exception{install();for(String key:List.of("hinge-y","hinge-z","lid-angle")){var y=ContentPacks.readYaml(data.resolve("chests.yml"));Object old=y.get("chests.epicka."+key);y.set("chests.epicka."+key,999);Files.writeString(data.resolve("chests.yml"),y.saveToString());assertThrows(Exception.class,()->MosaicChests.load(data));y.set("chests.epicka."+key,old);Files.writeString(data.resolve("chests.yml"),y.saveToString());}}
 @Test void numericStringsAreNotAcceptedForHinges()throws Exception{install();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.epicka.hinge-y","not a number");Files.writeString(data.resolve("chests.yml"),y.saveToString());assertThrows(Exception.class,()->MosaicChests.load(data));}
 @Test void conservativeHeightBoundCoversLidSweep()throws Exception{install();var d=def("mityczna");double bound=LuckyTransforms.upperRadius(d);for(int i=0;i<=100;i++){var t=LuckyTransforms.create(d,0,1,new LuckyMotion.State(i/100.,0,0,true));for(float y:new float[]{-.5f,.5f})for(float z:new float[]{-.5f,.5f})assertTrue(point(t,new Vector3f(0,y,z)).y<=bound+1e-5);}}
 @Test void detailsUpgradeBacksUpAndDoesNotMovePlacements()throws Exception{install();Path file=data.resolve("assets/mosaicchests/models/item/lucky_body.json");Files.writeString(file,"OLD BODY");Path store=data.resolve("decorations.json");Files.writeString(store,"unchanged position data");var backup=VisualUpgrade.details(data,n->getClass().getResourceAsStream("/"+n));assertEquals("OLD BODY",Files.readString(backup.resolve("assets/mosaicchests/models/item/lucky_body.json")));assertEquals("unchanged position data",Files.readString(store));assertNotEquals("OLD BODY",Files.readString(file));}
 @Test void detailsUpgradeOnlyRunsOnceAndPreservesLaterChanges()throws Exception{install();VisualUpgrade.details(data,n->getClass().getResourceAsStream("/"+n));Path file=data.resolve("assets/mosaicchests/models/item/lucky_lid.json");Files.writeString(file,"EDITED AFTER UPGRADE");assertNull(VisualUpgrade.details(data,n->getClass().getResourceAsStream("/"+n)));assertEquals("EDITED AFTER UPGRADE",Files.readString(file));}
 @Test void detailsRefusesSymlinkBeforeEditingOtherAssets()throws Exception{install();Path file=data.resolve("assets/mosaicchests/models/item/lucky_lid.json");Files.delete(file);Files.createSymbolicLink(file,data.resolve("chests.yml"));String old=Files.readString(data.resolve("assets/mosaicchests/models/item/lucky_body.json"));assertThrows(Exception.class,()->VisualUpgrade.details(data,n->getClass().getResourceAsStream("/"+n)));assertEquals(old,Files.readString(data.resolve("assets/mosaicchests/models/item/lucky_body.json")));}
 @Test void actualDefaultMergerAddsNewChestsWithoutResettingExistingValues()throws Exception{
  install();Path file=data.resolve("chests.yml");var y=ContentPacks.readYaml(file);
  for(String n:NAMES){y.set("chests."+n,null);for(String part:List.of("body","lid","core"))y.set("models."+n+"_"+part,null);}
  y.set("chests.gold.scale",1.7);y.set("chests.gold.rotation-degrees-per-tick",.45);Files.writeString(file,y.saveToString());
  try(var in=getClass().getResourceAsStream("/chests.yml")){Messages.mergeFile(file,in);}
  assertEquals(7,MosaicChests.load(data).content().definitions().size());assertEquals(1.7,def("gold").scale());assertEquals(.45,def("gold").degreesPerTick());for(String n:NAMES)assertTrue(def(n).hinged());
 }
 @Test void mergingDefaultsTwiceDoesNotDuplicateDefinitions()throws Exception{
  install();for(int i=0;i<2;i++)try(var in=getClass().getResourceAsStream("/chests.yml")){Messages.mergeFile(data.resolve("chests.yml"),in);}
  assertEquals(31,MosaicChests.load(data).items().size());assertEquals(7,MosaicChests.load(data).content().definitions().size());
 }

}
