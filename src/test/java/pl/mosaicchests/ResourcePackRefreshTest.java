package pl.mosaicchests;

import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

class ResourcePackRefreshTest {
    @Test void unloadsBeforeDeferredSend() {
        var refresh=new ResourcePackRefresh();var events=new ArrayList<String>();var tasks=new ArrayList<Runnable>();
        refresh.request(UUID.randomUUID(),()->events.add("remove"),()->true,()->events.add("send"),tasks::add);
        assertEquals(List.of("remove"),events);assertEquals(1,tasks.size());tasks.removeFirst().run();assertEquals(List.of("remove","send"),events);
    }
    @Test void onlyLatestRequestForPlayerIsDelivered() {
        var refresh=new ResourcePackRefresh();var events=new ArrayList<String>();var tasks=new ArrayList<Runnable>();UUID id=UUID.randomUUID();
        refresh.request(id,()->{},()->true,()->events.add("old"),tasks::add);
        refresh.request(id,()->{},()->true,()->events.add("new"),tasks::add);
        tasks.forEach(Runnable::run);assertEquals(List.of("new"),events);
    }
    @Test void disconnectCancelsDelivery() {
        var refresh=new ResourcePackRefresh();var online=new AtomicBoolean(true);var tasks=new ArrayList<Runnable>();var events=new ArrayList<String>();
        refresh.request(UUID.randomUUID(),()->{},online::get,()->events.add("send"),tasks::add);
        online.set(false);tasks.getFirst().run();assertTrue(events.isEmpty());
    }
    @Test void explicitCancellationOrShutdownInvalidatesTasks() {
        var refresh=new ResourcePackRefresh();var tasks=new ArrayList<Runnable>();var events=new ArrayList<String>();UUID a=UUID.randomUUID(),b=UUID.randomUUID();
        refresh.request(a,()->{},()->true,()->events.add("a"),tasks::add);refresh.cancel(a);
        refresh.request(b,()->{},()->true,()->events.add("b"),tasks::add);refresh.clear();tasks.forEach(Runnable::run);assertTrue(events.isEmpty());
    }
    @Test void onePlayerDoesNotInvalidateAnother() {
        var refresh=new ResourcePackRefresh();var tasks=new ArrayList<Runnable>();var events=new ArrayList<String>();
        refresh.request(UUID.randomUUID(),()->{},()->true,()->events.add("a"),tasks::add);
        refresh.request(UUID.randomUUID(),()->{},()->true,()->events.add("b"),tasks::add);tasks.forEach(Runnable::run);assertEquals(List.of("a","b"),events);
    }
    @Test void unloadFailureDoesNotQueueSendAndAllowsRetry() {
        var refresh=new ResourcePackRefresh();var tasks=new ArrayList<Runnable>();var events=new ArrayList<String>();UUID id=UUID.randomUUID();
        assertThrows(IllegalStateException.class,()->refresh.request(id,()->{throw new IllegalStateException("failure");},()->true,()->events.add("bad"),tasks::add));
        assertTrue(tasks.isEmpty());refresh.request(id,()->{},()->true,()->events.add("retry"),tasks::add);tasks.forEach(Runnable::run);assertEquals(List.of("retry"),events);
    }
}
