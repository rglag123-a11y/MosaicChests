package pl.mosaicchests;

import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;

/** Do not restart client interpolation for an unchanged pose, especially during a full-open hold. */
final class DisplayUpdates {
    private static final float EPSILON=0.000001f;
    private static boolean rotation(Quaternionf a,Quaternionf b){
        return a.equals(b,EPSILON)||a.equals(new Quaternionf(-b.x,-b.y,-b.z,-b.w),EPSILON);
    }
    static boolean same(Transformation a,Transformation b){
        return a.getTranslation().equals(b.getTranslation(),EPSILON)&&a.getScale().equals(b.getScale(),EPSILON)
            &&rotation(a.getLeftRotation(),b.getLeftRotation())&&rotation(a.getRightRotation(),b.getRightRotation());
    }
    static boolean apply(Display display,Transformation target,int duration){
        if(duration<1||duration>20)throw new IllegalArgumentException("display interpolation duration");
        if(same(display.getTransformation(),target))return false;
        if(display.getInterpolationDuration()!=duration)display.setInterpolationDuration(duration);
        display.setInterpolationDelay(0);
        display.setTransformation(target);
        return true;
    }
}
