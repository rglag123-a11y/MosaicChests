package pl.mosaicchests;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class RouletteMath {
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
