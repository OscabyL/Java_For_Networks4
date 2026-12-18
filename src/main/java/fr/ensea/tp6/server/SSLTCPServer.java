package fr.ensea.tp6.server;

import fr.ensea.tp6.chat.ChatRoom;
import fr.ensea.tp6.security.SSLContextFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;

import java.io.IOException;
import java.net.SocketException;

/**
 * A multithreaded TCP server using TLS.
 * Supports echo and chat modes.
 */
public class SSLTCPServer implements AutoCloseable {

    private final int port;
    private final String keystorePath;
    private final String password;
    private final boolean chatMode;
    private final ChatRoom chatRoom;

    private volatile SSLServerSocket listener;

    /**
     * Creates a server in echo mode.
     *
     * @param port the listening port
     * @param keystorePath path to the keystore
     * @param password keystore password
     */
    public SSLTCPServer(int port,
                        String keystorePath,
                        String password) {

        this(port, keystorePath, password, false);
    }

    /**
     * Creates a server in echo or chat mode.
     *
     * @param port the listening port
     * @param keystorePath path to the keystore
     * @param password keystore password
     * @param chatMode whether to enable chat mode
     */
    public SSLTCPServer(int port,
                        String keystorePath,
                        String password,
                        boolean chatMode) {

        this.port = port;
        this.keystorePath = keystorePath;
        this.password = password;
        this.chatMode = chatMode;

        this.chatRoom = chatMode ? new ChatRoom() : null;
    }

    /**
     * Starts the server and accepts clients.
     *
     * @throws Exception if the server cannot start
     */
    public void launch() throws Exception {

        SSLContext context =
                SSLContextFactory.createServerContext(
                        keystorePath, password);

        SSLServerSocketFactory factory =
                context.getServerSocketFactory();

        try (SSLServerSocket serverSocket =
                     (SSLServerSocket)
                             factory.createServerSocket(port)) {

            listener = serverSocket;

            System.out.println(
                    "SSL server listening on port "
                            + serverSocket.getLocalPort());

            System.out.println("Mode: "
                    + (chatMode ? "Chat" : "Echo"));

            while (!serverSocket.isClosed()) {

                try {

                    SSLSocket client =
                            (SSLSocket) serverSocket.accept();

                    Thread thread = new Thread(
                            new ClientHandler(client, chatRoom));

                    thread.start();

                } catch (SocketException e) {

                    if (!serverSocket.isClosed()) {
                        throw e;
                    }
                }
            }
        }
    }

    /**
     * Returns the actual listening port.
     *
     * @return the port, or -1 if the server is not running
     */
    public int getLocalPort() {

        SSLServerSocket socket = listener;

        if (socket == null || socket.isClosed()) {
            return -1;
        }

        return socket.getLocalPort();
    }

    /**
     * Returns the number of connected chat clients.
     *
     * @return the number of chat clients
     */
    int getChatClientCount() {

        if (chatRoom == null) {
            return 0;
        }

        return chatRoom.getClientCount();
    }

    /**
     * Stops the server from accepting new connections.
     * Connected clients can close their own sockets.
     *
     * @throws IOException if the socket cannot be closed
     */
    @Override
    public void close() throws IOException {

        SSLServerSocket socket = listener;

        if (socket != null) {
            socket.close();
        }
    }
}