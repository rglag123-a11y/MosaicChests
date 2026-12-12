package pl.mosaicchests;

/** Stateful, tick-based fluid. The leading edge moves DOWN at a bounded speed, independently of lid speed. */
final class InfernalMotion {
    static final double FLOW_PER_TICK=.014, DRAIN_PER_TICK=.018, RIM_Y=.125;
    record State(double level,double length,double gap,double reveal,double rods,boolean fed) {
        static State empty(){return new State(0,0,0,0,0,false);}
        boolean fluid(){return level>1e-5||length-gap>1e-5;}
        boolean fullEffects(){return fluid()||reveal>1e-5;}
    }
    static double maximumLength(double scale,double hover){
        if(!Double.isFinite(scale)||scale<=0||!Double.isFinite(hover)||hover<0)throw new IllegalArgumentException("fluid dimensions");
        return RIM_Y+.5+hover/scale-.012;
    }
    static double approach(double value,double target,double amount){return value<target?Math.min(target,value+amount):Math.max(target,value-amount);}
    static State advance(State old,double progress,boolean openingOrHeld,boolean nearby,int ticks,double maximum){
        if(!Double.isFinite(progress)||progress<0||progress>1||ticks<1||ticks>20||!Double.isFinite(maximum)||maximum<=0)throw new IllegalArgumentException("infernal state");
        State s=old;
        // One-tick integration makes a 2/5/10-tick engine interval consistent at a fixed target.
        for(int tick=0;tick<ticks;tick++){
            double target=openingOrHeld?InfernoMotion.smooth((progress-.12)/.48):0;
            double level=approach(s.level(),target,openingOrHeld?.04:.035);
            boolean fed=openingOrHeld&&progress>.55&&level>=.94;
            double length=s.length(),gap=s.gap();
            if(fed){length=Math.min(maximum,length+FLOW_PER_TICK);gap=Math.max(0,gap-DRAIN_PER_TICK);}
            else if(length-gap>1e-7){length=Math.min(maximum,length+FLOW_PER_TICK);gap=Math.min(length,gap+DRAIN_PER_TICK);if(length-gap<1e-7){length=0;gap=0;}}
            double reveal=approach(s.reveal(),fed&&length>.07?1:0,.065);
            double rods=approach(s.rods(),nearby||progress>1e-5?1:0,.08);
            s=new State(level,length,gap,reveal,rods,fed);
        }
        return s;
    }
    static double bite(double ticks,double reveal){return (Math.sin(ticks*.41)+1)*.5*reveal;}
}
