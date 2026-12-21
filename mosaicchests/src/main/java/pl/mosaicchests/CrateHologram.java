package pl.mosaicchests;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

final class CrateHologram {
    record Options(boolean on,double height,List<String> lines,List<String> disabled,float scale,boolean background,boolean shadow){
        static final Options DEFAULT=new Options(true,1.0,
            List.of("<gradient:{kolor}:{kolor2}><bold>{ikona} {nazwa} {ikona}</bold></gradient>","&7ᴘᴘᴍ &8» &fᴏᴛᴡᴏʀᴢ  &8|  &7ʟᴘᴍ &8» &fᴘᴏᴅɢʟᴀᴅ"),
            List.of("&#F87171✖ ᴡʏʟᴀᴄᴢᴏɴᴀ"),1f,false,true);
        static Options read(ConfigurationSection c){
            if(c==null)return DEFAULT;var s=c.getConfigurationSection("hologram");if(s==null)return DEFAULT;
            double h=s.isDouble("wysokosc")||s.isInt("wysokosc")?s.getDouble("wysokosc"):DEFAULT.height();
            double scale=s.isDouble("skala")||s.isInt("skala")?s.getDouble("skala"):DEFAULT.scale();
            return new Options(s.getBoolean("wlaczony",DEFAULT.on()),Double.isFinite(h)?Math.max(0,Math.min(5,h)):DEFAULT.height(),
                s.isList("linie")?s.getStringList("linie"):DEFAULT.lines(),s.isList("wylaczona")?s.getStringList("wylaczona"):DEFAULT.disabled(),
                (float)(Double.isFinite(scale)?Math.max(.2,Math.min(4,scale)):DEFAULT.scale()),s.getBoolean("tlo",DEFAULT.background()),s.getBoolean("cien",DEFAULT.shadow()));
        }
    }
    private final MosaicChests plugin;private final UUID location;private final Location at;private final double viewDistance;private final Options options;
    private TextDisplay display;private boolean dirty=true;
    CrateHologram(MosaicChests plugin,UUID location,LuckyContent.Definition d,double viewDistance,Location origin,Options options){
        this.plugin=plugin;this.location=location;this.viewDistance=viewDistance;this.options=options;
        at=origin.clone().add(0,d.scale()*.5+d.bobHeight()+options.height(),0);
    }
    void refresh(){dirty=true;}
    void close(){if(display!=null){display.remove();display=null;}}

    Component text(){
        if(!options.on()||plugin.crates==null)return null;var c=plugin.crates.files.find(location);if(c==null)return null;
        var k=Wyglad.kolory(c.category());long rewards=c.drops().stream().filter(d->d.weight()>0).count();
        Map<String,Object> ph=Map.of("nazwa",Wyglad.nazwa(c),"nagrody",rewards);
        List<String> lines=new ArrayList<>(c.hologram()!=null?c.hologram():options.lines());if(!c.enabled())lines.addAll(options.disabled());
        if(lines.isEmpty())return null;
        var out=Component.text();for(int i=0;i<lines.size();i++){if(i>0)out.append(Component.newline());out.append(Tekst.render(lines.get(i),k,ph));}
        return out.build();
    }
    void tick(){
        if(!dirty&&display!=null&&display.isValid())return;
        Component text;try{text=text();}catch(RuntimeException e){text=null;}
        dirty=false;
        if(text==null){close();return;}
        if(display!=null&&display.isValid()){display.text(text);return;}
        close();final Component shown=text;
        try{
            display=Objects.requireNonNull(at.getWorld()).spawn(at,TextDisplay.class,it->{
                it.setPersistent(false);it.setGravity(false);it.setInvulnerable(true);it.setSilent(true);
                it.text(shown);it.setBillboard(Display.Billboard.CENTER);it.setAlignment(TextDisplay.TextAlignment.CENTER);
                it.setShadowed(options.shadow());it.setSeeThrough(false);if(!options.background())it.setBackgroundColor(Color.fromARGB(0,0,0,0));
                it.setBrightness(new Display.Brightness(15,15));it.setViewRange((float)(viewDistance/64));it.setLineWidth(400);
                it.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(options.scale()),new Quaternionf()));
            });
        }catch(RuntimeException e){display=null;var log=plugin.getLogger();if(log!=null)log.fine("MosaicChests hologram: "+e);}
    }
}
