package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import static org.junit.jupiter.api.Assertions.*;

class MessagesTest {
    @TempDir Path temp;
    Path defaults()throws Exception {Path p=temp.resolve("messages.yml");try(var in=getClass().getResourceAsStream("/messages.yml")){Files.copy(Objects.requireNonNull(in),p,StandardCopyOption.REPLACE_EXISTING);}return p;}
    @AfterEach void reset()throws Exception {Messages.load(defaults());}
    @Test void placeholdersAreNeverSmallCappedOrReparsed()throws Exception {
        Path file=defaults();var y=ContentPacks.readYaml(file);y.set("test.message","&dZażółć {0} {1}");Files.writeString(file,y.saveToString());Messages.load(file);
        String value=Messages.get("test.message","HorusMC:VIP","{0}");assertTrue(value.contains("HorusMC:VIP {0}"));assertFalse(value.contains("ż"));assertTrue(value.startsWith("&d"));
    }
    @Test void commandsRemainCopyable() { assertTrue(Messages.smallCaps("Uzycie: /mi texturepack").endsWith("/mi texturepack")); }
    @Test void whitePurpleDefaultsAndStyleCanBeDisabled()throws Exception {
        Path f=defaults();var y=ContentPacks.readYaml(f);y.set("test.color","&aTekst &dAkcent &fBialy");Files.writeString(f,y.saveToString());Messages.load(f);assertFalse(Messages.get("test.color").contains("&a"));
        y.set("style.white-purple",false);y.set("style.small-caps",false);Files.writeString(f,y.saveToString());Messages.load(f);assertEquals("&aTekst &dAkcent &fBialy",Messages.get("test.color"));
    }
    @Test void reloadKeepsUserTextAndAddsNewKeys()throws Exception {
        Path p=temp.resolve("messages.yml");Files.writeString(p,"prefix: '[CUSTOM] '\n");Messages.load(p);assertTrue(Messages.get("prefix").contains("ᴄᴜꜱᴛᴏᴍ"));assertFalse(Messages.get("chests.building").equals("chests.building"));
        assertTrue(ContentPacks.readYaml(p).getString("prefix").contains("CUSTOM"));
    }
    @Test void everyMessageKeyInSourcesExistsInDefaultFile()throws Exception {
        var yaml=ContentPacks.readYaml(defaults());Path sources=Path.of("src/main/java/pl/mosaicchests");
        Pattern pattern=Pattern.compile("Messages\\.get\\(\"([^\"]+)\"");
        try(var paths=Files.list(sources)){for(Path p:paths.filter(f->f.toString().endsWith(".java")).toList()){
            Matcher matcher=pattern.matcher(Files.readString(p));while(matcher.find())assertTrue(yaml.isString(matcher.group(1)),p+": "+matcher.group(1));
        }}
    }
    @Test void malformedYamlIsNotSilentlyIgnored()throws Exception {
        Path p=temp.resolve("messages.yml");Files.writeString(p,"broken: [unterminated");assertThrows(Exception.class,()->Messages.load(p));
    }
    @Test void noPolishDiacriticsAfterSmallCaps() {
        String s=Messages.smallCaps("ĄąĆćĘęŁłŃńÓóŚśŹźŻż");assertFalse(s.matches(".*[ĄąĆćĘęŁłŃńÓóŚśŹźŻż].*"));
    }
}
