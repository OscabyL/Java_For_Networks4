package fr.ensea.tp6;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the command line arguments.
 */
class MainTest {

    private final PrintStream originalOutput = System.out;
    private ByteArrayOutputStream output;

    /**
     * Captures the console output.
     */
    @BeforeEach
    void setUp() {

        output = new ByteArrayOutputStream();

        System.setOut(new PrintStream(output));
    }

    /**
     * Restores the normal console output.
     */
    @AfterEach
    void tearDown() {

        System.setOut(originalOutput);
    }

    /**
     * Checks execution without arguments.
     */
    @Test
    void testNoArguments() throws Exception {

        Main.main(new String[]{});

        assertTrue(output.toString().contains("Usage:"));
    }

    /**
     * Checks an invalid command.
     */
    @Test
    void testInvalidCommand() throws Exception {

        Main.main(new String[]{
                "unknown", "localhost", "8443", "true"
        });

        assertTrue(output.toString().contains("Usage:"));
    }

    /**
     * Checks an invalid port number.
     */
    @Test
    void testInvalidPort() throws Exception {

        Main.main(new String[]{
                "server", "99999",
                "server.p12", "password123"
        });

        assertTrue(output.toString().contains(
                "Port must be between 1 and 65535"));
    }

    /**
     * Checks a negative port number.
     */
    @Test
    void testNegativePort() throws Exception {

        Main.main(new String[]{
                "server", "-1",
                "server.p12", "password123"
        });

        assertTrue(output.toString().contains(
                "Invalid argument"));
    }

    /**
     * Checks a port containing letters.
     */
    @Test
    void testNonNumericPort() throws Exception {

        Main.main(new String[]{
                "server", "abc",
                "server.p12", "password123"
        });

        assertTrue(output.toString().contains(
                "Invalid argument"));
    }

    /**
     * Checks an invalid trustAll argument.
     */
    @Test
    void testInvalidTrustAll() throws Exception {

        Main.main(new String[]{
                "client", "localhost", "8443", "abc"
        });

        assertTrue(output.toString().contains(
                "trustAll must be true or false"));
    }
}