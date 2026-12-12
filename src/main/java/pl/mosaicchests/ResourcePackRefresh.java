package pl.mosaicchests;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Main-thread queue. Superseded/disconnected requests must not reinstall an obsolete pack. */
final class ResourcePackRefresh {
    private final Map<UUID,Long> pending=new HashMap<>();
    private long serial;
    void request(UUID player,Runnable unload,BooleanSupplier connected,Runnable send,Consumer<Runnable> defer) {
        long ticket=++serial;pending.put(player,ticket);
        try {
            unload.run();
            defer.accept(()->{
                if(!Objects.equals(pending.get(player),ticket))return;
                pending.remove(player);
                if(connected.getAsBoolean())send.run();
            });
        } catch(RuntimeException e) {
            if(Objects.equals(pending.get(player),ticket))pending.remove(player);
            throw e;
        }
    }
    void cancel(UUID player){pending.remove(player);}
    void clear(){pending.clear();}
}
