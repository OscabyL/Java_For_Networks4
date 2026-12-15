import java.io.*;
import java.net.Socket;
import java.time.LocalDateTime;

public class ConnectionThread extends Thread {

    private final Socket clientSocket;
    private final int clientId;

    // Constructor: initialize the client socket and ID
    public ConnectionThread(Socket clientSocket, int clientId) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;

        // Give a name to the thread
        setName("ClientHandler-" + clientId);
    }

    @Override
    public void run() {

        // Display connection information
        System.out.println(LocalDateTime.now()
                + " - Client " + clientId
                + " connected from " + clientSocket.getInetAddress());

        try {
            // Create input and output streams
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream()));

            PrintWriter writer = new PrintWriter(
                    clientSocket.getOutputStream(), true);

            // Send a welcome message
            writer.println("Welcome client " + clientId);

            String message;

            // Read messages until the client disconnects or sends "quit"
            while ((message = reader.readLine()) != null) {

                System.out.println("Client " + clientId + ": " + message);

                // Stop communication when the client sends "quit"
                if (message.equalsIgnoreCase("quit")) {
                    break;
                }

                // Send the received message back to the client
                writer.println(message);
            }

        } catch (IOException e) {
            System.err.println("Client " + clientId
                    + " error: " + e.getMessage());

        } finally {
            // Always close the connection
            cleanup();
        }
    }

    // Close the socket and log the disconnection
    private void cleanup() {

        try {
            clientSocket.close();

            System.out.println(LocalDateTime.now()
                    + " - Client " + clientId + " disconnected.");

        } catch (IOException e) {
            System.err.println("Error closing client "
                    + clientId + ": " + e.getMessage());
        }
    }
}