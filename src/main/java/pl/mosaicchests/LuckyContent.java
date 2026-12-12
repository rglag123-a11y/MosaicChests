package pl.mosaicchests;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Declarative multipart display decorations. No inventory, mob AI, block replacement or rewards. */
record LuckyContent(Settings settings, Map<String,Definition> definitions) {
    static final LuckyContent EMPTY=new LuckyContent(defaults(),Map.of());
    LuckyContent { Objects.requireNonNull(settings);definitions=Map.copyOf(definitions); }
    record Settings(int tickInterval,int maxPlaced,double selectDistance,double viewDistance,
                    boolean spectators, boolean invisible, YamlConfiguration defaults) {
        Settings {
            if(defaults==null||!defaults.isInt("engine.retry-ticks")||defaults.getInt("engine.retry-ticks")<20||defaults.getInt("engine.retry-ticks")>12000||tickInterval<1||tickInterval>10||maxPlaced<1||maxPlaced>1000||!finite(selectDistance,1,32)||!finite(viewDistance,8,128))
                throw new IllegalArgumentException(Messages.get("lucky.invalid-settings"));
        }
    }
    record Definition(String id,String body,String lid,String core,double radius,double closeRadius,
                      int openTicks,int closeTicks,double degreesPerTick,double lift,double coreLift,double scale,
                      double hover,double bobHeight,int bobPeriod,int blockLight,int skyLight,
                      String animation,double lidAngle,double hingeY,double hingeZ,
                      boolean cycling,int holdTicks,int pauseTicks,boolean preview,int previewLimit,boolean inferno) {
        Definition {
            if(!Set.of("lift","hinge").contains(animation)||!finite(lidAngle,0,110)||!finite(hingeY,-1,1)||!finite(hingeZ,-1,1))throw new IllegalArgumentException(Messages.get("lucky.invalid-animation",id));
            if(holdTicks<1||holdTicks>12000||pauseTicks<1||pauseTicks>12000||previewLimit<1||previewLimit>6)throw new IllegalArgumentException(Messages.get("cinema.invalid-settings"));
            WorldContent.validId(id);WorldContent.validId(body);WorldContent.validId(lid);WorldContent.validId(core);
            if(new HashSet<>(List.of(body,lid,core)).size()!=3)throw new IllegalArgumentException(Messages.get("lucky.distinct-parts",id));
            if(!finite(radius,0.5,16)||!finite(closeRadius,radius,20)||openTicks<2||openTicks>1200||closeTicks<2||closeTicks>1200
                ||!finite(degreesPerTick,-12,12)||!finite(lift,0,2)||!finite(coreLift,0,2)||!finite(scale,0.1,3)
                ||!finite(hover,0,3)||!finite(bobHeight,0,0.5)||bobPeriod<20||bobPeriod>2400||blockLight<0||blockLight>15||skyLight<0||skyLight>15)
                throw new IllegalArgumentException(Messages.get("lucky.invalid-definition",id));
        }
        boolean hinged(){return animation.equals("hinge");}
        void validate(Map<String,PackItem> items) {
            if(inferno&&(!items.containsKey("mosaicchests:inferno_fire")||!items.containsKey("mosaicchests:inferno_skull")))throw new IllegalArgumentException(Messages.get("cinema.missing-effects"));
            if(inferno)for(String model:InfernalVisuals.MODELS)if(!items.containsKey("mosaicchests:"+model))throw new IllegalArgumentException(Messages.get("cinema.missing-effects"));
            if(OrnamentVisuals.supported(this))for(String model:OrnamentVisuals.MODELS)if(!items.containsKey("mosaicchests:"+model))throw new IllegalArgumentException(Messages.get("cinema.missing-effects"));
            for(String part:List.of(body,lid,core)) {
                var item=items.get(part);if(item==null||item.model().isBlank())throw new IllegalArgumentException(Messages.get("lucky.model-required",id,part));
            }
        }
    }
    static Settings read(Path data)throws Exception {
        var y=resource();Path p=data.resolve("chests.yml");
        if(Files.exists(p,LinkOption.NOFOLLOW_LINKS)) {var user=ContentPacks.readYaml(p);user.setDefaults(y);y=user;}
        return settings(y);
    }
    private static Settings defaults(){try{return settings(resource());}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    private static YamlConfiguration resource()throws Exception {
        var y=new YamlConfiguration();try(var in=Objects.requireNonNull(LuckyContent.class.getResourceAsStream("/chests.yml"))){y.load(new InputStreamReader(in,StandardCharsets.UTF_8));}return y;
    }
    private static Settings settings(YamlConfiguration y) {
        for(String key:List.of("engine.tick-interval","engine.max-placed"))if(!y.isInt(key))throw new IllegalArgumentException(Messages.get("lucky.integer-required",key));
        for(String key:List.of("engine.select-distance","engine.view-distance"))if(!(y.get(key) instanceof Number))throw new IllegalArgumentException(Messages.get("lucky.number-required",key));
        OrnamentVisuals.Options.read(y);
        return new Settings(y.getInt("engine.tick-interval"),y.getInt("engine.max-placed"),y.getDouble("engine.select-distance"),y.getDouble("engine.view-distance"),
            y.getBoolean("activation.include-spectators"),y.getBoolean("activation.include-invisible"),y);
    }
    static Definition parse(String ns,String local,ConfigurationSection c,Settings settings) {
        String id=ContentPacks.qualify(ns,local);var d=settings.defaults();
        for(String key:List.of("open-ticks","close-ticks","bob-period","light.block","light.sky","cycle.hold-open-ticks","cycle.closed-pause-ticks","preview.max-items"))
            if(c.contains(key)&&!c.isInt(key))throw new IllegalArgumentException(Messages.get("lucky.integer-required",id+"."+key));
        for(String key:List.of("open-radius","close-radius","rotation-degrees-per-tick","lid-lift","core-lift","scale","hover","bob-height","lid-angle","hinge-y","hinge-z"))
            if(c.contains(key)&&!(c.get(key) instanceof Number))throw new IllegalArgumentException(Messages.get("lucky.number-required",id+"."+key));
        for(String key:List.of("cycle.enabled","preview.enabled","inferno"))if(c.contains(key)&&!c.isBoolean(key))throw new IllegalArgumentException(Messages.get("cinema.invalid-settings"));
        return new Definition(id,ContentPacks.qualify(ns,c.getString("body-item","")),ContentPacks.qualify(ns,c.getString("lid-item","")),ContentPacks.qualify(ns,c.getString("core-item","")),
            c.getDouble("open-radius",d.getDouble("defaults.open-radius")),c.getDouble("close-radius",d.getDouble("defaults.close-radius")),
            c.getInt("open-ticks",d.getInt("defaults.open-ticks")),c.getInt("close-ticks",d.getInt("defaults.close-ticks")),
            c.getDouble("rotation-degrees-per-tick",d.getDouble("defaults.rotation-degrees-per-tick")),c.getDouble("lid-lift",d.getDouble("defaults.lid-lift")),
            c.getDouble("core-lift",d.getDouble("defaults.core-lift")),c.getDouble("scale",d.getDouble("defaults.scale")),
            c.getDouble("hover",d.getDouble("defaults.hover")),c.getDouble("bob-height",d.getDouble("defaults.bob-height")),c.getInt("bob-period",d.getInt("defaults.bob-period")),
            c.getInt("light.block",d.getInt("defaults.light.block")),c.getInt("light.sky",d.getInt("defaults.light.sky")),
            c.getString("animation","lift"),c.getDouble("lid-angle",82),c.getDouble("hinge-y",0.125),c.getDouble("hinge-z",0.3125),
            c.getBoolean("cycle.enabled",d.getBoolean("defaults.cycle.enabled",true)),c.getInt("cycle.hold-open-ticks",d.getInt("defaults.cycle.hold-open-ticks",60)),c.getInt("cycle.closed-pause-ticks",d.getInt("defaults.cycle.closed-pause-ticks",10)),
            c.getBoolean("preview.enabled",d.getBoolean("defaults.preview.enabled",true)),c.getInt("preview.max-items",d.getInt("defaults.preview.max-items",4)),c.getBoolean("inferno",false));
    }
    void validate(List<PackItem> items) {Map<String,PackItem> map=new HashMap<>();items.forEach(i->map.put(i.id(),i));definitions.values().forEach(d->d.validate(map));}
    static boolean finite(double v,double min,double max){return Double.isFinite(v)&&v>=min&&v<=max;}
}
