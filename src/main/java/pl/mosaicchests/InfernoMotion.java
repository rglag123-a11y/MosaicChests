package pl.mosaicchests;

/** Model transforms only: no particles, projectiles, fire blocks, light or damage. */
final class InfernoMotion {
    record Frame(double flameWidth,double flameHeight,double flameY,double skullScale,double skullY,double skullYaw,double skullPitch) {}
    static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    static Frame sample(double progress,double timeTicks) {
        if(!Double.isFinite(progress)||progress<0||progress>1||!Double.isFinite(timeTicks))throw new IllegalArgumentException("inferno motion");
        double p=smooth(progress),reveal=smooth((progress-.30)/.55);
        double eruption=Math.sin(Math.PI*p),height=(.45+1.15*eruption)*p;
        return new Frame((.48+.12*Math.sin(timeTicks*.14))*p,height,-.23+height/2,
            .78*reveal,-.20+1.35*p+.035*Math.sin(timeTicks*.09)*p,Math.sin(timeTicks*.035)*12,Math.sin(timeTicks*.06)*4);
    }
    static double previewVisibility(double progress){return smooth((progress-.20)/.5);}
}
