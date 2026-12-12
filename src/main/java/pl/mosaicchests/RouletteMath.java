package pl.mosaicchests;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Presentation only. The reward is selected once by RewardRoll before this timeline is constructed. */
final class RouletteMath {
    static final int START=4, STOP=52, TAPE_SIZE=61, CENTER_SLOT=13;
    static int center(int elapsed,int duration){
        if(duration<1)throw new IllegalArgumentException("duration");
        double t=Math.max(0,Math.min(1,(double)elapsed/duration)),eased=1-Math.pow(1-t,3);
        return START+(int)Math.floor((STOP-START)*eased);
    }
    static String percent(double weight,double total){
        if(!Double.isFinite(weight)||weight<0||!Double.isFinite(total)||total<0||weight>total)throw new IllegalArgumentException("weight");
        if(weight==0||total==0)return "0";double value=weight/total*100;
        if(value<.0001)return "<0.0001";
        return BigDecimal.valueOf(value).setScale(4,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    static final class Completion {
        private boolean announced,ended;
        boolean announce(){if(announced)return false;announced=true;return true;}
        boolean end(){if(ended)return false;ended=true;return true;}
        boolean ended(){return ended;}
    }
}
