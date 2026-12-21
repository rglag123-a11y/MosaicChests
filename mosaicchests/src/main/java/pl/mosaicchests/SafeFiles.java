package pl.mosaicchests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

final class SafeFiles {
    static void atomicWrite(Path target, String value) throws IOException {
        if (Files.isSymbolicLink(target)) throw new IOException(Messages.get("safefiles.symlink-niedozwolony-0" , target));
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "mosaic-", ".tmp");
        try {
            Files.writeString(temp, value, StandardCharsets.UTF_8);
            try { Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
