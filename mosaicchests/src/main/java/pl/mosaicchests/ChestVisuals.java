package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.*;
import java.util.*;

final class ChestVisuals {
    private final MosaicChests plugin;private final LuckyStore.Entry entry;private final LuckyContent.Definition definition;
    private final double viewDistance;private final Location origin;
    private final List<ItemDisplay> loot=new ArrayList<>();
    private final InfernalVisuals infernal;
    private final OrnamentVisuals ornaments;
    private final CrateHologram hologram;
    private List<ItemStack> previous=List.of();private long nextRefresh;private boolean closed=true;
    ChestVisuals(MosaicChests plugin,LuckyStore.Entry e,LuckyContent.Definition d,double viewDistance,Location origin,OrnamentVisuals.Options options){this.plugin=plugin;entry=e;definition=d;this.viewDistance=viewDistance;this.origin=origin.clone();infernal=d.inferno()?new InfernalVisuals(plugin,d,viewDistance,this.origin):null;ornaments=OrnamentVisuals.supported(d)?new OrnamentVisuals(plugin,d,viewDistance,this.origin,options):null;
        hologram=new CrateHologram(plugin,e.id(),d,viewDistance,this.origin,CrateHologram.Options.read(plugin.getConfig()));}
    void refresh(){nextRefresh=0;hologram.refresh();}
    private void clearLoot(){loot.forEach(Entity::remove);loot.clear();previous=List.of();closed=true;}
    void close(){clearLoot();hologram.close();if(infernal!=null)infernal.close();if(ornaments!=null)ornaments.close();}
    private ItemDisplay spawn(ItemStack item,boolean fire){
        return Objects.requireNonNull(origin.getWorld()).spawn(origin,ItemDisplay.class,it->{
            it.setPersistent(false);it.setGravity(false);it.setInvulnerable(true);it.setSilent(true);it.setItemStack(item.clone());
            it.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);it.setBillboard(Display.Billboard.FIXED);
            it.setBrightness(new Display.Brightness(fire?15:definition.blockLight(),fire?15:definition.skyLight()));
            it.setShadowRadius(0);it.setShadowStrength(0);it.setViewRange((float)(viewDistance/64));it.setDisplayWidth((float)(definition.scale()*4));it.setDisplayHeight((float)(definition.scale()*5));
            it.setInterpolationDelay(0);it.setInterpolationDuration(0);
            it.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(),ItemDisplayPose.compensation()));
        });
    }
    private void synchronizeLoot()throws Exception {
        var items=definition.preview()?plugin.crates.previewItems(entry.id(),definition.previewLimit()):List.<ItemStack>of();
        if(items.equals(previous)&&loot.size()==items.size()&&loot.stream().allMatch(Entity::isValid))return;
        loot.forEach(Entity::remove);loot.clear();previous=List.of();
        try{for(var item:items)loot.add(spawn(item,false));previous=items.stream().map(ItemStack::clone).toList();}catch(RuntimeException error){loot.forEach(Entity::remove);loot.clear();throw error;}
    }
    private void transform(ItemDisplay display,Vector3f localOffset,Vector3f scale,Quaternionf localRotation,double yaw,int interval){
        DisplayUpdates.apply(display,ItemDisplayPose.local(definition.scale(),localOffset,scale,localRotation,yaw),interval);
    }
    void tick(LuckyMotion.State motion,long clock,int interval,boolean nearby){
        hologram.tick();
        if(infernal!=null)infernal.tick(motion,clock,interval,nearby);
        if(ornaments!=null)ornaments.tick(motion,clock,interval,nearby);
        if(motion.progress()<.00001){if(!closed)clearLoot();return;}
        boolean opening=closed;closed=false;
        if(opening||clock>=nextRefresh){
            nextRefresh=clock+40;
            try{synchronizeLoot();}
            catch(Exception error){plugin.getLogger().warning(Messages.get("cinema.preview-error",plugin.crates.label(entry.id()),Objects.toString(error.getMessage(),"error")));}
        }
        double visibility=InfernoMotion.previewVisibility(motion.progress());
        for(int i=0;i<loot.size();i++){
            int n=loot.size();double x=n==1?0:(i%2==0?-.19:.19),z=n<=2?0:(i/2-((n+1)/2-1)/2.0)*.25;
            double y=(definition.inferno()?.30:-.16)+.016*java.lang.Math.sin(clock*.07+i);
            transform(loot.get(i),new Vector3f((float)x,(float)y,(float)z),new Vector3f((float)(.22*visibility)),new Quaternionf().rotationY((float)java.lang.Math.toRadians(clock*.7+i*40)),motion.yaw(),interval);
        }
    }
}
