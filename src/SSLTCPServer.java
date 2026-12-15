import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import java.io.IOException;
import java.net.Socket;

public class SSLTCPServer {

    private int port;
    private int nextClientId = 0;

    // Constructor
    public SSLTCPServer(int port) {
        this.port = port;
    }

    // Start the SSL server
    public void launch() {

        try {
            // Create an SSL server socket factory
            SSLServerSocketFactory factory = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();

            // Create the SSL server socket
            try (SSLServerSocket serverSocket = (SSLServerSocket) factory.createServerSocket(port)) {

                System.out.println("SSL server started on port " + port);

                // Wait for incoming client connections
                while (true) {

                    // Accept a new client connection
                    Socket clientSocket = serverSocket.accept();

                    // Assign a unique ID to the client
                    int clientId = ++nextClientId;

                    // Create and start a thread to handle the client
                    new ConnectionThread(clientSocket, clientId).start();

                    // Display the number of active threads
                    System.out.println("Active threads: " + Thread.activeCount());
                }
            }

        } catch (IOException e) {
            System.err.println("SSL server error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {

        SSLTCPServer server = new SSLTCPServer(8443);
        server.launch();
    }
}