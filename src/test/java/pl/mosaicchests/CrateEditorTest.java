package pl.mosaicchests;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.event.inventory.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Event guard tests with mocks, not a live Paper inventory simulation. */
class CrateEditorTest {
 @TempDir Path data;
 CrateService service;CrateService.Editor ed;Inventory top;InventoryView view;Player player;InventoryClickEvent event;
 @BeforeEach void setup()throws Exception {
  var plugin=mock(MosaicChests.class);when(plugin.getDataFolder()).thenReturn(data.toFile());when(plugin.getName()).thenReturn("MosaicChests");var configMock=new org.bukkit.configuration.file.YamlConfiguration();configMock.set("roulette.enabled",false);when(plugin.getConfig()).thenReturn(configMock);service=new CrateService(plugin);
  var c=new CrateFiles.Config("test",UUID.randomUUID(),"gold",true,"Test","TRIPWIRE_HOOK","key",List.of(),List.of(),"");
  player=mock(Player.class);UUID owner=UUID.randomUUID();when(player.getUniqueId()).thenReturn(owner);when(player.hasPermission("mosaicchests.admin")).thenReturn(true);
  ed=new CrateService.Editor(owner,c);top=mock(Inventory.class);ed.inventory=top;when(top.getHolder()).thenReturn(ed);view=mock(InventoryView.class);when(view.getTopInventory()).thenReturn(top);
  event=mock(InventoryClickEvent.class);when(event.getView()).thenReturn(view);when(event.getWhoClicked()).thenReturn(player);when(event.getClick()).thenReturn(ClickType.LEFT);when(event.getRawSlot()).thenReturn(0);
 }
 @Test void clickingTopRemovesOnlyGuiCopy(){service.editorClick(event);verify(event).setCancelled(true);verify(top).setItem(0,null);verify(player,never()).getInventory();}
 @Test void numberKeySwapCannotMoveRealItems(){when(event.getClick()).thenReturn(ClickType.NUMBER_KEY);service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void doubleClickCollectCannotExtractGuiCopies(){when(event.getClick()).thenReturn(ClickType.DOUBLE_CLICK);service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void droppingFromGuiIsCancelled(){when(event.getClick()).thenReturn(ClickType.DROP);service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void creativeMiddleClickIsCancelled(){when(event.getClick()).thenReturn(ClickType.MIDDLE);service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void otherPlayerCannotEditOwnedSession(){when(player.getUniqueId()).thenReturn(UUID.randomUUID());service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void savedSessionCannotBeCommittedAgain(){ed.saved=true;service.editorClick(event);verify(event).setCancelled(true);verify(top,never()).setItem(anyInt(),any());}
 @Test void draggingAcrossEditorIsCancelled(){var drag=mock(InventoryDragEvent.class);when(drag.getView()).thenReturn(view);service.drag(drag);verify(drag).setCancelled(true);}
 @Test void unrelatedInventoryIsNotIntercepted(){when(top.getHolder()).thenReturn(null);service.editorClick(event);verify(event,never()).setCancelled(anyBoolean());}
 @Test void rewardSerializationDelegatesToFullItemBytes(){var item=mock(ItemStack.class);when(item.getType()).thenReturn(Material.DIAMOND);when(item.getAmount()).thenReturn(3);when(item.getMaxStackSize()).thenReturn(64);when(item.serializeAsBytes()).thenReturn(new byte[]{1,2,3,4});assertArrayEquals(new byte[]{1,2,3,4},Base64.getDecoder().decode(CrateService.encode(item)));}
 @Test void excessiveItemMetadataIsRejected(){var item=mock(ItemStack.class);when(item.getType()).thenReturn(Material.DIAMOND);when(item.getAmount()).thenReturn(1);when(item.getMaxStackSize()).thenReturn(64);when(item.serializeAsBytes()).thenReturn(new byte[32769]);assertThrows(Exception.class,()->CrateService.encode(item));}
}
