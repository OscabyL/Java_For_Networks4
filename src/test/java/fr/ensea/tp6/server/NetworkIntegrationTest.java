package fr.ensea.tp6.server;

import fr.ensea.tp6.Main;
import fr.ensea.tp6.client.SSLClient;
import fr.ensea.tp6.security.SSLContextFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the communication between TLS servers and clients.
 */
class NetworkIntegrationTest {

    @TempDir
    static Path tempDirectory;

    private static Path keystore;

    private SSLTCPServer server;
    private ExecutorService executor;
    private Future<?> serverTask;

    /**
     * Creates a temporary certificate for the network tests.
     */
    @BeforeAll
    static void createCertificate() throws Exception {

        keystore = tempDirectory.resolve("network-server.p12");

        String executable =
                System.getProperty("os.name").startsWith("Windows")
                        ? "keytool.exe" : "keytool";

        String keytool = Path.of(
                System.getProperty("java.home"),
                "bin",
                executable
        ).toString();

        Process process = new ProcessBuilder(
                keytool,
                "-genkeypair",
                "-alias", "myserver",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "1",
                "-storetype", "PKCS12",
                "-keystore", keystore.toString(),
                "-dname", "CN=localhost",
                "-ext", "SAN=dns:localhost",
                "-storepass", "password123"
        ).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();

        if (!process.waitFor(30, TimeUnit.SECONDS)) {

            process.destroyForcibly();

            fail("Certificate generation timed out.");
        }

        assertEquals(0, process.exitValue());
    }

    /**
     * Starts a server on an available port.
     *
     * @param chatMode whether to enable chat mode
     * @return the listening port
     */
    private int startServer(boolean chatMode) throws Exception {

        server = new SSLTCPServer(
                0,
                keystore.toString(),
                "password123",
                chatMode);

        executor = Executors.newSingleThreadExecutor(task -> {

            Thread thread = new Thread(task);

            thread.setDaemon(true);

            return thread;
        });

        serverTask = executor.submit(() -> {

            server.launch();

            return null;
        });

        waitUntil(() -> server.getLocalPort() > 0);

        return server.getLocalPort();
    }

    /**
     * Waits for a server condition to become true.
     *
     * @param condition the condition to check
     */
    private void waitUntil(BooleanSupplier condition)
            throws Exception {

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(10);

        while (!condition.getAsBoolean()) {

            if (serverTask != null && serverTask.isDone()) {
                serverTask.get();
            }

            if (System.nanoTime() >= deadline) {
                fail("Server condition was not reached.");
            }

            Thread.sleep(20);
        }
    }

    /**
     * Creates a TLS client socket in testing mode.
     *
     * @param port the server port
     * @return the connected SSL socket
     */
    private SSLSocket connect(int port) throws Exception {

        SSLSocketFactory factory =
                SSLContextFactory.createClientFactory(true);

        SSLSocket socket = (SSLSocket)
                factory.createSocket("localhost", port);

        socket.setSoTimeout(5000);

        try {

            socket.startHandshake();

            return socket;

        } catch (IOException e) {

            socket.close();

            throw e;
        }
    }

