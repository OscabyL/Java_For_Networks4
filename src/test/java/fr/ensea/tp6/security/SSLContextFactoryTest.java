package fr.ensea.tp6.security;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the SSL context and socket factory.
 */
class SSLContextFactoryTest {

    @TempDir
    static Path tempDirectory;

    private static Path keystore;

    /**
     * Creates a temporary certificate for the tests.
     */
    @BeforeAll
    static void createCertificate() throws Exception {

        keystore = tempDirectory.resolve("test-server.p12");

        String keytool = Path.of(
                System.getProperty("java.home"),
                "bin",
                "keytool"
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
     * Checks the creation of a server SSL context.
     */
    @Test
    void testCreateServerContext() throws Exception {

        SSLContext context =
                SSLContextFactory.createServerContext(
                        keystore.toString(),
                        "password123");

        assertNotNull(context);

        assertEquals("TLS", context.getProtocol());

        assertNotNull(context.getServerSocketFactory());
    }

    /**
     * Checks loading a keystore with an incorrect password.
     */
    @Test
    void testWrongPassword() {

        assertThrows(
                Exception.class,
                () -> SSLContextFactory.createServerContext(
                        keystore.toString(),
                        "wrongpassword"));
    }

    /**
     * Checks loading a missing keystore.
     */
    @Test
    void testMissingKeystore() {

        Path missing = tempDirectory.resolve("missing.p12");

        assertThrows(
                Exception.class,
                () -> SSLContextFactory.createServerContext(
                        missing.toString(),
                        "password123"));
    }

    /**
     * Checks the client factory in testing mode.
     */
    @Test
    void testTrustAllFactory() throws Exception {

        SSLSocketFactory factory =
                SSLContextFactory.createClientFactory(true);

        assertNotNull(factory);
    }

    /**
     * Checks the client factory in production mode.
     */
    @Test
    void testProductionFactory() throws Exception {

        SSLSocketFactory factory =
                SSLContextFactory.createClientFactory(false);

        assertNotNull(factory);
    }
}