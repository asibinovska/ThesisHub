package mk.thesishub;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/** Simulates the OpenAI Responses API on this computer. No test ever contacts the real service. */
public final class FakeAi implements AutoCloseable {
    public static final String KEY = "test-key-not-real";
    public final List<String> bodies = new CopyOnWriteArrayList<>();
    public volatile String authorization;
    public volatile int status;
    public volatile String answer;
    public volatile long delay;
    private final HttpServer server;

    public FakeAi() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.setExecutor(Executors.newCachedThreadPool(task -> {
            var thread = new Thread(task, "fake-ai");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/v1/responses", exchange -> {
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        reset();
    }

    public void reset() {
        bodies.clear();
        authorization = null;
        status = 200;
        delay = 0;
        answer = text("Подобрен опис.");
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/responses";
    }

    /** A completed response: a reasoning item, followed by the message. */
    public static String text(String text) {
        return """
                {"status":"completed","output":[{"type":"reasoning","summary":[]},
                {"type":"message","content":[{"type":"output_text","text":"%s"}]}]}""".formatted(text);
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
