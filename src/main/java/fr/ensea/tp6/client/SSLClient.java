package fr.ensea.tp6.client;

import fr.ensea.tp6.security.SSLContextFactory;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * A TCP client using TLS for secure communication.
 */
public class SSLClient {

    private final String host;
    private final int port;
    private final boolean trustAll;
    private final boolean chatMode;

    /**
     * Creates a client in echo mode.
     *
     * @param host server address
     * @param port server port
     * @param trustAll whether to accept all certificates
     */
    public SSLClient(String host, int port, boolean trustAll) {

        this(host, port, trustAll, false);
    }

    /**
     * Creates a client in echo or chat mode.
     *
     * @param host server address
     * @param port server port
     * @param trustAll whether to accept all certificates
     * @param chatMode whether to enable chat mode
     */
    public SSLClient(String host, int port,
                     boolean trustAll, boolean chatMode) {

        this.host = host;
        this.port = port;
        this.trustAll = trustAll;
        this.chatMode = chatMode;
    }

    /**
     * Connects to the server and exchanges messages.
     *
     * @throws Exception if the connection fails
     */
    public void launch() throws Exception {

        SSLSocketFactory factory =
                SSLContextFactory.createClientFactory(trustAll);

        try (SSLSocket socket =
                     (SSLSocket) factory.createSocket(host, port)) {

            if (!trustAll) {

                SSLParameters parameters =
                        socket.getSSLParameters();

                parameters.setEndpointIdentificationAlgorithm(
                        "HTTPS");

                socket.setSSLParameters(parameters);
            }

            socket.startHandshake();

            printSessionInfo(socket);

            BufferedReader keyboard = new BufferedReader(
                    new InputStreamReader(
                            System.in, StandardCharsets.UTF_8));

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8));

            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8);

            System.out.println("Enter a message:");

            if (chatMode) {

                runChat(socket, keyboard, input, output);

            } else {

                runEcho(keyboard, input, output);
            }
        }
    }

    /**
     * Sends messages and waits for their echoes.
     *
     * @param keyboard user input
     * @param input server input
     * @param output server output
     * @throws IOException if a communication error occurs
     */
    private void runEcho(
            BufferedReader keyboard,
            BufferedReader input,
            PrintWriter output) throws IOException {

        String line;

        while ((line = keyboard.readLine()) != null) {

            output.println(line);

            String response = input.readLine();

            if (response == null) {
                break;
            }

            System.out.println("Echo: " + response);
        }
    }

    /**
     * Sends and receives chat messages independently.
     *
     * @param socket the SSL socket
     * @param keyboard user input
     * @param input server input
     * @param output server output
     * @throws IOException if a communication error occurs
     */
    private void runChat(
            SSLSocket socket,
            BufferedReader keyboard,
            BufferedReader input,
            PrintWriter output) throws IOException {

        Thread sender = new Thread(() -> {

            try {

                String line;

                while ((line = keyboard.readLine()) != null) {

                    if (line.equals("/quit")) {
                        break;
                    }

                    output.println(line);
                }

            } catch (IOException e) {

                System.out.println("Input error: "
                        + e.getMessage());

            } finally {

                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println(e.getMessage());
                }
            }
        });

        sender.setDaemon(true);
        sender.start();

        System.out.println("Chat mode. Type /quit to leave.");

        try {

            String message;

            while ((message = input.readLine()) != null) {

                System.out.println("Chat: " + message);
            }

        } catch (IOException e) {

            if (!socket.isClosed()) {
                throw e;
            }
        }
    }

    /**
     * Displays the TLS session information.
     *
     * @param socket the connected SSL socket
     */
    private void printSessionInfo(SSLSocket socket) {

        System.out.println("Connected to " + host + ":" + port);

        System.out.println("Trust all: " + trustAll);

        System.out.println("Mode: "
                + (chatMode ? "Chat" : "Echo"));

        System.out.println("Protocol: "
                + socket.getSession().getProtocol());

        System.out.println("Cipher: "
                + socket.getSession().getCipherSuite());
    }
}