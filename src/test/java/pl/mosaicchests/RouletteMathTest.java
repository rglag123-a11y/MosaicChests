package pl.mosaicchests;
import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;
import static org.junit.jupiter.api.Assertions.*;
class RouletteMathTest {
 @Test void clampsTimeline(){assertEquals(4,RouletteMath.center(-1,100));assertEquals(4,RouletteMath.center(0,100));assertEquals(51,RouletteMath.center(99,100));assertEquals(52,RouletteMath.center(100,100));assertEquals(52,RouletteMath.center(10000,100));}
 @Test void everyFrameHasNineValidTapeEntries(){for(int duration=40;duration<=300;duration++)for(int t=0;t<=duration;t++){int c=RouletteMath.center(t,duration);assertTrue(c-4>=0&&c+4<RouletteMath.TAPE_SIZE);}}
 @Test void neverRunsBackwards(){for(int t=1;t<=300;t++)assertTrue(RouletteMath.center(t,300)>=RouletteMath.center(t-1,300));}
 @Test void slowsOverTime(){assertTrue(RouletteMath.center(25,100)-4>RouletteMath.center(50,100)-RouletteMath.center(25,100));assertTrue(RouletteMath.center(50,100)-RouletteMath.center(25,100)>52-RouletteMath.center(75,100));}
 @Test void winnerLandsInCenterSlot(){assertEquals(13,RouletteMath.CENTER_SLOT);assertEquals(52,RouletteMath.center(100,100));}
 @Test void percentagesAreRelativeWeights(){assertEquals("40",RouletteMath.percent(100,250));assertEquals("20",RouletteMath.percent(50,250));assertEquals("33.3333",RouletteMath.percent(1,3));}
 @Test void tinyNonzeroChanceIsNotShownAsZero(){assertEquals("<0.0001",RouletteMath.percent(1e-9,100));assertEquals("0",RouletteMath.percent(0,0));assertEquals("100",RouletteMath.percent(1,1));}
 @Test void badMathRejected(){assertThrows(Exception.class,()->RouletteMath.center(0,0));for(double d:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,11})assertThrows(Exception.class,()->RouletteMath.percent(d,10));}
 @Test void completionAnnouncesAndEndsOnceInEitherOrder(){var c=new RouletteMath.Completion();assertTrue(c.end());assertTrue(c.announce());assertFalse(c.end());assertFalse(c.announce());assertTrue(c.ended());var d=new RouletteMath.Completion();assertTrue(d.announce());assertTrue(d.end());assertFalse(d.announce());}
 @Test void defaultSettings(){var s=CrateMenus.Settings.read(new YamlConfiguration());assertTrue(s.enabled());assertEquals(100,s.duration());assertEquals(20,s.hold());assertTrue(s.sound());}
 @Test void invalidSettingsRejected(){for(String key:new String[]{"roulette.enabled","roulette.sound","roulette.duration-ticks","roulette.result-hold-ticks"}){var y=new YamlConfiguration();y.set(key,"wrong");assertThrows(Exception.class,()->CrateMenus.Settings.read(y));}assertThrows(Exception.class,()->new CrateMenus.Settings(true,39,20,true));assertThrows(Exception.class,()->new CrateMenus.Settings(true,301,20,true));assertThrows(Exception.class,()->new CrateMenus.Settings(true,100,-1,true));assertThrows(Exception.class,()->new CrateMenus.Settings(true,100,101,true));}
}
