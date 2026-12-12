package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Transaction tests with mocked Bukkit objects and item decoder, not a live game server. */
class CrateOpeningTest {
 @TempDir Path data;
 CrateService service;MosaicChests plugin;Player player;PlayerInventory inventory;CrateFiles.Config config;
 AtomicReference<ItemStack[]> contents;ItemMeta keyMeta;
 ItemStack item(Material material,int amount,int max,ItemMeta meta){
  var item=mock(ItemStack.class);var count=new AtomicInteger(amount);when(item.getType()).thenReturn(material);when(item.getAmount()).thenAnswer(i->count.get());when(item.getMaxStackSize()).thenReturn(max);
  doAnswer(i->{count.set(i.getArgument(0));return null;}).when(item).setAmount(anyInt());when(item.hasItemMeta()).thenReturn(meta!=null);when(item.getItemMeta()).thenReturn(meta);
  when(item.clone()).thenAnswer(i->item(material,count.get(),max,meta));when(item.isSimilar(any())).thenAnswer(i->{ItemStack other=i.getArgument(0);return other!=null&&other.getType()==material;});return item;
 }
 String payload(int b){return Base64.getEncoder().encodeToString(new byte[]{(byte)b});}
 @BeforeEach void setup()throws Exception {
  plugin=mock(MosaicChests.class);when(plugin.getName()).thenReturn("MosaicChests");when(plugin.getDataFolder()).thenReturn(data.toFile());when(plugin.liveCrate(any())).thenReturn(true);
  var configMock=new org.bukkit.configuration.file.YamlConfiguration();configMock.set("roulette.enabled",false);when(plugin.getConfig()).thenReturn(configMock);service=new CrateService(plugin);var e=new LuckyStore.Entry(UUID.randomUUID(),UUID.randomUUID(),"mosaicchests:legendarna",1.5,65,1.5,0);config=service.files.create(e,"spawn");config=service.files.saveDrops(config,Map.of(0,payload(1)));
  keyMeta=mock(ItemMeta.class);var tags=mock(PersistentDataContainer.class);when(keyMeta.getPersistentDataContainer()).thenReturn(tags);String signature=KeyAuth.load(data).sign(config.placement());
  when(tags.get(any(NamespacedKey.class),eq(PersistentDataType.STRING))).thenAnswer(i->{NamespacedKey key=i.getArgument(0);return key.getKey().equals("crate_key")?config.placement().toString():signature;});
  contents=new AtomicReference<>(new ItemStack[]{item(Material.TRIPWIRE_HOOK,2,64,keyMeta),null});inventory=mock(PlayerInventory.class);when(inventory.getHeldItemSlot()).thenReturn(0);when(inventory.getStorageContents()).thenAnswer(i->contents.get());when(inventory.getItem(0)).thenAnswer(i->contents.get()[0]);
  doAnswer(i->{contents.set(i.getArgument(0));return null;}).when(inventory).setStorageContents(any(ItemStack[].class));player=mock(Player.class);var emptyView=mock(InventoryView.class);var emptyTop=mock(Inventory.class);when(emptyView.getTopInventory()).thenReturn(emptyTop);when(player.getOpenInventory()).thenReturn(emptyView);when(player.getInventory()).thenReturn(inventory);when(player.getUniqueId()).thenReturn(UUID.randomUUID());when(player.getName()).thenReturn("Tester");
 }
 @Test void successfulOpeningConsumesOneKeyAndGrantsExactlyOneStack()throws Exception{
  var reward=item(Material.DIAMOND,3,64,null);try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);service.open(player,config.placement());}
  assertEquals(1,contents.get()[0].getAmount());assertEquals(Material.DIAMOND,contents.get()[1].getType());assertEquals(3,contents.get()[1].getAmount());verify(inventory,times(1)).setStorageContents(any());assertTrue(Files.readString(data.resolve("openings.log")).contains("slot_01"));
 }
 @Test void invalidItemDataDoesNotConsumeKey()throws Exception{
  try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenThrow(new IllegalArgumentException("broken item"));assertThrows(Exception.class,()->service.open(player,config.placement()));}
  assertEquals(2,contents.get()[0].getAmount());verify(inventory,never()).setStorageContents(any());
 }
 @Test void fullInventoryDoesNotConsumeKeyOrWriteWinAudit()throws Exception{
  contents.get()[1]=item(Material.STONE,64,64,null);try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenAnswer(i->item(Material.DIAMOND,1,64,null));service.open(player,config.placement());}
  assertEquals(2,contents.get()[0].getAmount());verify(inventory,never()).setStorageContents(any());assertFalse(Files.exists(data.resolve("openings.log")));
 }
 @Test void renamedOrdinaryHookWithoutAuthCannotOpen()throws Exception{
  contents.get()[0]=item(Material.TRIPWIRE_HOOK,2,64,null);service.open(player,config.placement());verify(inventory,never()).setStorageContents(any());
 }
 @Test void keyForDifferentPlacementCannotOpen()throws Exception{
  var tags=keyMeta.getPersistentDataContainer();when(tags.get(any(NamespacedKey.class),eq(PersistentDataType.STRING))).thenReturn(UUID.randomUUID().toString());service.open(player,config.placement());assertEquals(2,contents.get()[0].getAmount());verify(inventory,never()).setStorageContents(any());
 }
 @Test void disabledCrateDoesNotConsumeKey()throws Exception{
  var y=ContentPacks.readYaml(service.files.path(config.name()));y.set("enabled",false);Files.writeString(service.files.path(config.name()),y.saveToString());service.open(player,config.placement());verify(inventory,never()).setStorageContents(any());
 }
 @Test void emptyDropPoolDoesNotConsumeKey()throws Exception{
  service.files.saveDrops(config,Map.of());service.open(player,config.placement());verify(inventory,never()).setStorageContents(any());
 }
 @Test void removedPlacementCannotOpenEvenIfItsConfigIsKept()throws Exception{
  when(plugin.liveCrate(config.placement())).thenReturn(false);service.open(player,config.placement());verify(inventory,never()).setStorageContents(any());
 }
 @Test void lastKeyCanMakeRoomForRewardInOtherwiseFullInventory()throws Exception{
  contents.set(new ItemStack[]{item(Material.TRIPWIRE_HOOK,1,64,keyMeta),item(Material.STONE,64,64,null)});try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenAnswer(i->item(Material.DIAMOND,1,64,null));service.open(player,config.placement());}assertEquals(Material.DIAMOND,contents.get()[0].getType());assertEquals(64,contents.get()[1].getAmount());
 }
 @Test void inventoryExceptionAttemptsToRestoreBeforeImage()throws Exception{
  doThrow(new IllegalStateException("inventory unavailable")).doAnswer(i->{contents.set(i.getArgument(0));return null;}).when(inventory).setStorageContents(any(ItemStack[].class));
  try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenAnswer(i->item(Material.DIAMOND,1,64,null));assertThrows(Exception.class,()->service.open(player,config.placement()));}assertEquals(2,contents.get()[0].getAmount());verify(inventory,times(2)).setStorageContents(any());assertFalse(Files.exists(data.resolve("openings.log")));
 }
 @Test void previewShowsSeveralItemsWithoutSpendingKeys()throws Exception{
  config=service.files.saveDrops(config,Map.of(0,payload(1),1,payload(2),2,payload(3),3,payload(4)));
  var reward=item(Material.DIAMOND,3,64,null);try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);var shown=service.previewItems(config.placement(),3);assertEquals(3,shown.size());assertNotSame(reward,shown.getFirst());}
  verify(inventory,never()).setStorageContents(any());assertEquals(2,contents.get()[0].getAmount());
 }
 @Test void previewKeepsDecodedCustomItemMetadata()throws Exception{
  var meta=mock(ItemMeta.class);var reward=item(Material.PAPER,1,64,meta);try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);var shown=service.previewItems(config.placement(),4);assertSame(meta,shown.getFirst().getItemMeta());verify(reward).clone();}
 }
 @Test void zeroWeightItemsDoNotAppearInPreview()throws Exception{
  var y=ContentPacks.readYaml(service.files.path(config.name()));y.set("drops.slot_01.weight",0);Files.writeString(service.files.path(config.name()),y.saveToString());assertTrue(service.previewItems(config.placement(),4).isEmpty());verify(inventory,never()).setStorageContents(any());
 }
 @Test void disabledCrateHasEmptyPreview()throws Exception{
  var y=ContentPacks.readYaml(service.files.path(config.name()));y.set("enabled",false);Files.writeString(service.files.path(config.name()),y.saveToString());assertTrue(service.previewItems(config.placement(),4).isEmpty());
 }
 @Test void emptyPoolHasEmptyInteriorPreview()throws Exception{
  service.files.saveDrops(config,Map.of());assertTrue(service.previewItems(config.placement(),4).isEmpty());
 }
 @Test void badPreviewItemNeverTouchesRealInventory()throws Exception{
  try(var codec=mockStatic(ItemStack.class)){codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenThrow(new IllegalArgumentException("bad data"));assertThrows(Exception.class,()->service.previewItems(config.placement(),4));}verify(inventory,never()).setStorageContents(any());
 }
 @Test void previewLimitIsBounded()throws Exception{
  assertThrows(Exception.class,()->service.previewItems(config.placement(),0));assertThrows(Exception.class,()->service.previewItems(config.placement(),7));
 }

 @Test void enabledReelCommitsOnceAndCloseDoesNotPayAgain()throws Exception{enabledReel(false);}
 @Test void schedulerFailureAfterCommitDoesNotLoseOrDuplicateReward()throws Exception{enabledReel(true);}
 private void enabledReel(boolean failScheduler)throws Exception{
  var y=new org.bukkit.configuration.file.YamlConfiguration();y.set("roulette.sound",false);when(plugin.getConfig()).thenReturn(y);when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getAnonymousLogger());service=new CrateService(plugin);
  var bottom=mock(Inventory.class);var view=mock(InventoryView.class);var top=new AtomicReference<Inventory>(bottom);when(view.getTopInventory()).thenAnswer(a->top.get());when(player.getOpenInventory()).thenReturn(view);when(player.isOnline()).thenReturn(true);
  when(player.openInventory(any(Inventory.class))).thenAnswer(a->{top.set(a.getArgument(0));return view;});var scheduler=mock(org.bukkit.scheduler.BukkitScheduler.class);var task=mock(org.bukkit.scheduler.BukkitTask.class);
  if(failScheduler)when(scheduler.runTaskTimer(any(),any(Runnable.class),anyLong(),anyLong())).thenThrow(new IllegalStateException("disabled"));else when(scheduler.runTaskTimer(any(),any(Runnable.class),anyLong(),anyLong())).thenReturn(task);
  var reward=item(Material.DIAMOND,3,64,null);
  try(var b=mockStatic(Bukkit.class);var codec=mockStatic(ItemStack.class);var construction=mockConstruction(ItemStack.class,(m,c)->when(m.getItemMeta()).thenReturn(mock(ItemMeta.class)))){
   b.when(Bukkit::getScheduler).thenReturn(scheduler);b.when(()->Bukkit.createInventory(any(InventoryHolder.class),anyInt(),any(net.kyori.adventure.text.Component.class))).thenAnswer(a->{var i=mock(Inventory.class);when(i.getHolder()).thenReturn(a.getArgument(0));return i;});codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);
   service.open(player,config.placement());assertEquals(1,contents.get()[0].getAmount());assertEquals(Material.DIAMOND,contents.get()[1].getType());assertEquals(3,contents.get()[1].getAmount());verify(inventory,times(1)).setStorageContents(any());
   var spin=(CrateMenus.Spin)top.get().getHolder();assertTrue(spin.credited);
   if(!failScheduler){assertTrue(service.menus.busy(player.getUniqueId()));service.open(player,config.placement());verify(inventory,times(1)).setStorageContents(any());}
   service.menus.disconnected(player);service.menus.disconnected(player);verify(inventory,times(1)).setStorageContents(any());assertTrue(spin.completion.ended());assertEquals(1,Files.readAllLines(data.resolve("openings.log")).size());
  }
 }
 @Test void guiPreparationFailureDoesNotSpendKey()throws Exception{
  when(plugin.getConfig()).thenReturn(new org.bukkit.configuration.file.YamlConfiguration());service=new CrateService(plugin);var reward=item(Material.DIAMOND,3,64,null);
  try(var b=mockStatic(Bukkit.class);var codec=mockStatic(ItemStack.class)){
   b.when(()->Bukkit.createInventory(any(InventoryHolder.class),anyInt(),any(net.kyori.adventure.text.Component.class))).thenThrow(new IllegalStateException("GUI unavailable"));codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);assertThrows(Exception.class,()->service.open(player,config.placement()));
  }verify(inventory,never()).setStorageContents(any());assertEquals(2,contents.get()[0].getAmount());assertFalse(Files.exists(data.resolve("openings.log")));
 }

 @Test void instantModeSkipsAllRouletteGuiEvenWhenEnabled()throws Exception{
  when(plugin.getConfig()).thenReturn(new org.bukkit.configuration.file.YamlConfiguration());service=new CrateService(plugin);var reward=item(Material.DIAMOND,3,64,null);
  try(var b=mockStatic(Bukkit.class);var codec=mockStatic(ItemStack.class)){
   codec.when(()->ItemStack.deserializeBytes(any(byte[].class))).thenReturn(reward);service.open(player,config.placement(),false);b.verifyNoInteractions();
  }assertEquals(1,contents.get()[0].getAmount());assertEquals(3,contents.get()[1].getAmount());verify(inventory,times(1)).setStorageContents(any());assertEquals(1,Files.readAllLines(data.resolve("openings.log")).size());
 }
 @Test void instantModeStillRequiresMatchingKey()throws Exception{contents.get()[0]=item(Material.TRIPWIRE_HOOK,2,64,null);service.open(player,config.placement(),false);verify(inventory,never()).setStorageContents(any());}

}
