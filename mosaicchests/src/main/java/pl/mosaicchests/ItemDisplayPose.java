package pl.mosaicchests;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ItemDisplayPose {
    static Quaternionf compensation(){return new Quaternionf(0,1,0,0);}
    static Transformation local(double scale,Vector3f offset,Vector3f size,Quaternionf rotation,double yaw){
        var turn=new Quaternionf().rotationY((float)Math.toRadians(-yaw));
        var worldOffset=turn.transform(new Vector3f(offset)).mul((float)scale);
        return new Transformation(worldOffset,turn.mul(new Quaternionf(rotation)),new Vector3f(size).mul((float)scale),compensation());
    }
}
