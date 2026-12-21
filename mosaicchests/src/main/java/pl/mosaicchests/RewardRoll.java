package pl.mosaicchests;
import java.util.*;

final class RewardRoll {
    static CrateFiles.Drop choose(List<CrateFiles.Drop> drops,double unit) {
        if(!Double.isFinite(unit)||unit<0||unit>=1)throw new IllegalArgumentException("random unit");
        double total=0;for(var d:drops){if(!Double.isFinite(d.weight())||d.weight()<0)throw new IllegalArgumentException("weight");total+=d.weight();}
        if(!Double.isFinite(total)||total<=0)throw new IllegalArgumentException(Messages.get("crates.no-drops"));
        double point=unit*total;CrateFiles.Drop last=null;
        for(var d:drops)if(d.weight()>0){last=d;point-=d.weight();if(point<0)return d;}
        return Objects.requireNonNull(last);
    }
}
