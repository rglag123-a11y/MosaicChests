package pl.mosaicchests;

import java.util.*;
import java.util.function.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Fifteen bounded visual entities maximum: eight native blaze items plus seven fluid/skull parts. No mobs, particles, block/liquid edits, damage or item drops. */
final class InfernalVisuals {
    enum Part {
        RODS("vanilla:blaze_rod"),ROD_1("vanilla:blaze_rod"),ROD_2("vanilla:blaze_rod"),ROD_3("vanilla:blaze_rod"),ROD_4("vanilla:blaze_rod"),ROD_5("vanilla:blaze_rod"),ROD_6("vanilla:blaze_rod"),ROD_7("vanilla:blaze_rod"),POOL("demon_pool"),LIP("demon_lip"),FALL_A("demon_fall"),FALL_B("demon_fall"),FALL_C("demon_fall"),HEAD("demon_head"),JAW("demon_jaw");
        final String model;Part(String model){this.model=model;}
        boolean rod(){return ordinal()<=ROD_7.ordinal();}
    }
    static final List<String> MODELS=List.of("demon_rods","demon_pool","demon_lip","demon_fall","demon_head","demon_jaw");
    private final LuckyContent.Definition definition;
    private final Function<String,ItemDisplay> spawner;private final Consumer<RuntimeException> warning;
    private final Map<Part,ItemDisplay> displays=new EnumMap<>(Part.class);
    private InfernalMotion.State state=InfernalMotion.State.empty();private long retryAfter;
    InfernalVisuals(MosaicChests plugin,LuckyContent.Definition d,double viewDistance,Location origin){
        this(d,id->Objects.requireNonNull(origin.getWorld()).spawn(origin,ItemDisplay.class,it->{
            it.setPersistent(false);it.setGravity(false);it.setInvulnerable(true);it.setSilent(true);
            it.setItemStack(id.equals("vanilla:blaze_rod")?new ItemStack(Material.BLAZE_ROD):plugin.makeItem(Objects.requireNonNull(plugin.items.get("mosaicchests:"+id)),1));
            it.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);it.setBillboard(Display.Billboard.FIXED);
            it.setBrightness(new Display.Brightness(15,15));it.setShadowRadius(0);it.setShadowStrength(0);
            it.setViewRange((float)(viewDistance/64));it.setDisplayWidth((float)(d.scale()*4));it.setDisplayHeight((float)(d.scale()*5));
            it.setInterpolationDelay(0);it.setInterpolationDuration(0);
            it.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(),ItemDisplayPose.compensation()));
        }),error->plugin.getLogger().warning(Messages.get("cinema.infernal-error",Objects.toString(error.getMessage(),"error"))));
    }
    InfernalVisuals(LuckyContent.Definition d,Function<String,ItemDisplay> spawner,Consumer<RuntimeException> warning){this.definition=d;this.spawner=spawner;this.warning=warning;}
    InfernalMotion.State state(){return state;}
    int size(){return displays.size();}
    void close(){displays.values().forEach(Entity::remove);displays.clear();state=InfernalMotion.State.empty();}
    private void sync(boolean rods,boolean full){
        for(Part part:Part.values()){
            boolean wanted=part.rod()?rods:full;var current=displays.get(part);
            if(current!=null&&(!wanted||!current.isValid())){current.remove();displays.remove(part);current=null;}
            if(wanted&&current==null)displays.put(part,Objects.requireNonNull(spawner.apply(part.model)));
        }
    }
    void tick(LuckyMotion.State motion,long clock,int interval,boolean nearby){
        state=InfernalMotion.advance(state,motion.progress(),motion.open(),nearby,interval,InfernalMotion.maximumLength(definition.scale(),definition.hover()));
        if(clock<retryAfter)return;
        try{
            sync(state.rods()>1e-5,state.fullEffects());
            for(var row:displays.entrySet())DisplayUpdates.apply(row.getValue(),pose(row.getKey(),definition,state,clock,motion.yaw()),interval);
        }catch(RuntimeException error){close();retryAfter=clock+100;warning.accept(error);}
    }
    static Transformation pose(Part part,LuckyContent.Definition d,InfernalMotion.State s,double clock,double yaw){
        Vector3f offset=new Vector3f(),size=new Vector3f(1);Quaternionf rotation=new Quaternionf();
        switch(part){
            case RODS,ROD_1,ROD_2,ROD_3,ROD_4,ROD_5,ROD_6,ROD_7->{
                int i=part.ordinal();double a=clock*.017+i*Math.PI/4;
                size.set((float)(.24*s.rods()));
                offset.set((float)(Math.cos(a)*.87),(float)(-.02+Math.sin(a*2+i*.18)*.12),(float)(Math.sin(a)*.80)).mul((float)s.rods());
                rotation.rotationYXZ((float)(-a+.2*Math.sin(clock*.023+i)),(float)(.09*Math.sin(a)),(float)(.12*Math.cos(a)));
            }
            case POOL->{offset.y=(float)(-.28+.40*s.level());size.set((float)s.level(),s.level()>1e-5?1:0,(float)s.level());}
            case LIP->{size.set((float)(s.fed()?InfernoMotion.smooth((s.level()-.9)/.1):0));}
            case FALL_A,FALL_B,FALL_C->{
                int index=part.ordinal()-Part.FALL_A.ordinal();double end=Math.max(0,s.length()-index*.035),top=Math.min(end,s.gap());
                offset.set(new float[]{-.29f,.04f,.30f}[index],(float)(InfernalMotion.RIM_Y-top),index==1?-.53f:-.45f);
                size.set(new float[]{.10f,.065f,.08f}[index],(float)Math.max(0,end-top),.035f);
            }
            case HEAD,JAW->{
                float scale=(float)(.68*s.reveal());size.set(scale);
                offset.set(0,(float)(.10+.64*s.reveal()+.015*Math.sin(clock*.07)*s.reveal()),-.02f);
                rotation.rotationYXZ((float)(Math.sin(clock*.035)*.12),(float)(Math.sin(clock*.04)*.025),0);
                if(part==Part.JAW){
                    double bite=InfernalMotion.bite(clock,s.reveal());
                    Vector3f jawPivot=new Vector3f(0,(float)(-2.3/16-.018*bite),(float)(.8/16)).mul(scale);
                    offset.add(rotation.transform(jawPivot));rotation.mul(new Quaternionf().rotationX((float)(-.29*bite)));
                }
            }
        }
        return ItemDisplayPose.local(d.scale(),offset,size,rotation,yaw);
    }
}
