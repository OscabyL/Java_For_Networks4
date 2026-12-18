package fr.ensea.tp6.server;

import fr.ensea.tp6.chat.ChatRoom;

import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Handles the communication with one SSL client.
 */
public class ClientHandler implements Runnable {

    private final SSLSocket client;
    private final ChatRoom chatRoom;

    /**
     * Creates a handler in echo mode.
     *
     * @param client the client socket
     */
    public ClientHandler(SSLSocket client) {
        this(client, null);
    }

    /**
     * Creates a handler for echo or chat mode.
     *
     * @param client the client socket
     * @param chatRoom the shared chat room
     */
    public ClientHandler(SSLSocket client, ChatRoom chatRoom) {
        this.client = client;
        this.chatRoom = chatRoom;
    }

    /**
     * Performs the TLS handshake and handles client messages.
     */
    @Override
    public void run() {

        try (SSLSocket socket = client) {

            socket.startHandshake();

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8));

            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8);

            if (chatRoom != null) {
                chatRoom.addClient(output);

                System.out.println("Chat clients: "
                        + chatRoom.getClientCount());
            }

            try {

                printSessionInfo(socket);

                handleMessages(socket, input, output);

            } finally {

                if (chatRoom != null) {
                    chatRoom.removeClient(output);

                    System.out.println("Chat clients: "
                            + chatRoom.getClientCount());
                }
            }

        } catch (IOException e) {

            System.out.println("Client error: "
                    + e.getMessage());

        } finally {

            System.out.println("Client disconnected.");
        }
    }

    /**
     * Reads messages and sends them in echo or chat mode.
     *
     * @param socket the client socket
     * @param input the client input
     * @param output the client output
     * @throws IOException if a communication error occurs
     */
    private void handleMessages(
            SSLSocket socket,
            BufferedReader input,
            PrintWriter output) throws IOException {

        String line;

        while ((line = input.readLine()) != null) {

            System.out.println("Received: " + line);

            String message =
                    socket.getRemoteSocketAddress()
                            + ": " + line;

            if (chatRoom == null) {

                output.println(message);

            } else {

                chatRoom.broadcast(message, output);
            }
        }
    }

    /**
     * Displays the negotiated TLS session information.
     *
     * @param socket the connected socket
     */
    private void printSessionInfo(SSLSocket socket) {

        System.out.println("Client connected: "
                + socket.getRemoteSocketAddress());

        System.out.println("Protocol: "
                + socket.getSession().getProtocol());

        System.out.println("Cipher: "
                + socket.getSession().getCipherSuite());
    }
}