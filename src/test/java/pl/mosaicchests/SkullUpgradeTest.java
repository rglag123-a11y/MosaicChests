package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;
class SkullUpgradeTest {
 @TempDir Path data;
 InputStream resource(String path){return getClass().getResourceAsStream("/"+path);}
 Path old()throws Exception{Path p=data.resolve(VisualUpgrade.SKULL_MODEL);Files.createDirectories(p.getParent());Files.writeString(p,"ORIGINAL CUSTOM SKULL");return p;}
 @Test void replacesRequestedSkullAndKeepsBackup()throws Exception{Path p=old();Path backup=VisualUpgrade.skull(data,this::resource);assertEquals("ORIGINAL CUSTOM SKULL",Files.readString(backup.resolve(VisualUpgrade.SKULL_MODEL)));assertTrue(Files.readString(p).contains("skull_bone_v040"));assertTrue(Files.isRegularFile(data.resolve(VisualUpgrade.SKULL_MARKER)));}
 @Test void otherChestAssetsAndUserDataStayUntouched()throws Exception{old();for(String name:new String[]{"chests.yml","decorations.json","key-secret.txt","crates/test.yml","assets/mosaicchests/models/item/mityczna_body.json"}){var f=data.resolve(name);Files.createDirectories(f.getParent());Files.writeString(f,"USER VALUE");}VisualUpgrade.skull(data,this::resource);for(String name:new String[]{"chests.yml","decorations.json","key-secret.txt","crates/test.yml","assets/mosaicchests/models/item/mityczna_body.json"})assertEquals("USER VALUE",Files.readString(data.resolve(name)));}
 @Test void secondStartupDoesNotOverwriteEditsAfterMigration()throws Exception{var p=old();VisualUpgrade.skull(data,this::resource);Files.writeString(p,"EDITED AFTER 040");assertNull(VisualUpgrade.skull(data,this::resource));assertEquals("EDITED AFTER 040",Files.readString(p));}
 @Test void freshInstallDoesNotMakeRedundantBackup()throws Exception{var p=old();try(var in=resource(VisualUpgrade.SKULL_MODEL)){Files.write(p,in.readAllBytes());}assertNull(VisualUpgrade.skull(data,this::resource));try(var list=Files.list(data)){assertEquals(0,list.filter(f->f.getFileName().toString().startsWith("backup-skull")).count());}assertTrue(Files.exists(data.resolve(VisualUpgrade.SKULL_MARKER)));}
 @Test void missingResourceCannotLoseOldSkull()throws Exception{var p=old();assertThrows(Exception.class,()->VisualUpgrade.skull(data,n->null));assertEquals("ORIGINAL CUSTOM SKULL",Files.readString(p));assertFalse(Files.exists(data.resolve(VisualUpgrade.SKULL_MARKER)));}
 @Test void symlinkSkullIsRefusedBeforeWriting()throws Exception{var p=old();var outside=data.resolve("outside.json");Files.writeString(outside,"OUTSIDE");Files.delete(p);Files.createSymbolicLink(p,outside);assertThrows(Exception.class,()->VisualUpgrade.skull(data,this::resource));assertEquals("OUTSIDE",Files.readString(outside));assertFalse(Files.exists(data.resolve(VisualUpgrade.SKULL_MARKER)));}
 @Test void symlinkAssetsDirectoryIsRefused()throws Exception{var outside=data.resolve("other");Files.createDirectories(outside);Files.createSymbolicLink(data.resolve("assets"),outside);assertThrows(Exception.class,()->VisualUpgrade.skull(data,this::resource));assertFalse(Files.exists(data.resolve(VisualUpgrade.SKULL_MARKER)));}
 @Test void symlinkMarkerIsRefused()throws Exception{old();var outside=data.resolve("marker-target");Files.writeString(outside,"do not modify");Files.createSymbolicLink(data.resolve(VisualUpgrade.SKULL_MARKER),outside);assertThrows(Exception.class,()->VisualUpgrade.skull(data,this::resource));assertEquals("do not modify",Files.readString(outside));}
 @Test void directoryCannotImpersonateMigrationMarker()throws Exception{var p=old();Files.createDirectory(data.resolve(VisualUpgrade.SKULL_MARKER));assertThrows(Exception.class,()->VisualUpgrade.skull(data,this::resource));assertEquals("ORIGINAL CUSTOM SKULL",Files.readString(p));}
}
