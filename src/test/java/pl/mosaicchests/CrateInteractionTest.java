package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.persistence.*;
import org.bukkit.configuration.file.YamlConfiguration;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.nio.file.Path;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CrateInteractionTest {
 @TempDir Path data;CrateService service;MosaicChests plugin;Player player;Interaction target;PrePlayerAttackEntityEvent attack;CrateFiles.Config config;
 @BeforeEach void setup()throws Exception{
  plugin=mock(MosaicChests.class);when(plugin.getName()).thenReturn("MosaicChests");when(plugin.getDataFolder()).thenReturn(data.toFile());when(plugin.getConfig()).thenReturn(new YamlConfiguration());when(plugin.liveCrate(any())).thenReturn(true);service=new CrateService(plugin);
  config=service.created(new LuckyStore.Entry(UUID.randomUUID(),UUID.randomUUID(),"mosaicchests:gold",0,65,0,0),"test");
  player=mock(Player.class);when(player.getUniqueId()).thenReturn(UUID.randomUUID());when(player.hasPermission(anyString())).thenReturn(true);var world=mock(World.class);when(player.getWorld()).thenReturn(world);when(player.getEyeLocation()).thenReturn(new Location(world,0,65,0));when(player.hasLineOfSight(any(Entity.class))).thenReturn(true);
  target=mock(Interaction.class);when(target.getWorld()).thenReturn(world);when(target.getLocation()).thenReturn(new Location(world,0,65,0));var pdc=mock(PersistentDataContainer.class);when(target.getPersistentDataContainer()).thenReturn(pdc);when(pdc.get(any(NamespacedKey.class),eq(PersistentDataType.STRING))).thenReturn(config.placement().toString());
  attack=mock(PrePlayerAttackEntityEvent.class);when(attack.getPlayer()).thenReturn(player);when(attack.getAttacked()).thenReturn(target);
 }
 @Test void paperPrecancelledNonAttackableInteractionStillPreviewsWithoutKey()throws Exception{
  when(attack.isCancelled()).thenReturn(true);when(attack.willAttack()).thenReturn(false);
  try(var b=mockStatic(Bukkit.class);var c=mockConstruction(ItemStack.class,(m,ctx)->when(m.getItemMeta()).thenReturn(mock(org.bukkit.inventory.meta.ItemMeta.class)))){b.when(()->Bukkit.createInventory(any(InventoryHolder.class),eq(54),any(net.kyori.adventure.text.Component.class))).thenReturn(mock(Inventory.class));service.attack(attack);b.verify(()->Bukkit.createInventory(any(InventoryHolder.class),eq(54),any(net.kyori.adventure.text.Component.class)));}verify(player,never()).getInventory();verify(attack).setCancelled(true);
 }
 @Test void cancelledAttackableTargetRespectsCancellation(){when(attack.willAttack()).thenReturn(true);when(attack.isCancelled()).thenReturn(true);service.attack(attack);verify(player,never()).getOpenInventory();verify(attack,never()).setCancelled(anyBoolean());}
 @Test void previewNeedsOwnPermission(){when(player.hasPermission("mosaicchests.preview")).thenReturn(false);service.attack(attack);verify(player,never()).getOpenInventory();verify(player,never()).getInventory();}
 @Test void spectatorCannotPreview(){when(player.getGameMode()).thenReturn(GameMode.SPECTATOR);service.attack(attack);verify(player,never()).getOpenInventory();}
 @Test void deadPlayerCannotPreview(){when(player.isDead()).thenReturn(true);service.attack(attack);verify(player,never()).getOpenInventory();}
 @Test void previewNeedsLineOfSight(){when(player.hasLineOfSight(target)).thenReturn(false);service.attack(attack);verify(player,never()).getOpenInventory();}
 @Test void previewNeedsNearbyTarget(){var far=new Location(player.getWorld(),50,65,0);when(target.getLocation()).thenReturn(far);service.attack(attack);verify(player,never()).getOpenInventory();}
 @Test void removedPlacementDoesNotPreview(){when(plugin.liveCrate(config.placement())).thenReturn(false);service.attack(attack);verify(player,never()).getOpenInventory();}
 @Test void offhandRightClickNeverSpendsKey(){var event=new PlayerInteractEntityEvent(player,target,EquipmentSlot.OFF_HAND);service.interact(event);verify(player,never()).getInventory();assertTrue(event.isCancelled());}
 @Test void rightClickRequiresOpenPermission(){when(player.hasPermission("mosaicchests.open")).thenReturn(false);service.interact(new PlayerInteractEntityEvent(player,target,EquipmentSlot.HAND));verify(player,never()).getInventory();}
 @Test void leftPreviewHandlerListensToPrecancelledPaperEvents()throws Exception{var a=CrateService.class.getDeclaredMethod("attack",PrePlayerAttackEntityEvent.class).getAnnotation(org.bukkit.event.EventHandler.class);assertFalse(a.ignoreCancelled());}
 void menuSpy()throws Exception{service=spy(service);when(plugin.crateTarget(config.placement())).thenReturn(target);when(target.isValid()).thenReturn(true);doNothing().when(service).open(eq(player),eq(config.placement()),anyBoolean());}
 @Test void menuActionChecksCurrentTargetAndForwardsMode()throws Exception{menuSpy();service.openFromMenu(player,config.placement(),false);verify(service).open(player,config.placement(),false);}
 @Test void menuActionRechecksPermission()throws Exception{menuSpy();when(player.hasPermission("mosaicchests.open")).thenReturn(false);service.openFromMenu(player,config.placement(),true);verify(service,never()).open(any(),any(),anyBoolean());}
 @Test void menuActionRejectsUnloadedTarget()throws Exception{menuSpy();when(plugin.crateTarget(config.placement())).thenReturn(null);service.openFromMenu(player,config.placement(),false);verify(service,never()).open(any(),any(),anyBoolean());}
 @Test void menuActionRechecksRange()throws Exception{menuSpy();var far=new Location(player.getWorld(),50,65,0);when(target.getLocation()).thenReturn(far);service.openFromMenu(player,config.placement(),false);verify(service,never()).open(any(),any(),anyBoolean());}
 @Test void menuActionRechecksLineOfSight()throws Exception{menuSpy();when(player.hasLineOfSight(target)).thenReturn(false);service.openFromMenu(player,config.placement(),true);verify(service,never()).open(any(),any(),anyBoolean());}
 @Test void menuActionRejectsDeadPlayer()throws Exception{menuSpy();when(player.isDead()).thenReturn(true);service.openFromMenu(player,config.placement(),false);verify(service,never()).open(any(),any(),anyBoolean());}

}
