package pl.mosaicchests;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.logging.Logger;

final class ClientVersions {
    private final Logger logger;
    private Object api;
    private Method getVersion;
    private boolean viaPresent;
    private boolean warned;
    ClientVersions(Logger logger) {
        this.logger = logger;
        Plugin via = Bukkit.getPluginManager().getPlugin("ViaVersion");
        viaPresent = via != null;
        if (via == null) return;
        if (!via.isEnabled()) { warn(Messages.get("diagnostics.via-disabled")); return; }
        try {
            ClassLoader loader = via.getClass().getClassLoader();
            Class<?> viaClass = loader.loadClass("com.viaversion.viaversion.api.Via");
            Class<?> apiClass = loader.loadClass("com.viaversion.viaversion.api.ViaAPI");
            api = viaClass.getMethod("getAPI").invoke(null);
            getVersion = apiClass.getMethod("getPlayerVersion", UUID.class);
        } catch (ReflectiveOperationException | LinkageError e) { warn(Messages.get("diagnostics.via-connect",e)); }
    }
    int protocol(Player player, boolean skipOnError) {
        if (!viaPresent) return 769; // This plugin only runs on the native Paper 1.21.4 server.
        if (api != null && getVersion != null) {
            try {
                int value = (Integer)getVersion.invoke(api, player.getUniqueId());
                if (value > 0) return value;
            } catch (ReflectiveOperationException | RuntimeException e) { warn(Messages.get("diagnostics.via-read",e)); }
        }
        warn(Messages.get("diagnostics.via-proxy"));
        return skipOnError ? -1 : 769;
    }
    private void warn(String message) { if (!warned) { logger.warning(message); warned = true; } }
}