    /**
     * Creates a reader for a client socket.
     *
     * @param socket the client socket
     * @return the input reader
     */
    private BufferedReader reader(SSLSocket socket)
            throws IOException {

        return new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8));
    }

    /**
     * Creates a writer for a client socket.
     *
     * @param socket the client socket
     * @return the output writer
     */
    private PrintWriter writer(SSLSocket socket)
            throws IOException {

        return new PrintWriter(
                socket.getOutputStream(),
                true,
                StandardCharsets.UTF_8);
    }

    /**
     * Stops the server after each test.
     */
    @AfterEach
    void stopServer() throws Exception {

        try {

            if (server != null) {
                server.close();
            }

            if (serverTask != null) {
                serverTask.get(5, TimeUnit.SECONDS);
            }

        } finally {

            if (executor != null) {
                executor.shutdownNow();
            }
        }
    }

    // Test 1: Multiple TCP clients

    /**
     * Checks echo communication with two clients.
     */
    @Test
    void testMultipleClients() throws Exception {

        int port = startServer(false);

        try (SSLSocket client1 = connect(port);
             SSLSocket client2 = connect(port)) {

            BufferedReader input1 = reader(client1);
            BufferedReader input2 = reader(client2);

            PrintWriter output1 = writer(client1);
            PrintWriter output2 = writer(client2);

            output1.println("Hello from Client 1");

            assertTrue(input1.readLine()
                    .endsWith(": Hello from Client 1"));

            output2.println("Hello from Client 2");

            assertTrue(input2.readLine()
                    .endsWith(": Hello from Client 2"));

            output1.println("Client 1 is still connected");

            assertTrue(input1.readLine()
                    .endsWith(": Client 1 is still connected"));

            assertEquals(0, server.getChatClientCount());
        }
    }

    // Test 2: Chat broadcasting

    /**
     * Checks chat broadcasting and client disconnection.
     */
    @Test
    void testChatBroadcast() throws Exception {

        int port = startServer(true);

        try (SSLSocket client1 = connect(port);
             SSLSocket client2 = connect(port);
             SSLSocket client3 = connect(port)) {

            BufferedReader input1 = reader(client1);
            BufferedReader input2 = reader(client2);
            BufferedReader input3 = reader(client3);

            PrintWriter output1 = writer(client1);
            PrintWriter output2 = writer(client2);

            waitUntil(() -> server.getChatClientCount() == 3);

            output1.println("Hello everyone");

            assertTrue(input2.readLine()
                    .endsWith(": Hello everyone"));

            assertTrue(input3.readLine()
                    .endsWith(": Hello everyone"));

            output2.println("Hello from Client 2");

            assertTrue(input1.readLine()
                    .endsWith(": Hello from Client 2"));

            assertTrue(input3.readLine()
                    .endsWith(": Hello from Client 2"));

            // Disconnect the third client.
            client3.close();

            waitUntil(() -> server.getChatClientCount() == 2);

            output1.println("Are you still here?");

            assertTrue(input2.readLine()
                    .endsWith(": Are you still here?"));
        }
    }

    /**
     * Runs the application with simulated keyboard input.
     *
     * @param port the server port
     * @param trustAll whether to accept all certificates
     * @return the console output
     */
    private String runClient(int port, boolean trustAll)
            throws Exception {

        InputStream originalInput = System.in;
        PrintStream originalOutput = System.out;

        ByteArrayOutputStream result =
                new ByteArrayOutputStream();

        try {

            System.setIn(new ByteArrayInputStream(
                    "Hello Server\n"
                            .getBytes(StandardCharsets.UTF_8)));

            System.setOut(new PrintStream(
                    result,
                    true,
                    StandardCharsets.UTF_8));

            Main.main(new String[]{
                    "client",
                    "localhost",
                    String.valueOf(port),
                    String.valueOf(trustAll)
            });

            return result.toString(StandardCharsets.UTF_8);

        } finally {

            System.setIn(originalInput);
            System.setOut(originalOutput);
        }
    }

    // Test 3: SSL client in testing mode

    /**
     * Checks the real SSL client in testing mode.
     */
    @Test
    void testSSLClient() throws Exception {

        int port = startServer(false);

        String result = runClient(port, true);

        assertTrue(result.contains("Trust all: true"));

        assertTrue(result.lines().anyMatch(line ->
                line.startsWith("Echo:")
                        && line.endsWith(": Hello Server")));
    }

    // Test 4: Untrusted certificate

    /**
     * Checks that an untrusted certificate is rejected.
     */
    @Test
    void testUntrustedCertificate() throws Exception {

        int port = startServer(false);

        SSLClient client =
                new SSLClient("localhost", port, false);

        assertThrows(
                SSLHandshakeException.class,
                client::launch);
    }

    /**
     * Creates a context that trusts our test certificate.
     *
     * @return the trusted SSL context
     */
    private SSLContext createTrustedContext()
            throws Exception {

        KeyStore source = KeyStore.getInstance("PKCS12");

        try (InputStream input =
                     new FileInputStream(keystore.toFile())) {

            source.load(input, "password123".toCharArray());
        }

        KeyStore truststore = KeyStore.getInstance("PKCS12");

        truststore.load(null, null);

        truststore.setCertificateEntry(
                "myserver",
                source.getCertificate("myserver"));

        TrustManagerFactory manager =
                TrustManagerFactory.getInstance(
                        TrustManagerFactory.getDefaultAlgorithm());

        manager.init(truststore);

        SSLContext context = SSLContext.getInstance("TLS");

        context.init(null, manager.getTrustManagers(), null);

        return context;
    }

    // Test 5: Trusted certificate

    /**
     * Checks communication with certificate validation.
     */
    @Test
    void testTrustedCertificate() throws Exception {

        int port = startServer(false);

        SSLContext originalContext = SSLContext.getDefault();

        try {

            SSLContext.setDefault(createTrustedContext());

            String result = runClient(port, false);

            assertTrue(result.contains("Trust all: false"));

            assertTrue(result.lines().anyMatch(line ->
                    line.startsWith("Echo:")
                            && line.endsWith(": Hello Server")));

        } finally {

            SSLContext.setDefault(originalContext);
        }
    }

    // Test 6: Real SSL chat client

    /**
     * Tests sending and receiving messages with the real chat client.
     */
    @Test
    void testRealChatClient() throws Exception {

        int port = startServer(true);

        InputStream originalInput = System.in;
        PrintStream originalOutput = System.out;

        ByteArrayOutputStream result =
                new ByteArrayOutputStream();

        ExecutorService chatExecutor =
                Executors.newSingleThreadExecutor(task -> {

                    Thread thread = new Thread(task);

                    thread.setDaemon(true);

                    return thread;
                });

        try (PipedInputStream keyboard = new PipedInputStream();
             PipedOutputStream typing = new PipedOutputStream(keyboard);
             SSLSocket peer = connect(port)) {

            BufferedReader peerInput = reader(peer);
            PrintWriter peerOutput = writer(peer);

            System.setIn(keyboard);

            System.setOut(new PrintStream(
                    result, true, StandardCharsets.UTF_8));

            Future<?> chatTask = chatExecutor.submit(() -> {

                Main.main(new String[]{
                        "chat-client",
                        "localhost",
                        String.valueOf(port),
                        "true"
                });

                return null;
            });

            try {

                waitUntil(() -> server.getChatClientCount() == 2);

                // Send a message from the real chat client.
                typing.write("Hello from chat client\n"
                        .getBytes(StandardCharsets.UTF_8));

                typing.flush();

                assertTrue(peerInput.readLine()
                        .endsWith(": Hello from chat client"));

                // Send a message back to the real chat client.
                peerOutput.println("Hello from another client");

                waitUntil(() -> result.toString(
                                StandardCharsets.UTF_8)
                        .lines()
                        .anyMatch(line ->
                                line.startsWith("Chat:")
                                        && line.endsWith(
                                        ": Hello from another client")));

                // Disconnect using the quit command.
                typing.write("/quit\n"
                        .getBytes(StandardCharsets.UTF_8));

                typing.flush();

                chatTask.get(10, TimeUnit.SECONDS);

                waitUntil(() -> server.getChatClientCount() == 1);

            } finally {

                typing.close();

                if (!chatTask.isDone()) {
                    try {
                        chatTask.get(10, TimeUnit.SECONDS);
                    } catch (TimeoutException e) {
                        chatTask.cancel(true);
                        throw e;
                    }
                }
            }

        } finally {

            chatExecutor.shutdownNow();

            System.setIn(originalInput);
            System.setOut(originalOutput);
        }
    }

    // Test 7: Server before startup

    /**
     * Checks the server before it is started.
     */
    @Test
    void testServerBeforeStart() throws Exception {

        SSLTCPServer unusedServer = new SSLTCPServer(
                0,
                keystore.toString(),
                "password123");

        assertEquals(-1, unusedServer.getLocalPort());

        assertDoesNotThrow(unusedServer::close);
    }

    // Test 8: Server shutdown

    /**
     * Checks that the server stops correctly.
     */
    @Test
    void testServerShutdown() throws Exception {

        int port = startServer(false);

        assertTrue(port > 0);

        server.close();

        serverTask.get(5, TimeUnit.SECONDS);

        assertEquals(-1, server.getLocalPort());
    }

    // Test 9: Echo server with a missing keystore

    /**
     * Checks server startup with a missing keystore.
     */
    @Test
    void testServerCommandWithMissingKeystore() {

        String missingFile = tempDirectory
                .resolve("missing-server.p12")
                .toString();

        assertThrows(FileNotFoundException.class, () ->

                Main.main(new String[]{
                        "server",
                        "8443",
                        missingFile,
                        "password123"
                })
        );
    }

    // Test 10: Chat server with a missing keystore

    /**
     * Checks chat server startup with a missing keystore.
     */
    @Test
    void testChatServerCommandWithMissingKeystore() {

        String missingFile = tempDirectory
                .resolve("missing-chat.p12")
                .toString();

        assertThrows(FileNotFoundException.class, () ->

                Main.main(new String[]{
                        "chat-server",
                        "8444",
                        missingFile,
                        "password123"
                })
        );
    }
}