package mk.thesishub;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.testcontainers.containers.PostgreSQLContainer;

/** Owns an isolated cluster for this test process. Never accepts an existing JDBC URL. */
final class TestDatabase {
    record Connection(String url, String username, String password) {
    }

    private TestDatabase() {
    }

    static Connection connection() {
        return Instance.connection;
    }

    private static class Instance {
        static final Connection connection = start();
    }

    private static Connection start() {
        String bin = System.getProperty("thesishub.tests.postgres.bin", "");
        if (!bin.isBlank()) {
            return startNative(Path.of(bin));
        }
        var postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("thesishub_test")
                .withUsername("thesishub_test")
                .withPassword("isolated-test");
        postgres.start();
        Runtime.getRuntime().addShutdownHook(new Thread(postgres::stop, "test-postgres-container"));
        return new Connection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    }

    // An explicit opt-in for environments without Docker, still using a newly initialized cluster.
    private static Connection startNative(Path bin) {
        try {
            Path root = Files.createTempDirectory("thesishub-test-pg-");
            Path data = root.resolve("data");
            Path log = root.resolve("postgres.log");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    if (Files.exists(data.resolve("postmaster.pid"))) {
                        run(bin, log, "pg_ctl", "-D", data.toString(), "-m", "fast", "-w", "stop");
                    }
                } finally {
                    try (var paths = Files.walk(root)) {
                        for (var path : paths.sorted(Comparator.reverseOrder()).toList()) {
                            Files.deleteIfExists(path);
                        }
                    } catch (IOException e) {
                        System.err.println("Temporary PostgreSQL cleanup failed: " + e.getMessage());
                    }
                }
            }, "test-postgres-native"));
            run(bin, log, "initdb", "-D", data.toString(), "-U", "thesishub_test",
                    "-A", "trust", "--no-locale", "-E", "UTF8");
            int port;
            try (var socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
                port = socket.getLocalPort();
            }
            run(bin, log, "pg_ctl", "-D", data.toString(), "-l", log.toString(), "-w", "-o",
                    "-p " + port + " -h 127.0.0.1 -c unix_socket_directories=''", "start");
            return new Connection("jdbc:postgresql://127.0.0.1:" + port + "/postgres", "thesishub_test", "");
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize disposable test PostgreSQL", e);
        }
    }

    private static void run(Path bin, Path log, String program, String... args) {
        try {
            var command = new ArrayList<String>();
            command.add(bin.resolve(program).toString());
            command.addAll(List.of(args));
            var process = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile())).start();
            if (!process.waitFor(45, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException(program + " timed out, see " + log);
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException(program + " failed, see " + log);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
