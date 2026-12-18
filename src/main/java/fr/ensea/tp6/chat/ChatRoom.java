package fr.ensea.tp6.chat;

import java.io.PrintWriter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages the clients connected to the chat room.
 */
public class ChatRoom {

    private final List<PrintWriter> clients =
            new CopyOnWriteArrayList<>();

    /**
     * Adds a client to the chat room.
     *
     * @param client the client writer
     */
    public void addClient(PrintWriter client) {
        clients.add(client);
    }

    /**
     * Removes a disconnected client.
     *
     * @param client the client writer
     */
    public void removeClient(PrintWriter client) {
        clients.remove(client);
    }

    /**
     * Sends a message to all clients except the sender.
     *
     * @param message the message to send
     * @param sender the sender of the message
     */
    public void broadcast(String message, PrintWriter sender) {

        for (PrintWriter client : clients) {

            if (client != sender) {
                client.println(message);
            }
        }
    }

    /**
     * Returns the number of connected clients.
     *
     * @return the number of clients
     */
    public int getClientCount() {
        return clients.size();
    }
}