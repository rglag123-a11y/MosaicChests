package pl.mosaicchests;

import java.util.*;
import java.util.function.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Six bounded orbiting visual items, plus one low-opacity legendary glow. No drops, particles or block edits. */
final class OrnamentVisuals {
    static final List<String> MODELS=List.of("regal_ingot","regal_glow");
    record Options(boolean shards,boolean gold,boolean light,double intensity,double speed) {
        Options {if(!LuckyContent.finite(intensity,0,1)||!LuckyContent.finite(speed,.1,2))throw new IllegalArgumentException(Messages.get("cinema.ornament-settings"));}
        static Options read(ConfigurationSection y){
            for(String k:List.of("epic-shards","legendary-gold","legendary-light"))if(y.contains("ornaments."+k)&&!y.isBoolean("ornaments."+k))throw new IllegalArgumentException(Messages.get("cinema.ornament-settings"));
            for(String k:List.of("light-intensity","orbit-speed"))if(y.contains("ornaments."+k)&&!(y.get("ornaments."+k) instanceof Number))throw new IllegalArgumentException(Messages.get("cinema.ornament-settings"));
            return new Options(y.getBoolean("ornaments.epic-shards",true),y.getBoolean("ornaments.legendary-gold",true),y.getBoolean("ornaments.legendary-light",true),y.getDouble("ornaments.light-intensity",.45),y.getDouble("ornaments.orbit-speed",1));
        }
    }
    enum Part {ORBIT_0,ORBIT_1,ORBIT_2,ORBIT_3,ORBIT_4,ORBIT_5,LIGHT}
    private final LuckyContent.Definition definition;private final Options options;
    private final boolean epic,legendary;
    private final Function<Part,ItemDisplay> spawner;private final Consumer<RuntimeException> warning;
    private final Map<Part,ItemDisplay> displays=new EnumMap<>(Part.class);
    private double visibility,glow;private long retryAfter;
    static boolean supported(LuckyContent.Definition d){return Set.of("mosaicchests:epicka","mosaicchests:legendarna").contains(d.id());}
    OrnamentVisuals(MosaicChests plugin,LuckyContent.Definition d,double viewDistance,Location origin,Options options){
        this(d,options,part->Objects.requireNonNull(origin.getWorld()).spawn(origin,ItemDisplay.class,it->{
            it.setPersistent(false);it.setGravity(false);it.setInvulnerable(true);it.setSilent(true);
            ItemStack stack=d.id().equals("mosaicchests:epicka")&&part!=Part.LIGHT?new ItemStack(Material.AMETHYST_SHARD):plugin.makeItem(Objects.requireNonNull(plugin.items.get("mosaicchests:"+(part==Part.LIGHT?"regal_glow":"regal_ingot"))),1);
            it.setItemStack(stack);it.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);it.setBillboard(Display.Billboard.FIXED);
            it.setBrightness(new Display.Brightness(15,15));it.setShadowRadius(0);it.setShadowStrength(0);it.setViewRange((float)(viewDistance/64));
            it.setDisplayWidth((float)(d.scale()*4));it.setDisplayHeight((float)(d.scale()*4));it.setInterpolationDelay(0);it.setInterpolationDuration(0);
            it.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(),ItemDisplayPose.compensation()));
        }),error->plugin.getLogger().warning(Messages.get("cinema.ornament-error",Objects.toString(error.getMessage(),"error"))));
    }
    OrnamentVisuals(LuckyContent.Definition d,Options options,Function<Part,ItemDisplay> spawner,Consumer<RuntimeException> warning){
        definition=d;this.options=options;this.spawner=spawner;this.warning=warning;epic=d.id().equals("mosaicchests:epicka");legendary=d.id().equals("mosaicchests:legendarna");
    }
    int size(){return displays.size();}double glow(){return glow;}double visibility(){return visibility;}
    void close(){displays.values().forEach(Entity::remove);displays.clear();visibility=glow=0;}
    void tick(LuckyMotion.State motion,long clock,int interval,boolean nearby){
        visibility=InfernalMotion.approach(visibility,nearby||motion.progress()>1e-5?1:0,.08*interval);
        double target=legendary&&options.light()?InfernoMotion.smooth((motion.progress()-.58)/.42)*options.intensity():0;
        glow=InfernalMotion.approach(glow,target,.045*interval);
        if(clock<retryAfter)return;
        try{
            for(Part part:Part.values()){
                boolean wanted=part==Part.LIGHT?legendary&&options.light()&&glow>1e-5:((epic&&options.shards())||(legendary&&options.gold()))&&visibility>1e-5;
                ItemDisplay it=displays.get(part);
                if(it!=null&&(!wanted||!it.isValid())){it.remove();displays.remove(part);it=null;}
                if(wanted&&it==null){it=Objects.requireNonNull(spawner.apply(part));displays.put(part,it);}
                if(it!=null)DisplayUpdates.apply(it,pose(part,definition,epic,visibility,glow,clock,motion.yaw(),options.speed()),interval);
            }
        }catch(RuntimeException error){close();retryAfter=clock+100;warning.accept(error);}
    }
    static Transformation pose(Part part,LuckyContent.Definition d,boolean epic,double visibility,double glow,double clock,double yaw,double speed){
        Vector3f offset=new Vector3f(),size;Quaternionf rotation=new Quaternionf();
        if(part==Part.LIGHT){
            // A dim warm fan anchored inside the open chest, not a world-light source or screen bloom.
            double strength=Math.max(0,glow)*( .97+.03*Math.sin(clock*.035));
            offset.set(0,-.18f,0);size=new Vector3f((float)(.88*Math.sqrt(strength)),(float)(2.80*strength),(float)(.88*Math.sqrt(strength)));
        }else{
            double a=clock*.026*speed+part.ordinal()*Math.PI/3;double radius=epic?.86:.82;
            offset.set((float)(Math.cos(a)*radius),(float)(.08+Math.sin(a*2+part.ordinal()*.3)*.12),(float)(Math.sin(a)*radius*.92));
            rotation.rotationYXZ((float)(-a+.35*Math.sin(clock*.023+part.ordinal())),(float)(epic?.16*Math.sin(a):.10*Math.sin(a)),(float)(epic?.23*Math.cos(a):.08*Math.cos(a)));
            size=new Vector3f((float)((epic?.30:.44)*visibility));
        }
        return ItemDisplayPose.local(d.scale(),offset,size,rotation,yaw);
    }
}
