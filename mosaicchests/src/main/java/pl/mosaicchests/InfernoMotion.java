package pl.mosaicchests;

final class InfernoMotion {
    record Frame(double flameWidth,double flameHeight,double flameY,double skullScale,double skullY,double skullYaw,double skullPitch) {}
    static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    static double previewVisibility(double progress){return smooth((progress-.20)/.5);}
}
