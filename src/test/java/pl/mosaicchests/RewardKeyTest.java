package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RewardKeyTest {
 @TempDir Path data;
 CrateFiles.Drop d(String id,double weight){return new CrateFiles.Drop(id,weight,"item");}
 @Test void userExampleHasFortyFortyTwentyDistribution(){var drops=List.of(d("a",100),d("b",100),d("c",50));Map<String,Integer> counts=new HashMap<>();for(int i=0;i<10000;i++)counts.merge(RewardRoll.choose(drops,(i+.5)/10000).id(),1,Integer::sum);assertEquals(4000,counts.get("a"));assertEquals(4000,counts.get("b"));assertEquals(2000,counts.get("c"));}
 @Test void largerWeightIsNotAGuaranteedWinner(){var drops=List.of(d("common",1000),d("rare",1));assertEquals("rare",RewardRoll.choose(drops,Math.nextDown(1.)).id());assertEquals("common",RewardRoll.choose(drops,0).id());}
 @Test void everyRollReturnsOneRewardNotAllGuaranteedEntries(){var drops=List.of(d("a",100),d("b",100));assertEquals("a",RewardRoll.choose(drops,0).id());assertEquals("b",RewardRoll.choose(drops,.5).id());}
 @Test void zeroWeightsNeverWin(){var drops=List.of(d("zero",0),d("ok",1),d("zero2",0));for(int i=0;i<100;i++)assertEquals("ok",RewardRoll.choose(drops,i/100.).id());}
 @Test void decimalWeightsWork(){var drops=List.of(d("a",.25),d("b",.75));assertEquals("a",RewardRoll.choose(drops,.24999).id());assertEquals("b",RewardRoll.choose(drops,.25).id());}
 @Test void emptyAndAllZeroPoolsCannotConsumeKey(){assertThrows(Exception.class,()->RewardRoll.choose(List.of(),0));assertThrows(Exception.class,()->RewardRoll.choose(List.of(d("zero",0)),0));}
 @Test void invalidWeightsAreRejected(){for(double weight:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY})assertThrows(Exception.class,()->RewardRoll.choose(List.of(d("bad",weight)),.5));}
 @Test void invalidRandomEndpointsAreRejected(){for(double random:new double[]{-.1,1,Double.NaN,Double.POSITIVE_INFINITY})assertThrows(Exception.class,()->RewardRoll.choose(List.of(d("a",1)),random));}
 @Test void lastFractionStillSelectsLastReward(){assertEquals("last",RewardRoll.choose(List.of(d("first",1),d("last",1)),Math.nextDown(1.)).id());}
 @Test void validKeySignatureMatchesOnlyItsPlacement()throws Exception{var auth=KeyAuth.load(data);UUID a=UUID.randomUUID(),b=UUID.randomUUID();assertTrue(auth.matches(a,a.toString(),auth.sign(a)));assertFalse(auth.matches(b,a.toString(),auth.sign(a)));assertFalse(auth.matches(b,b.toString(),auth.sign(a)));}
 @Test void secretSurvivesRestart()throws Exception{var first=KeyAuth.load(data);UUID id=UUID.randomUUID();assertEquals(first.sign(id),KeyAuth.load(data).sign(id));}
 @Test void keysFromDifferentServersDoNotMatch()throws Exception{Path b=data.resolve("other");Files.createDirectories(b);var first=KeyAuth.load(data);var second=KeyAuth.load(b);UUID id=UUID.randomUUID();assertFalse(first.matches(id,id.toString(),second.sign(id)));}
 @Test void missingOrTamperedTagCannotAuthorize()throws Exception{var auth=KeyAuth.load(data);UUID id=UUID.randomUUID();assertFalse(auth.matches(id,null,null));assertFalse(auth.matches(id,id.toString(),"forged"));assertFalse(auth.matches(id,id.toString(),"x".repeat(500)));}
 @Test void secretLengthAndCorruptionAreRejected()throws Exception{assertThrows(Exception.class,()->new KeyAuth(new byte[31]));Files.writeString(data.resolve("key-secret.txt"),"corrupt");assertThrows(Exception.class,()->KeyAuth.load(data));}
 @Test void symlinkSecretIsRefused()throws Exception{Path outside=data.resolve("outside");Files.writeString(outside,Base64.getEncoder().encodeToString(new byte[32]));Files.createSymbolicLink(data.resolve("key-secret.txt"),outside);assertThrows(Exception.class,()->KeyAuth.load(data));}
 @Test void missingPreviouslyInitializedSecretIsNotSilentlyReplaced()throws Exception{KeyAuth.load(data);Files.delete(data.resolve("key-secret.txt"));assertThrows(Exception.class,()->KeyAuth.load(data));assertFalse(Files.exists(data.resolve("key-secret.txt")));}
 @Test void suppliedSecretIsDefensivelyCopied()throws Exception{byte[] bytes=new byte[32];var auth=new KeyAuth(bytes);UUID id=UUID.randomUUID();String before=auth.sign(id);bytes[0]=42;assertEquals(before,auth.sign(id));}
 @Test void keyAmountDefaultsToOneAndHasLimits(){assertEquals(1,CrateService.count(new String[0],-1));assertEquals(64,CrateService.count(new String[]{"64"},0));for(String count:List.of("0","-1","65","1.5","abc"))assertThrows(Exception.class,()->CrateService.count(new String[]{count},0));}
}
