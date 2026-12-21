package pl.mosaicchests;

import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

final class AnimationPrefs {
    private final Path file;
    private final Set<UUID> off = ConcurrentHashMap.newKeySet();

    AnimationPrefs(Path file, Logger log) {
        this.file = file;
        if (file == null || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            var y = ContentPacks.readYaml(file);
            for (String s : y.getStringList("wylaczona")) {
                try { off.add(UUID.fromString(s)); } catch (IllegalArgumentException ignored) {}
            }
        } catch (Exception e) {
            if (log != null) log.warning(Messages.get("menus.prefs-error", e.getMessage()));
        }
    }

    boolean persistent() { return file != null; }

    boolean on(UUID id) { return !off.contains(id); }

    boolean toggle(UUID id) {
        if (off.remove(id)) return true;
        off.add(id);
        return false;
    }

    synchronized void save() throws Exception {
        if (file == null) return;
        var y = new YamlConfiguration();
        y.set("wylaczona", off.stream().map(UUID::toString).sorted().toList());
        SafeFiles.atomicWrite(file, y.saveToString());
    }
}
