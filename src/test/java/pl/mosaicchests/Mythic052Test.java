package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.nio.file.*;
import java.util.*;
import java.io.InputStream;
import java.util.function.Function;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import com.google.gson.*;
class Mythic052Test {
 @TempDir Path data;
 Function<String,InputStream> res=n->getClass().getResourceAsStream("/"+n);
 void install()throws Exception{var h=new Regal051Test();h.data=data;h.install();}
 LuckyContent.Definition def()throws Exception{return MosaicChests.load(data).content().definitions().get("mosaicchests:mityczna");}
 void old()throws Exception{var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.mityczna.scale",1.5);y.set("chests.mityczna.hinge-y",1./6);y.set("chests.mityczna.hinge-z",10.3/24);Files.writeString(data.resolve("chests.yml"),y.saveToString());}
 LuckyStore.Entry entry(String n){return new LuckyStore.Entry(UUID.randomUUID(),UUID.randomUUID(),"mosaicchests:"+n,12,70,34,56);}
 void store(LuckyStore.Entry... es)throws Exception{Map<UUID,LuckyStore.Entry> m=new HashMap<>();for(var e:es)m.put(e.id(),e);new LuckyStore(m).save(data.resolve("decorations.json"));}
 @Test void approvedDefaultScaleAndHingeLoad()throws Exception{install();assertEquals(1.41,def().scale());assertEquals(.125,def().hingeY());assertEquals(.35625,def().hingeZ());}
 @Test void backsUpPriorModelsAndConfig()throws Exception{install();old();for(String p:MythicUpgrade.MODELS)Files.writeString(data.resolve(p),"old");var b=MythicUpgrade.apply(data,res);assertEquals(1.5,ContentPacks.readYaml(b.resolve("chests.yml")).getDouble("chests.mityczna.scale"));for(String p:MythicUpgrade.MODELS)assertEquals("old",Files.readString(b.resolve(p)));assertEquals(1.41,def().scale());}
 @Test void adjustsCurrentMythicCenterWithoutChangingGroundClearance()throws Exception{install();old();var e=entry("mityczna");store(e);MythicUpgrade.apply(data,res);var n=LuckyStore.read(data.resolve("decorations.json")).entries().get(e.id());assertEquals(69.955,n.y(),1e-9);assertEquals(e.y()-1.5/2,n.y()-1.41/2,1e-9);assertEquals(e.world(),n.world());assertEquals(e.x(),n.x());assertEquals(e.z(),n.z());assertEquals(e.yaw(),n.yaw());}
 @Test void noOtherPlacementsMove()throws Exception{install();old();var e=entry("epicka");var l=entry("legendarna");var m=entry("mityczna");store(e,l,m);MythicUpgrade.apply(data,res);var entries=LuckyStore.read(data.resolve("decorations.json")).entries();assertEquals(e,entries.get(e.id()));assertEquals(l,entries.get(l.id()));}
 @Test void runsOncePreservesLaterCustomizations()throws Exception{install();old();var e=entry("mityczna");store(e);MythicUpgrade.apply(data,res);byte[] pos=Files.readAllBytes(data.resolve("decorations.json"));Path model=data.resolve(MythicUpgrade.MODELS.getFirst());Files.writeString(model,"edited later");assertNull(MythicUpgrade.apply(data,res));assertEquals("edited later",Files.readString(model));assertArrayEquals(pos,Files.readAllBytes(data.resolve("decorations.json")));}
 @Test void alreadySmallerCustomScaleNeverGrows()throws Exception{install();var y=ContentPacks.readYaml(data.resolve("chests.yml"));y.set("chests.mityczna.scale",1.2);Files.writeString(data.resolve("chests.yml"),y.saveToString());var e=entry("mityczna");store(e);MythicUpgrade.apply(data,res);assertEquals(1.2,def().scale());assertEquals(e,LuckyStore.read(data.resolve("decorations.json")).entries().get(e.id()));}
 @Test void noDropKeyOrEpicAssetChanges()throws Exception{install();old();Files.writeString(data.resolve("key-secret.txt"),"secret");Files.createDirectories(data.resolve("crates"));Files.writeString(data.resolve("crates/custom.yml"),"drops");var p=data.resolve("assets/mosaicchests/models/item/epicka_body.json");byte[] epic=Files.readAllBytes(p);MythicUpgrade.apply(data,res);assertArrayEquals(epic,Files.readAllBytes(p));assertEquals("secret",Files.readString(data.resolve("key-secret.txt")));assertEquals("drops",Files.readString(data.resolve("crates/custom.yml")));}
 @Test void missingResourceAbortsBeforeAnyWrites()throws Exception{install();old();byte[] cfg=Files.readAllBytes(data.resolve("chests.yml"));assertThrows(Exception.class,()->MythicUpgrade.apply(data,n->null));assertArrayEquals(cfg,Files.readAllBytes(data.resolve("chests.yml")));assertFalse(Files.exists(data.resolve(MythicUpgrade.MARKER)));}
 @Test void malformedStoreAbortsWithoutWritingConfig()throws Exception{install();old();Files.writeString(data.resolve("decorations.json"),"not JSON");byte[] cfg=Files.readAllBytes(data.resolve("chests.yml"));assertThrows(Exception.class,()->MythicUpgrade.apply(data,res));assertArrayEquals(cfg,Files.readAllBytes(data.resolve("chests.yml")));}
 @Test void symlinkRefusedBeforeMigration()throws Exception{install();old();var f=data.resolve(MythicUpgrade.MODELS.getLast());Files.delete(f);Files.createSymbolicLink(f,data.resolve("chests.yml"));assertThrows(Exception.class,()->MythicUpgrade.apply(data,res));assertEquals(1.5,def().scale());}
 @Test void absentStoreIsNotCreated()throws Exception{install();old();MythicUpgrade.apply(data,res);assertFalse(Files.exists(data.resolve("decorations.json")));}
 @Test void eightDistinctNativeItemsNotCustomColumns()throws Exception{install();List<String> ids=new ArrayList<>();var v=new InfernalVisuals(def(),id->{ids.add(id);var it=mock(ItemDisplay.class);when(it.isValid()).thenReturn(true);when(it.getTransformation()).thenReturn(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(),ItemDisplayPose.compensation()));return it;},e->fail(e));v.tick(LuckyMotion.State.closed(0),0,2,true);assertEquals(Collections.nCopies(8,"vanilla:blaze_rod"),ids);assertEquals(8,v.size());String source=Files.readString(Path.of("src/main/java/pl/mosaicchests/InfernalVisuals.java"));assertTrue(source.contains("new ItemStack(Material.BLAZE_ROD)"));}
 @Test void rodsAreSmallAndOrbitIndependently()throws Exception{install();var d=def();var s=new InfernalMotion.State(1,.5,0,1,1,true);Set<String> points=new HashSet<>();for(var p:InfernalVisuals.Part.values())if(p.rod()){var t=InfernalVisuals.pose(p,d,s,100,0);assertEquals(.24*1.41,t.getScale().x,1e-6);assertTrue(t.getScale().x<.35);points.add(t.getTranslation().toString());}assertEquals(8,points.size());}
 @Test void newRimAndFallsFollowPhysicalFront()throws Exception{install();var d=def();var s=new InfernalMotion.State(1,.5,0,1,1,true);for(var p:List.of(InfernalVisuals.Part.FALL_A,InfernalVisuals.Part.FALL_B,InfernalVisuals.Part.FALL_C)){var t=InfernalVisuals.pose(p,d,s,0,0);assertEquals(.125*d.scale(),t.getTranslation().y,1e-6);assertEquals((p==InfernalVisuals.Part.FALL_B?-.53:-.45)*d.scale(),t.getTranslation().z,1e-6);}}
 @Test void smallerSkullIsLowerAndFinite()throws Exception{install();var d=def();var s=new InfernalMotion.State(1,.5,0,1,1,true);var t=InfernalVisuals.pose(InfernalVisuals.Part.HEAD,d,s,0,0);assertEquals(.68*1.41,t.getScale().x,1e-6);assertEquals(.74*1.41,t.getTranslation().y,1e-6);}
 @Test void approvedGeometryCountsInPack()throws Exception{install();for(String p:List.of("body","lid")){var j=JsonParser.parseString(Files.readString(data.resolve("assets/mosaicchests/models/item/mityczna_"+p+".json"))).getAsJsonObject();assertEquals(p.equals("body")?190:45,j.getAsJsonArray("elements").size());}}
 @Test void largerLightMatchesApprovedDimensions()throws Exception{install();var d=MosaicChests.load(data).content().definitions().get("mosaicchests:legendarna");var t=OrnamentVisuals.pose(OrnamentVisuals.Part.LIGHT,d,false,1,.45,0,0,1);assertEquals(.88*Math.sqrt(.45*.97)*1.5,t.getScale().x,1e-6);assertEquals(2.8*.45*.97*1.5,t.getScale().y,1e-6);}
 @Test void freshInstallDoesNotLowerPositionsAgain()throws Exception{install();var e=entry("mityczna");store(e);MythicUpgrade.apply(data,res);assertEquals(e,LuckyStore.read(data.resolve("decorations.json")).entries().get(e.id()));}
}
