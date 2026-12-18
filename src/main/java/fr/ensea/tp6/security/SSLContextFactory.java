package fr.ensea.tp6.security;

import javax.net.ssl.*;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.cert.X509Certificate;

/**
 * Creates SSL contexts for secure communication.
 */
public final class SSLContextFactory {

    /**
     * Prevents the creation of factory objects.
     */
    private SSLContextFactory() {
    }

    /**
     * Creates an SSL context using the server keystore.
     *
     * @param keystorePath path to the keystore
     * @param password keystore password
     * @return the SSL context
     * @throws Exception if the context cannot be created
     */
    public static SSLContext createServerContext(
            String keystorePath, String password)
            throws Exception {

        KeyStore keystore = KeyStore.getInstance("PKCS12");

        try (FileInputStream input =
                     new FileInputStream(keystorePath)) {

            keystore.load(input, password.toCharArray());
        }

        KeyManagerFactory keyManager =
                KeyManagerFactory.getInstance("SunX509");

        keyManager.init(keystore, password.toCharArray());

        SSLContext context = SSLContext.getInstance("TLS");

        context.init(keyManager.getKeyManagers(), null, null);

        return context;
    }

    /**
     * Creates a socket factory for the SSL client.
     *
     * @param trustAll whether to accept all certificates
     * @return the SSL socket factory
     * @throws Exception if the factory cannot be created
     */
    public static SSLSocketFactory createClientFactory(
            boolean trustAll) throws Exception {

        if (!trustAll) {

            return (SSLSocketFactory)
                    SSLSocketFactory.getDefault();
        }

        // Accept all certificates for testing only.
        TrustManager[] trustManagers = {

                new X509TrustManager() {

                    @Override
                    public void checkClientTrusted(
                            X509Certificate[] certificates,
                            String authType) {
                    }

                    @Override
                    public void checkServerTrusted(
                            X509Certificate[] certificates,
                            String authType) {
                    }

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {

                        return new X509Certificate[0];
                    }
                }
        };

        SSLContext context = SSLContext.getInstance("TLS");

        context.init(null, trustManagers, null);

        return context.getSocketFactory();
    }
}