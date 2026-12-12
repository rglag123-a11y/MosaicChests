package pl.mosaicchests;

/** Tick-accurate automatic opening loop; proximity hysteresis is independent of forced closing. */
final class ChestCycle {
    enum Phase { CLOSED, OPENING, HOLD, CLOSING, PAUSE }
    record State(Phase phase,int remaining,boolean nearby) {
        static State closed(){return new State(Phase.CLOSED,0,false);}
    }
    record Frame(State cycle,LuckyMotion.State motion) {}
    static Frame advance(State state,LuckyMotion.State motion,LuckyContent.Definition d,double distanceSquared,int ticks) {
        if(ticks<1||ticks>20)throw new IllegalArgumentException(Messages.get("lucky.invalid-step"));
        double radius=state.nearby()?d.closeRadius():d.radius();
        boolean near=Double.isFinite(distanceSquared)&&distanceSquared>=0&&distanceSquared<=radius*radius;
        if(!d.cycling())return new Frame(new State(near?Phase.HOLD:Phase.CLOSED,0,near),motion.step(d,distanceSquared,ticks));
        Phase phase=state.phase();int remaining=state.remaining();
        for(int i=0;i<ticks;i++) {
            if(!near){phase=Phase.CLOSED;remaining=0;motion=motion.step(d,Double.POSITIVE_INFINITY,1);continue;}
            if(phase==Phase.CLOSED)phase=Phase.OPENING;
            switch(phase) {
                case OPENING -> {motion=motion.step(d,0,1);if(motion.progress()>=1-1e-9){phase=Phase.HOLD;remaining=d.holdTicks();}}
                case HOLD -> {motion=motion.step(d,0,1);if(--remaining<=0)phase=Phase.CLOSING;}
                case CLOSING -> {motion=motion.step(d,Double.POSITIVE_INFINITY,1);if(motion.progress()<=1e-9){phase=Phase.PAUSE;remaining=d.pauseTicks();}}
                case PAUSE -> {motion=motion.step(d,Double.POSITIVE_INFINITY,1);if(--remaining<=0)phase=Phase.OPENING;}
                default -> throw new IllegalStateException("cycle");
            }
        }
        return new Frame(new State(phase,remaining,near),motion);
    }
}
