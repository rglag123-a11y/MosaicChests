package pl.mosaicchests;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

/** Read-only server: only generated, explicitly registered ZIPs are addressable. */
public final class PackHttpServer implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService executor;
    private final Map<String, PackBuilder.Artifact> published = new ConcurrentHashMap<>();
    public PackHttpServer(String bind, int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(bind, port), 32);
        executor = new ThreadPoolExecutor(2, 4, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(32), r -> {
            Thread t = new Thread(r, "MosaicChests-HTTP"); t.setDaemon(true); return t;
        }, new ThreadPoolExecutor.AbortPolicy());
        server.setExecutor(executor);
        server.createContext("/", this::serve);
        server.start();
    }
    public void publish(List<PackBuilder.Artifact> packs) {
        packs.forEach(a -> published.put("/packs/" + a.fileName(), a));
    }
    private void serve(HttpExchange request) throws IOException {
        try (request) {
            String method = request.getRequestMethod();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                request.getResponseHeaders().set("Allow", "GET, HEAD");
                request.sendResponseHeaders(405, -1); return;
            }
            var artifact = published.get(request.getRequestURI().getRawPath());
            if (artifact == null || !Files.isRegularFile(artifact.file())) { request.sendResponseHeaders(404, -1); return; }
            var headers = request.getResponseHeaders();
            String etag = '"' + java.util.HexFormat.of().formatHex(artifact.sha1()) + '"';
            headers.set("ETag", etag);
            headers.set("Cache-Control", "public, max-age=31536000, immutable");
            headers.set("Content-Type", "application/zip");
            headers.set("X-Content-Type-Options", "nosniff");
            if (etag.equals(request.getRequestHeaders().getFirst("If-None-Match"))) {
                request.sendResponseHeaders(304, -1); return;
            }
            headers.set("Content-Length", Long.toString(Files.size(artifact.file())));
            if (method.equals("HEAD")) request.sendResponseHeaders(200, -1);
            else {
                request.sendResponseHeaders(200, Files.size(artifact.file()));
                try (var in = Files.newInputStream(artifact.file())) { in.transferTo(request.getResponseBody()); }
            }
        }
    }
    public int port() { return server.getAddress().getPort(); }
    @Override public void close() { server.stop(0); executor.shutdownNow(); }
}
