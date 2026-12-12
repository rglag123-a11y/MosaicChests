package pl.mosaicchests;
import org.bukkit.inventory.ItemStack;

/** A pure copy-and-plan step: no item is removed if the complete reward cannot fit. Storage slots only. */
final class InventoryPlan {
    static ItemStack[] copy(ItemStack[] input){var out=new ItemStack[input.length];for(int i=0;i<input.length;i++)out[i]=input[i]==null?null:input[i].clone();return out;}
    static boolean empty(ItemStack i){return i==null||i.getType()==org.bukkit.Material.AIR||i.getType()==org.bukkit.Material.CAVE_AIR||i.getType()==org.bukkit.Material.VOID_AIR||i.getAmount()<=0;}
    static ItemStack[] exchange(ItemStack[] original,int keySlot,ItemStack reward) {
        if(keySlot<0||keySlot>=original.length||empty(original[keySlot]))throw new IllegalArgumentException("key slot");
        var next=copy(original);var key=next[keySlot];if(key.getAmount()==1)next[keySlot]=null;else key.setAmount(key.getAmount()-1);
        return add(next,reward);
    }
    static ItemStack[] add(ItemStack[] original,ItemStack reward) {
        if(empty(reward)||reward.getAmount()>reward.getMaxStackSize())throw new IllegalArgumentException(Messages.get("crates.invalid-item"));
        var next=copy(original);int left=reward.getAmount();
        for(int i=0;i<next.length&&left>0;i++){var at=next[i];if(!empty(at)&&at.isSimilar(reward)){int room=Math.max(0,Math.min(at.getMaxStackSize(),reward.getMaxStackSize())-at.getAmount());int n=Math.min(room,left);at.setAmount(at.getAmount()+n);left-=n;}}
        for(int i=0;i<next.length&&left>0;i++)if(empty(next[i])){var stack=reward.clone();int n=Math.min(left,reward.getMaxStackSize());stack.setAmount(n);next[i]=stack;left-=n;}
        return left==0?next:null;
    }
}
