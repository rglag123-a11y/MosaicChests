package pl.mosaicchests;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Same model-space pivot for all lid vertices; rotates around a rear hinge, not its center. */
final class LuckyTransforms {
    static Transformation create(LuckyContent.Definition d,double yaw,int part,LuckyMotion.State state) {
        if(part<0||part>2)throw new IllegalArgumentException("part");
        Quaternionf turn=new Quaternionf().rotationY((float)Math.toRadians(-yaw));
        Vector3f translation=new Vector3f(0,(float)(part==2?state.coreOffset(d):part==1&&!d.hinged()?state.lidOffset(d):state.bob(d)),0);
        Quaternionf rotation=new Quaternionf(turn);
        if(part==1&&d.hinged()) {
            Quaternionf hinge=new Quaternionf().rotationX((float)Math.toRadians(state.eased()*d.lidAngle()));
            Vector3f pivot=new Vector3f(0,(float)d.hingeY(),(float)d.hingeZ());
            Vector3f correction=new Vector3f(pivot).sub(hinge.transform(new Vector3f(pivot))).mul((float)d.scale());
            turn.transform(correction);translation.add(correction);rotation.mul(hinge);
        }
        return new Transformation(translation,rotation,new Vector3f((float)d.scale()),ItemDisplayPose.compensation());
    }
    /** Conservative closed/open vertical radius, including the rear hinge's swept arc. */
    static double upperRadius(LuckyContent.Definition d) {
        return d.hinged()?d.scale()*(Math.abs(d.hingeY())+Math.hypot(.5+Math.abs(d.hingeY()),.5+Math.abs(d.hingeZ()))):d.scale()*(.5+d.lift());
    }
}
