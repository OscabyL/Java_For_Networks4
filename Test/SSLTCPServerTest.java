import javax.net.ssl.*;
import java.io.*;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.security.KeyStore;

public class SSLTCPServerTest {

    private static final String PATH = "Java_For_Networks4/server.p12";
    private static final String PASSWORD = "password123";
    private static final int PORT = 18443;

    public static void main(String[] args) {

        // Test 1 Constructor
        SSLTCPServer server;

        try {
            server = new SSLTCPServer(PORT, PATH, PASSWORD);

            System.out.println("Test 1 PASS");

        } catch (Exception e) {
            System.out.println("Test 1 FAIL");
            return;
        }





        // Test 2 SSLContext creation
        try {
            // Access the private method using reflection
            Method method = SSLTCPServer.class.getDeclaredMethod(
                    "createSSLContext", String.class, String.class
            );

            method.setAccessible(true);

            SSLContext context = (SSLContext) method.invoke(
                    server, PATH, PASSWORD
            );

            if (context != null) {
                System.out.println("Test 2 PASS");
            } else {
                System.out.println("Test 2 FAIL");
                return;
            }

        } catch (Exception e) {
            System.out.println("Test 2 FAIL - " + e.getMessage());
            return;
        }






        // Test 3 Launch and TLS communication
        try {
            // Start the server in a separate thread
            Thread serverThread = new Thread(server::launch);
            serverThread.setDaemon(true);
            serverThread.start();

            // Give the server time to start
            Thread.sleep(500);

            // Load the server certificate
            KeyStore ks = KeyStore.getInstance("PKCS12");

            try (FileInputStream fis = new FileInputStream(PATH)) {
                ks.load(fis, PASSWORD.toCharArray());
            }

            // Trust the server certificate for this test
            KeyStore trustStore = KeyStore.getInstance("PKCS12");
            trustStore.load(null, null);
            trustStore.setCertificateEntry(
                    "myserver", ks.getCertificate("myserver")
            );

            TrustManagerFactory tmf = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm()
            );
            tmf.init(trustStore);

            // Create the TLS client context
            SSLContext clientContext = SSLContext.getInstance("TLS");
            clientContext.init(null, tmf.getTrustManagers(), null);

            // Connect to the server
            try (SSLSocket socket = (SSLSocket)
                    clientContext.getSocketFactory().createSocket()) {

                socket.connect(new InetSocketAddress("localhost", PORT), 2000);
                socket.setSoTimeout(2000);
                socket.startHandshake();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(socket.getInputStream())
                );

                PrintWriter writer = new PrintWriter(
                        socket.getOutputStream(), true
                );

                // Read the welcome message
                String welcome = reader.readLine();

                // Send a message and read the echo
                writer.println("Hello");
                String response = reader.readLine();

                if (welcome != null &&
                        response != null &&
                        response.contains("Hello")) {

                    System.out.println("Test 3 PASS");

                } else {
                    System.out.println("Test 3 FAIL");
                }

                // Disconnect
                writer.println("quit");
            }

        } catch (Exception e) {
            System.out.println("Test 3 FAIL - " + e.getMessage());
        }
    }
}