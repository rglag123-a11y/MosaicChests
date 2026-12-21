package pl.mosaicchests;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

final class Messages {
    private record Bundle(Map<String,String> values, boolean smallCaps, boolean palette) {}
    private static volatile Bundle bundle = defaults();
    private static Bundle defaults() {
        try(var in=Objects.requireNonNull(Messages.class.getResourceAsStream("/messages.yml"))) {
            var yaml=new YamlConfiguration();yaml.load(new InputStreamReader(in,StandardCharsets.UTF_8));return snapshot(yaml);
        } catch(Exception e){throw new ExceptionInInitializerError(e);}
    }
    private static Bundle snapshot(YamlConfiguration y) {
        Map<String,String> values=new HashMap<>();
        for(String key:y.getKeys(true)){if(y.isString(key))values.put(key,y.getString(key));else if(y.isList(key))values.put(key,String.join("\n",y.getStringList(key)));}
        return new Bundle(Map.copyOf(values),y.getBoolean("style.small-caps"),y.getBoolean("style.white-purple"));
    }
    static void load(Path file)throws Exception {
        var y=ContentPacks.readYaml(file);
        try(var in=Objects.requireNonNull(Messages.class.getResourceAsStream("/messages.yml"))) {
            var defaults=new YamlConfiguration();defaults.load(new InputStreamReader(in,StandardCharsets.UTF_8));
            y.setDefaults(defaults);y.options().copyDefaults(true);
            SafeFiles.atomicWrite(file,y.saveToString());
        }
        bundle=snapshot(y);
    }

    static String raw(String key){return bundle.values.get(key);}
    static String get(String key,Object...args) {
        Bundle b=bundle;String value=b.values.get(key);
        if(value==null)return key;
        if(b.palette)value=value.replaceAll("(?i)&[0-9a-ce]","&f");
        if(b.smallCaps)value=smallCaps(value);
        Matcher m=Pattern.compile("\\{([0-9]+)}").matcher(value);StringBuilder out=new StringBuilder();
        while(m.find()){int i=Integer.parseInt(m.group(1));m.appendReplacement(out,Matcher.quoteReplacement(i<args.length?Objects.toString(args[i],""):m.group()));}
        m.appendTail(out);return out.toString();
    }
    static String smallCaps(String text) {
        String ascii=Normalizer.normalize(text.replace('ł','l').replace('Ł','L'),Normalizer.Form.NFD).replaceAll("\\p{M}","");
        String plain="abcdefghijklmnopqrstuvwxyz",caps="ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘqʀꜱᴛᴜᴠᴡxʏᴢ";
        StringBuilder out=new StringBuilder();boolean command=false,boundary=true;
        for(int i=0;i<ascii.length();i++) {
            char c=ascii.charAt(i);
            if(c=='\n'||c=='|')command=false;
            if(c=='/'&&boundary)command=true;

            if(c=='&'&&i+7<ascii.length()&&ascii.charAt(i+1)=='#'&&ascii.substring(i+2,i+8).matches("[0-9A-Fa-f]{6}")){out.append(ascii,i,i+8);i+=7;boundary=true;continue;}
            if(c=='&'&&i+1<ascii.length()){out.append(c).append(ascii.charAt(++i));boundary=true;continue;}
            if(c=='<'){int end=ascii.indexOf('>',i);if(end>i+1&&ascii.indexOf('<',i+1)>end||end>i+1&&ascii.indexOf('<',i+1)<0){out.append(ascii,i,end+1);i=end;boundary=true;continue;}}
            if(c=='{'){int end=ascii.indexOf('}',i);if(end>=0){out.append(ascii,i,end+1);i=end;boundary=false;continue;}}
            if(c=='%'){int end=ascii.indexOf('%',i+1);if(end>i+1&&ascii.substring(i+1,end).matches("[A-Za-z0-9_]+")){out.append(ascii,i,end+1);i=end;boundary=false;continue;}}
            int index=plain.indexOf(Character.toLowerCase(c));out.append(!command&&index>=0?caps.charAt(index):c);
            boundary=Character.isWhitespace(c);
        }
        return out.toString();
    }

    static final List<String> OLD_CONFIG=List.of("wyglad.rzadkosci","wyglad.ruletka","wyglad.przyciski","wyglad.ogloszenia","roulette.result-hold-ticks",
        "wyglad.skrzynie.gold.szklo","wyglad.skrzynie.gold.szklo2","wyglad.skrzynie.epicka.szklo","wyglad.skrzynie.epicka.szklo2","wyglad.skrzynie.legendarna.szklo","wyglad.skrzynie.legendarna.szklo2","wyglad.skrzynie.mityczna.szklo","wyglad.skrzynie.mityczna.szklo2","wyglad.skrzynie.astralna.szklo","wyglad.skrzynie.astralna.szklo2","wyglad.skrzynie.glebinowa.szklo","wyglad.skrzynie.glebinowa.szklo2","wyglad.skrzynie.sloneczna.szklo","wyglad.skrzynie.sloneczna.szklo2","wyglad.domyslna.szklo","wyglad.domyslna.szklo2");
    static final List<String> OLD_MESSAGES=List.of("wyglad.wersja","wyglad.rzadkosc","wyglad.ruletka","wyglad.tytul","wyglad.czat.wygrana","wyglad.czat.ogloszenie","wyglad.menu.animacja-opis","wyglad.klucz","wyglad.menu.info-nazwa","wyglad.menu.info-opis","wyglad.menu.info-wylaczona",
        "chests.size-upgraded","chests.started","lucky.placed","lucky.placed-line","crates.give-full","crates.received","crates.disabled","crates.need-key","crates.won",
        "menus.preview-title","menus.chance","menus.weight","menus.inactive-drop","menus.filler","menus.close","menus.preview-info","menus.preview-disabled","menus.spin-title",
        "menus.top-marker","menus.bottom-marker","menus.open-animated","menus.open-instant","menus.animation-disabled","menus.cannot-open","menus.too-far",
        "chests.help","chests.usage","lucky.usage","lucky.list","lucky.removed","lucky.console-id","lucky.unknown-definition","lucky.definition-in-use","lucky.invalid-store",
        "crates.help","crates.placed","crates.placed-line","crates.saved","crates.edit-usage","crates.give-usage","crates.giveall-usage","crates.name-used","crates.invalid-rows","crates.inactive","crates.look-restored");
    static boolean prune(Path p,List<String> keys)throws Exception {
        if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))return false;
        var y=ContentPacks.readYaml(p);boolean changed=false;
        for(String key:keys)if(y.contains(key,true)){y.set(key,null);changed=true;}
        if(changed)SafeFiles.atomicWrite(p,y.saveToString());
        return changed;
    }

    static YamlConfiguration file(JavaPlugin plugin,String name)throws Exception {
        Path p=plugin.getDataFolder().toPath().resolve(name);
        if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS))plugin.saveResource(name,false);
        try(var in=Objects.requireNonNull(plugin.getResource(name))) {return mergeFile(p,in);}
    }
    static YamlConfiguration mergeFile(Path p,InputStream defaults)throws Exception {
        var y=ContentPacks.readYaml(p);
        var d=new YamlConfiguration();d.load(new InputStreamReader(defaults,StandardCharsets.UTF_8));y.setDefaults(d);y.options().copyDefaults(true);
        SafeFiles.atomicWrite(p,y.saveToString());return y;
    }
}
