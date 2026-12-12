package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InventoryPlanTest {
 ItemStack stack(Material kind,int amount,int max){
  ItemStack item=mock(ItemStack.class);AtomicInteger count=new AtomicInteger(amount);
  when(item.getType()).thenReturn(kind);when(item.getAmount()).thenAnswer(i->count.get());doAnswer(i->{count.set(i.getArgument(0));return null;}).when(item).setAmount(anyInt());
  when(item.getMaxStackSize()).thenReturn(max);when(item.isSimilar(any())).thenAnswer(i->{ItemStack other=i.getArgument(0);return other!=null&&other.getType()==kind;});
  when(item.clone()).thenAnswer(i->stack(kind,count.get(),max));return item;
 }
 ItemStack key(int n){return stack(Material.TRIPWIRE_HOOK,n,64);}ItemStack reward(int n){return stack(Material.DIAMOND,n,64);}
 @Test void emptySlotReceivesRewardAndExactlyOneKeyIsConsumed(){var original=new ItemStack[]{key(5),null};var result=InventoryPlan.exchange(original,0,reward(3));assertEquals(4,result[0].getAmount());assertEquals(3,result[1].getAmount());assertEquals(5,original[0].getAmount());assertNull(original[1]);}
 @Test void finalKeyFreesItsSlotForReward(){var original=new ItemStack[]{key(1)};var result=InventoryPlan.exchange(original,0,reward(64));assertEquals(Material.DIAMOND,result[0].getType());assertEquals(64,result[0].getAmount());assertEquals(1,original[0].getAmount());}
 @Test void fullInventoryLeavesKeyAndItemsUntouched(){var original=new ItemStack[]{key(2),stack(Material.STONE,64,64)};assertNull(InventoryPlan.exchange(original,0,reward(1)));assertEquals(2,original[0].getAmount());assertEquals(64,original[1].getAmount());}
 @Test void existingStackCanAcceptRewardWithoutEmptySlot(){var original=new ItemStack[]{key(2),reward(60)};var result=InventoryPlan.exchange(original,0,reward(4));assertEquals(1,result[0].getAmount());assertEquals(64,result[1].getAmount());assertEquals(60,original[1].getAmount());}
 @Test void overflowFailsWholePlanRatherThanLosingRemainder(){var original=new ItemStack[]{key(2),reward(63)};assertNull(InventoryPlan.exchange(original,0,reward(2)));assertEquals(63,original[1].getAmount());assertEquals(2,original[0].getAmount());}
 @Test void rewardCanSplitAcrossExistingAndNewStack(){var original=new ItemStack[]{key(2),reward(60),null};var result=InventoryPlan.exchange(original,0,reward(10));assertEquals(64,result[1].getAmount());assertEquals(6,result[2].getAmount());}
 @Test void nonStackableItemsUseFreeSlot(){var sword=stack(Material.DIAMOND_SWORD,1,1);var result=InventoryPlan.exchange(new ItemStack[]{key(1)},0,sword);assertEquals(Material.DIAMOND_SWORD,result[0].getType());assertEquals(1,result[0].getAmount());}
 @Test void nonStackableRewardDoesNotMergeIntoAnotherSword(){var sword=stack(Material.DIAMOND_SWORD,1,1);assertNull(InventoryPlan.exchange(new ItemStack[]{key(2),sword},0,sword));}
 @Test void nullAirAndZeroAmountAreEmpty(){assertTrue(InventoryPlan.empty(null));assertTrue(InventoryPlan.empty(stack(Material.AIR,1,64)));assertTrue(InventoryPlan.empty(reward(0)));}
 @Test void invalidKeySlotsAreRejected(){assertThrows(Exception.class,()->InventoryPlan.exchange(new ItemStack[]{key(1)},-1,reward(1)));assertThrows(Exception.class,()->InventoryPlan.exchange(new ItemStack[]{null},0,reward(1)));}
 @Test void invalidOverstackedRewardIsRejected(){assertThrows(Exception.class,()->InventoryPlan.exchange(new ItemStack[]{key(1)},0,reward(65)));}
 @Test void addDoesNotMutateOriginalRewardOrInventory(){var item=reward(4);var inv=new ItemStack[]{null};var result=InventoryPlan.add(inv,item);assertNull(inv[0]);assertEquals(4,item.getAmount());result[0].setAmount(2);assertEquals(4,item.getAmount());}
 ItemStack distinctMetadata(){var item=reward(10);when(item.isSimilar(any())).thenReturn(false);when(item.clone()).thenAnswer(i->distinctMetadata());return item;}
 @Test void sameMaterialWithDifferentMetadataDoesNotMerge(){assertNull(InventoryPlan.exchange(new ItemStack[]{key(2),distinctMetadata()},0,reward(1)));}
 @Test void aKeyRewardStillConsumesOneThenAddsExactlyRewardAmount(){var result=InventoryPlan.exchange(new ItemStack[]{key(5)},0,key(2));assertEquals(6,result[0].getAmount());}
 @Test void planAllRewardsPreventsFullInventoryRerollFishing(){var before=new ItemStack[]{key(2),reward(60)};assertNotNull(InventoryPlan.exchange(before,0,reward(1)));assertNull(InventoryPlan.exchange(before,0,stack(Material.EMERALD,1,64)));assertEquals(2,before[0].getAmount());}
}
