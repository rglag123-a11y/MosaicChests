package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.*;
import org.mockito.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** GUI/scheduler event harness. Not a live Paper or client test. */
class CrateMenusTest {
 CrateMenus.OpenAction opener;MosaicChests plugin;CrateMenus menus;Player player;UUID owner;InventoryView view;Inventory bottom;
 AtomicReference<Inventory> current;BukkitScheduler scheduler;BukkitTask task;AtomicReference<Runnable> tick;
 MockedStatic<Bukkit> bukkit;MockedConstruction<ItemStack> construction;
 Map<Inventory,Map<Integer,ItemStack>> slots=new IdentityHashMap<>();
 ItemStack item(){var item=mock(ItemStack.class);when(item.clone()).thenReturn(item);when(item.getType()).thenReturn(Material.DIAMOND);when(item.getAmount()).thenReturn(3);when(item.getMaxStackSize()).thenReturn(64);var meta=mock(ItemMeta.class);when(item.getItemMeta()).thenReturn(meta);return item;}
 Inventory inventory(InventoryHolder holder){var i=mock(Inventory.class);when(i.getHolder()).thenReturn(holder);var map=new HashMap<Integer,ItemStack>();slots.put(i,map);doAnswer(a->{map.put(a.getArgument(0),a.getArgument(1));return null;}).when(i).setItem(anyInt(),any());return i;}
 CrateFiles.Config config(){return new CrateFiles.Config("spawn",UUID.randomUUID(),"gold",true,"Spawn","TRIPWIRE_HOOK","Key",List.of(),List.of(new CrateFiles.Drop("slot_01",100,"AQ=="),new CrateFiles.Drop("slot_03",50,"Ag==")),"");}
 @BeforeEach void setup(){
  plugin=mock(MosaicChests.class);var y=new YamlConfiguration();y.set("roulette.sound",false);when(plugin.getConfig()).thenReturn(y);when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());opener=mock(CrateMenus.OpenAction.class);menus=new CrateMenus(plugin,opener);
  owner=UUID.randomUUID();player=mock(Player.class);when(player.getUniqueId()).thenReturn(owner);when(player.isOnline()).thenReturn(true);
  bottom=inventory(null);current=new AtomicReference<>(bottom);view=mock(InventoryView.class);when(view.getTopInventory()).thenAnswer(a->current.get());when(player.getOpenInventory()).thenReturn(view);
  doAnswer(a->{Inventory old=current.getAndSet(bottom);if(old.getHolder() instanceof CrateMenus.View){var event=mock(InventoryCloseEvent.class);when(event.getInventory()).thenReturn(old);when(event.getPlayer()).thenReturn(player);menus.closed(event);}return null;}).when(player).closeInventory();
  when(player.openInventory(any(Inventory.class))).thenAnswer(a->{current.set(a.getArgument(0));return view;});
  scheduler=mock(BukkitScheduler.class);task=mock(BukkitTask.class);tick=new AtomicReference<>();when(scheduler.runTaskTimer(eq(plugin),any(Runnable.class),eq(1L),eq(1L))).thenAnswer(a->{tick.set(a.getArgument(1));return task;});
  bukkit=mockStatic(Bukkit.class);bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);bukkit.when(()->Bukkit.getPlayer(owner)).thenReturn(player);
  bukkit.when(()->Bukkit.createInventory(any(InventoryHolder.class),anyInt(),any(net.kyori.adventure.text.Component.class))).thenAnswer(a->inventory(a.getArgument(0)));
  construction=mockConstruction(ItemStack.class,(mock,context)->{when(mock.getItemMeta()).thenReturn(mock(ItemMeta.class));when(mock.clone()).thenReturn(mock);});
 }
 @AfterEach void cleanup(){construction.close();bukkit.close();}
 CrateMenus.Spin start(){var c=config();var winner=item();var spin=menus.prepare(player,c,winner,Map.of("slot_01",item(),"slot_03",item()));spin.credited=true;menus.start(player,spin);return spin;}
 @Test void preparedWinnerIsForcedAtStopAndNotAwardedByMenu(){var c=config();var winner=item();var spin=menus.prepare(player,c,winner,Map.of("slot_01",item(),"slot_03",item()));assertSame(winner,spin.tape.get(52));assertEquals(61,spin.tape.size());verify(player,never()).getInventory();assertFalse(menus.busy(owner));}
 @Test void uncreditedSpinCannotBeShown(){var c=config();var spin=menus.prepare(player,c,item(),Map.of("slot_01",item(),"slot_03",item()));assertThrows(Exception.class,()->menus.start(player,spin));verify(player,never()).openInventory(any(Inventory.class));}
 @Test void reelFinishesWithWinningCenterAndOneAnnouncement(){var spin=start();assertTrue(menus.busy(owner));for(int i=0;i<100;i++)tick.get().run();assertSame(spin.winner,slots.get(spin.inventory).get(13));assertFalse(spin.completion.ended());assertFalse(spin.completion.announce());for(int i=0;i<20;i++)tick.get().run();assertTrue(spin.completion.ended());assertFalse(menus.busy(owner));verify(task).cancel();verify(player,never()).getInventory();}
 @Test void earlyCloseEndsWithoutAnyPayoutOrRefund(){var spin=start();player.closeInventory();assertTrue(spin.completion.ended());assertFalse(menus.busy(owner));verify(task).cancel();tick.get().run();verify(player,never()).getInventory();}
 @Test void disconnectIsIdempotent(){var spin=start();menus.disconnected(player);menus.disconnected(player);assertTrue(spin.completion.ended());verify(task).cancel();verify(player,never()).getInventory();}
 @Test void shutdownClosesAndCancelsOnce(){var spin=start();menus.close();menus.close();assertTrue(spin.completion.ended());assertSame(bottom,current.get());verify(task).cancel();verify(player,never()).getInventory();}
 @Test void secondPreparationWhileBusyIsRejected(){start();var c=config();assertThrows(Exception.class,()->menus.prepare(player,c,item(),Map.of("slot_01",item(),"slot_03",item())));}
 @Test void cancelledOpenDoesNotStartTask(){when(player.openInventory(any(Inventory.class))).thenReturn(null);var spin=start();assertTrue(spin.completion.ended());assertFalse(menus.busy(owner));verify(scheduler,never()).runTaskTimer(any(),any(Runnable.class),anyLong(),anyLong());}
 @Test void reentrantCloseDuringOpenDoesNotLeakTask(){when(player.openInventory(any(Inventory.class))).thenAnswer(a->{current.set(a.getArgument(0));player.closeInventory();return view;});var spin=start();assertTrue(spin.completion.ended());verify(scheduler,never()).runTaskTimer(any(),any(Runnable.class),anyLong(),anyLong());}
 @Test void schedulerFailureStillKeepsRewardSecured(){when(scheduler.runTaskTimer(any(),any(Runnable.class),anyLong(),anyLong())).thenThrow(new IllegalStateException("disabled"));var spin=start();assertTrue(spin.completion.ended());assertTrue(spin.credited);assertFalse(menus.busy(owner));verify(player,never()).getInventory();}
 @Test void previewShowsChancesInOriginalSlotsWithoutInventoryAccess()throws Exception{
  var reward=item();try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);menus.preview(player,config());}
  assertInstanceOf(CrateMenus.View.class,current.get().getHolder());assertTrue(slots.get(current.get()).containsKey(0));assertTrue(slots.get(current.get()).containsKey(2));var captor=org.mockito.ArgumentCaptor.forClass(ItemMeta.class);verify(reward,times(2)).setItemMeta(captor.capture());verify(reward.getItemMeta(),times(2)).lore(argThat(l->l.toString().contains("%")));verify(player,never()).getInventory();
 }
 @Test void allClickTypesAndSlotsAreReadOnly(){start();for(var type:ClickType.values())for(int slot:new int[]{-999,0,13,26,27,60}){var e=mock(InventoryClickEvent.class);when(e.getView()).thenReturn(view);when(e.getWhoClicked()).thenReturn(player);when(e.getClick()).thenReturn(type);when(e.getRawSlot()).thenReturn(slot);menus.click(e);verify(e).setCancelled(true);}verify(player,never()).getInventory();}
 @Test void dragIsReadOnly(){start();var e=mock(InventoryDragEvent.class);when(e.getView()).thenReturn(view);menus.drag(e);verify(e).setCancelled(true);}
 @Test void unrelatedInventoryNotIntercepted(){var e=mock(InventoryClickEvent.class);when(e.getView()).thenReturn(view);menus.click(e);verify(e,never()).setCancelled(anyBoolean());}
 @Test void previewDeniedDuringSpin()throws Exception{var spin=start();menus.preview(player,config());assertSame(spin.inventory,current.get());}
 CrateMenus.Preview showPreview()throws Exception{
  try(var codec=mockStatic(ItemStack.class)){var reward=item();codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);menus.preview(player,config());}
  return (CrateMenus.Preview)current.get().getHolder();
 }
 InventoryClickEvent buttonClick(int slot,ClickType type){var e=mock(InventoryClickEvent.class);when(e.getView()).thenReturn(view);when(e.getWhoClicked()).thenReturn(player);when(e.getRawSlot()).thenReturn(slot);when(e.getClick()).thenReturn(type);return e;}
 AtomicReference<Runnable> queue(){var q=new AtomicReference<Runnable>();when(scheduler.runTask(eq(plugin),any(Runnable.class))).thenAnswer(a->{q.set(a.getArgument(1));return task;});return q;}
 @Test void previewContainsBothOpenButtons()throws Exception{var v=showPreview();assertNotNull(slots.get(v.inventory).get(CrateMenus.ANIMATED_SLOT));assertNotNull(slots.get(v.inventory).get(CrateMenus.INSTANT_SLOT));verifyNoInteractions(opener);}
 @Test void animatedButtonDefersTrueModeUntilNextTick()throws Exception{var v=showPreview();var q=queue();var e=buttonClick(47,ClickType.LEFT);menus.click(e);verify(e).setCancelled(true);verifyNoInteractions(opener);q.get().run();verify(opener).open(player,v.crate,true);assertFalse(v.pending);}
 @Test void instantButtonDefersFalseModeUntilNextTick()throws Exception{var v=showPreview();var q=queue();menus.click(buttonClick(51,ClickType.LEFT));q.get().run();verify(opener).open(player,v.crate,false);verify(player,never()).getInventory();}
 @Test void rapidClicksQueueOnlyOneOpening()throws Exception{var v=showPreview();var q=queue();menus.click(buttonClick(47,ClickType.LEFT));menus.click(buttonClick(51,ClickType.LEFT));verify(scheduler,times(1)).runTask(eq(plugin),any(Runnable.class));q.get().run();verify(opener,times(1)).open(player,v.crate,true);verifyNoMoreInteractions(opener);}
 @Test void otherClickTypesNeverActivateOpenButtons()throws Exception{showPreview();for(var type:ClickType.values())if(type!=ClickType.LEFT){menus.click(buttonClick(47,type));menus.click(buttonClick(51,type));}verify(scheduler,never()).runTask(any(),any(Runnable.class));verifyNoInteractions(opener);}
 @Test void closingBeforeQueuedActionPreventsOpening()throws Exception{showPreview();var q=queue();menus.click(buttonClick(51,ClickType.LEFT));player.closeInventory();q.get().run();verifyNoInteractions(opener);}
 @Test void offlinePlayerCannotRunQueuedAction()throws Exception{showPreview();var q=queue();menus.click(buttonClick(51,ClickType.LEFT));when(player.isOnline()).thenReturn(false);q.get().run();verifyNoInteractions(opener);}
 @Test void callbackFailureAllowsRetryWithoutQueuedDuplicate()throws Exception{var v=showPreview();var q=queue();doThrow(new IllegalStateException("missing key")).when(opener).open(any(),any(),anyBoolean());menus.click(buttonClick(51,ClickType.LEFT));q.get().run();assertFalse(v.pending);menus.click(buttonClick(51,ClickType.LEFT));q.get().run();verify(opener,times(2)).open(player,v.crate,false);}
 @Test void foreignOwnerCannotStartMenuAction()throws Exception{showPreview();when(player.getUniqueId()).thenReturn(UUID.randomUUID());menus.click(buttonClick(51,ClickType.LEFT));verify(scheduler,never()).runTask(any(),any(Runnable.class));}
 @Test void disabledGlobalAnimationStillAllowsInstantChoice()throws Exception{var y=new YamlConfiguration();y.set("roulette.enabled",false);when(plugin.getConfig()).thenReturn(y);menus=new CrateMenus(plugin,opener);var v=showPreview();var q=queue();menus.click(buttonClick(47,ClickType.LEFT));assertNull(q.get());menus.click(buttonClick(51,ClickType.LEFT));q.get().run();verify(opener).open(player,v.crate,false);}

}
