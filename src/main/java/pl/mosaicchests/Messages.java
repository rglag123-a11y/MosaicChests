package pl.mosaicchests;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Immutable snapshot; async builders/importers never read mutable Bukkit configuration. */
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
        for(String key:y.getKeys(true))if(y.isString(key))values.put(key,y.getString(key));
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
    static String get(String key,Object...args) {
        Bundle b=bundle;String value=b.values.get(key);
        if(value==null)return key; // Missing keys remain diagnosable; no embedded fallback prose.
        if(b.palette)value=value.replaceAll("(?i)&[0-9a-ce]","&f");
        if(b.smallCaps)value=smallCaps(value);
        Matcher m=Pattern.compile("\\{([0-9]+)}").matcher(value);StringBuilder out=new StringBuilder();
        while(m.find()){int i=Integer.parseInt(m.group(1));m.appendReplacement(out,Matcher.quoteReplacement(i<args.length?Objects.toString(args[i],""):m.group()));}
        m.appendTail(out);return out.toString();
    }
    static String smallCaps(String text) {
        String ascii=Normalizer.normalize(text.replace('ł','l').replace('Ł','L'),Normalizer.Form.NFD).replaceAll("\\p{M}","");
        String plain="abcdefghijklmnopqrstuvwxyz",caps="ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘqʀꜱᴛᴜᴠᴡxʏᴢ";
        StringBuilder out=new StringBuilder();boolean command=false;
        for(int i=0;i<ascii.length();i++) {
            char c=ascii.charAt(i);
            if(c=='\n'||c=='|')command=false;
            if(c=='/'&&(i==0||Character.isWhitespace(ascii.charAt(i-1))))command=true;
            if(c=='&'&&i+1<ascii.length()){out.append(c).append(ascii.charAt(++i));continue;}
            if(c=='{'){int end=ascii.indexOf('}',i);if(end>=0){out.append(ascii,i,end+1);i=end;continue;}}
            int index=plain.indexOf(Character.toLowerCase(c));out.append(!command&&index>=0?caps.charAt(index):c);
        }
        return out.toString();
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
