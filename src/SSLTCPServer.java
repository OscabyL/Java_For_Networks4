import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import java.io.IOException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLContext;
import javax.net.ssl.KeyManagerFactory;
import java.security.KeyStore;
import java.io.FileInputStream;

public class SSLTCPServer {

    private int port;
    private String keystorePath;
    private String password;
    private int nextClientId = 0;

    // Constructor
    public SSLTCPServer(int port,String keystorePath, String password) {
        this.port = port;
        this.keystorePath = keystorePath;
        this.password = password;
    }


    private SSLContext createSSLContext(String keystorePath, String password) {

        try {
            // Load the PKCS12 keystore
            KeyStore ks = KeyStore.getInstance("PKCS12");

            try (FileInputStream fis = new FileInputStream(keystorePath)) {
                ks.load(fis, password.toCharArray());
            }

            // Initialize the KeyManagerFactory
            KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
            kmf.init(ks, password.toCharArray());

            // Create and initialize the SSLContext
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(kmf.getKeyManagers(), null, null);

            return context;

        } catch (Exception e) {
            System.err.println("SSLContext error: " + e.getMessage());
            return null;
        }
    }


    // Start the SSL server
    public void launch() {

        try {
            // Create an SSL server socket factory with the new createSSLContext
            SSLServerSocketFactory factory = createSSLContext(keystorePath, password).getServerSocketFactory();


            // Create the SSL server socket
            try (SSLServerSocket serverSocket = (SSLServerSocket) factory.createServerSocket(port)) {

                System.out.println("SSL server started on port " + port);

                // Wait for incoming client connections
                while (true) {

                    // Accept a new client connection
                    SSLSocket clientSocket = (SSLSocket) serverSocket.accept();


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

        SSLTCPServer server = new SSLTCPServer(8443,"/home/louis/Desktop/Cours/3_Informatique/3A_Reseaux_Java/Tps/Tp6/Java_For_Networks4/server.p12", "password123");
        server.launch();
    }
}