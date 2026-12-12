package pl.mosaicchests;

/** Tick-based, deterministic and reversible animation. Client interpolation fills gaps between updates. */
final class LuckyMotion {
    record State(double progress,double yaw,double phase,boolean open) {
        State {if(!LuckyContent.finite(progress,0,1)||!Double.isFinite(yaw)||!LuckyContent.finite(phase,0,1))throw new IllegalArgumentException(Messages.get("lucky.invalid-motion"));}
        static State closed(double yaw){return new State(0,wrap(yaw),0,false);}
        State step(LuckyContent.Definition d,double nearestDistanceSquared,int ticks) {
            if(ticks<1||ticks>20)throw new IllegalArgumentException(Messages.get("lucky.invalid-step"));
            double range=open?d.closeRadius():d.radius();
            boolean nextOpen=Double.isFinite(nearestDistanceSquared)&&nearestDistanceSquared>=0&&nearestDistanceSquared<=range*range;
            double next=nextOpen?Math.min(1,progress+(double)ticks/d.openTicks()):Math.max(0,progress-(double)ticks/d.closeTicks());
            return new State(next,wrap(yaw+d.degreesPerTick()*ticks),(phase+(double)ticks/d.bobPeriod())%1,nextOpen);
        }
        double eased(){return progress*progress*(3-2*progress);}
        double bob(LuckyContent.Definition d){return Math.sin(phase*2*Math.PI)*d.bobHeight();}
        double lidOffset(LuckyContent.Definition d){return bob(d)+eased()*d.lift()*d.scale();}
        double coreOffset(LuckyContent.Definition d){return bob(d)+eased()*d.coreLift()*d.scale();}
    }
    static double wrap(double v){return (v%360+360)%360;}
}
