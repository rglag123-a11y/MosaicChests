package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PackHttpServerTest {
    @TempDir Path temp;
    PackHttpServer server;
    HttpClient client;
    String base;
    PackBuilder.Artifact artifact;
    @BeforeEach void setup() throws Exception {
        server = new PackHttpServer("127.0.0.1", 0);
        client = HttpClient.newHttpClient();
        base = "http://127.0.0.1:" + server.port();
        Path zip = temp.resolve("1_21_4-abc.zip");
        Files.write(zip, new byte[]{0x50, 0x4b, 3, 4});
        artifact = new PackBuilder.Artifact(zip, new byte[20]);
        server.publish(List.of(artifact));
    }
    @AfterEach void shutdown() { if (server != null) server.close(); if (client != null) client.close(); }
    @Test void servesOnlyRegisteredFiles() throws Exception {
        var response = client.send(HttpRequest.newBuilder(URI.create(base + "/packs/" + artifact.fileName())).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode());
        assertArrayEquals(Files.readAllBytes(artifact.file()), response.body());
        assertEquals("application/zip", response.headers().firstValue("content-type").orElseThrow());
        assertTrue(response.headers().firstValue("cache-control").orElseThrow().contains("immutable"));
    }
    @Test void headHasLengthButNoBody() throws Exception {
        var r = client.send(HttpRequest.newBuilder(URI.create(base + "/packs/" + artifact.fileName())).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, r.statusCode()); assertEquals(0, r.body().length);
        assertEquals("4", r.headers().firstValue("content-length").orElseThrow());
    }
    @Test void rejectsTraversalAndUnregisteredFiles() throws Exception {
        for (String path : List.of("/", "/config.yml", "/packs/../config.yml", "/packs/%2e%2e/config.yml", "/packs/unknown.zip")) {
            var r = client.send(HttpRequest.newBuilder(URI.create(base + path)).build(), HttpResponse.BodyHandlers.discarding());
            assertEquals(404, r.statusCode(), path);
        }
    }
    @Test void rejectsUploads() throws Exception {
        var r = client.send(HttpRequest.newBuilder(URI.create(base + "/packs/" + artifact.fileName())).POST(HttpRequest.BodyPublishers.ofString("no upload")).build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(405, r.statusCode());
    }
    @Test void supportsConditionalCaching() throws Exception {
        String url = base + "/packs/" + artifact.fileName();
        var r = client.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.discarding());
        var cached = client.send(HttpRequest.newBuilder(URI.create(url)).header("If-None-Match", r.headers().firstValue("etag").orElseThrow()).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(304, cached.statusCode()); assertEquals(0, cached.body().length);
    }
}
