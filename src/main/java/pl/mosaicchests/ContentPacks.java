package pl.mosaicchests;
import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;import java.util.*;import java.io.*;
final class ContentPacks {
 static String qualify(String ns,String local){String id=local.contains(":")?local:ns+":"+local;WorldContent.validId(id);return id;}
 static YamlConfiguration readYaml(Path file)throws Exception{if(Files.isSymbolicLink(file)||!Files.isRegularFile(file)||Files.size(file)>2*1024*1024)throw new IOException(Messages.get("chests.invalid-assets",file));var y=new YamlConfiguration();y.load(file.toFile());return y;}
 static <T>T resolve(Map<String,T> map,String input){T exact=map.get(input);if(exact!=null)return exact;return map.get("mosaicchests:"+input);}
}
