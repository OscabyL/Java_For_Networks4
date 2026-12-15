public class SSLTCPServerTest {

    public static void main(String[] args) {

        // Test 1: Create an SSLTCPServer object
        try {
            SSLTCPServer server = new SSLTCPServer(
                    8443,
                    "server.p12",
                    "password123"
            );

            if (server != null) {
                System.out.println("Test 1: PASS");
            } else {
                System.out.println("Test 1: FAIL");
            }

        } catch (Exception e) {
            System.out.println("Test 1: FAIL - " + e.getMessage());
        }
    }
}