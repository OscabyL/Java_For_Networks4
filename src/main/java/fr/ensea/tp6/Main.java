package fr.ensea.tp6;

import fr.ensea.tp6.server.SSLTCPServer;
import fr.ensea.tp6.client.SSLClient;

/**
 * Entry point of the TP6 application.
 */
public class Main {

    /**
     * Reads the arguments and starts the application.
     *
     * @param args command line arguments
     * @throws Exception if the application cannot start
     */
    public static void main(String[] args) throws Exception {

        if (args.length != 4) {
            printUsage();
            return;
        }

        try {

            switch (args[0]) {

                case "server":
                case "chat-server":
                    startServer(args);
                    break;

                case "client":
                case "chat-client":
                    startClient(args);
                    break;

                default:
                    printUsage();
            }

        } catch (IllegalArgumentException e) {

            System.out.println("Invalid argument: "
                    + e.getMessage());

            printUsage();
        }
    }

    /**
     * Starts the SSL server.
     *
     * @param args server arguments
     * @throws Exception if the server cannot start
     */
    private static void startServer(String[] args)
            throws Exception {

        int port = parsePort(args[1]);

        boolean chatMode = args[0].equals("chat-server");

        SSLTCPServer server = new SSLTCPServer(
                port,
                args[2],
                args[3],
                chatMode);

        server.launch();
    }

    /**
     * Starts the SSL client.
     *
     * @param args client arguments
     * @throws Exception if the client cannot start
     */
    private static void startClient(String[] args)
            throws Exception {

        int port = parsePort(args[2]);

        boolean trustAll = parseTrustAll(args[3]);

        boolean chatMode = args[0].equals("chat-client");

        SSLClient client = new SSLClient(
                args[1],
                port,
                trustAll,
                chatMode);

        client.launch();
    }

    /**
     * Checks and converts a port number.
     *
     * @param value port as a string
     * @return the port number
     */
    private static int parsePort(String value) {

        int port = Integer.parseInt(value);

        if (port < 1 || port > 65535) {

            throw new IllegalArgumentException(
                    "Port must be between 1 and 65535.");
        }

        return port;
    }

    /**
     * Checks and converts the trustAll argument.
     *
     * @param value trustAll as a string
     * @return the boolean value
     */
    private static boolean parseTrustAll(String value) {

        if (!value.equalsIgnoreCase("true")
                && !value.equalsIgnoreCase("false")) {

            throw new IllegalArgumentException(
                    "trustAll must be true or false.");
        }

        return Boolean.parseBoolean(value);
    }

    /**
     * Displays the available command line options.
     */
    private static void printUsage() {

        System.out.println("Usage:");

        System.out.println(
                "server <port> <keystore> <password>");

        System.out.println(
                "client <host> <port> <trustAll>");

        System.out.println(
                "chat-server <port> <keystore> <password>");

        System.out.println(
                "chat-client <host> <port> <trustAll>");
    }
}