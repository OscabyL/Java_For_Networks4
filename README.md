# Java_For_Networks4

## 1.  A self-signed certificate

### Step 1
We generate a key pair and a self-signed certificate using the keytool command:

```bash
keytool -genkeypair -alias myserver -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 -keystore server.p12
```

During the process, `keytool` prompts us to enter several pieces of information. We provide the following:

- Password : password123
- First and last name : localhost
- Other fields : Left at their default values.

The command generates a PKCS12 keystore named server.p12, containing the server's private key and self-signed certificate.

### Step 2 

We inspect what we generate with the following command :
```bash
keytool -list -v -keystore server.p12
```
We obtain :
![Step2.png](Images/Step2.png)

Who is the owner ? The certificate owner is CN=localhost.

Who is the issuer, and what does it tell you about a self-signed certificate ? The issuer is also CN=localhost.

Since the owner and issuer are identical, and the certificate was generated using keytool, this confirms that it is a self-signed certificate. This means that the certificate is signed using its own private key rather than by a trusted Certificate Authority (CA).

Which signature algorithm and key size are used?

- Signature algorithm : SHA384withRSA
- Public key algorithm : RSA
- Key size : 2048 bits

Until when is the certificate valid ? The certificate is valid from December 15, 2026, at 09:36:54 until December 15, 2027, at 09:36:54.

## 2. SSL server

In this part, we create a TCPServer that is also base of the keystore we created before.

### Step 3

We create a server like we did in lab4. The first main change is that that we manage two new strings in the constructor : 
- the keystore path 
- and the password of this keystore

The second main change is the creation and the management of a TLS section by using the provided code. 

```java
private SSLContext createSSLContext(String keystorePath, String password)
        throws Exception {
    KeyStore ks = KeyStore.getInstance("PKCS12");
    try (FileInputStream fis = new FileInputStream(keystorePath)) {
        ks.load(fis, password.toCharArray());
    }
    KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
    kmf.init(ks, password.toCharArray());
    SSLContext context = SSLContext.getInstance("TLS");
    context.init(kmf.getKeyManagers(), null, null); // no TrustManager: server side
    return context;
}
```
This code is providing the followings functions :

- First, the method creates a KeyStore object using the PKCS12 format and loads the server.p12 file with the provided password. This keystore contains the server's private key and its self-signed certificate.

- Next, a KeyManagerFactory is initialized. Its purpose is to manage the server's private key and certificate during the TLS handshake, allowing the server to authenticate itself to clients.

- Then, an SSLContext object is created using the TLS protocol. The context is initialized with the key managers obtained from the KeyManagerFactory. The other two parameters are set to null, meaning that the default trust managers and secure random number generator are used.

- Finally, the method returns the initialized SSLContext, which is used to create an SSLServerSocket. This socket allows the server to accept TLS connections and exchange encrypted data with clients.

The method does not encrypt messages directly. Instead, it provides the cryptographic configuration required for Java to handle TLS communications automatically.


Then we change the serverSocker in order to create a SSLServersocker that use the TLS context to manage the connection.
```java
SSLServerSocketFactory f = createSSLContext(keystorePath, password).getServerSocketFactory();
SSLServerSocket serverSocket = (SSLServerSocket) f.createServerSocket(port);
...
SSLSocket client = (SSLSocket) serverSocket.accept();
```

### Step 4

After some code correction, we launch the server and use the terminal to connect ourself at the localhost address. In this case, the terminal is connected to the server as shown in the following figure. 

![Step4_1.png](Images/Step4_1.png)

The server is indeed working and when a message is written, the server echos it to the client. 

![Step4_2.png](Images/Step4_2.png)

![Step4_3.png](Images/Step4_3.png)

The server presents a self-signed certificate with CN=localhost as both the subject and issuer.

During the TLS handshake, the client and server negotiate a TLS version and a cipher suite. In our case it is :
- Protocol : TLSv1.3
- Cipher : TLS_AES_256_GCM_SHA384

![Step4_4.png](Images/Step4_4.png)


## 3. SSL client

### Step 5

We create an SSLClient like the TCP client from lab3. The difference is that we now use an SSLSocket. We put the TLS configuration in the SSLContextFactory class.

For the first test, we set trustAll to true. The method checkServerTrusted is empty so the client accepts our self-signed certificate.

```java
public void checkServerTrusted(X509Certificate[] certificates,
                               String authType) {
}
```

We launch the server on port 8443, then we start the client with the following arguments:

```text
client localhost 8443 true
```

We send some messages to the server and we receive the echo.

![Step5_SSL_Client.png](Images/Step5_SSL_Client.png)

On the server side, we can see the received messages and the TLS protocol used for the connection.

![Step5_SSL_Server.png](Images/Step5_SSL_Server.png)

Note : the communication is encrypted, but the client does not check the server certificate in this mode.

### Step 6

We change the last argument to false and launch the client again. This time, the TLS handshake fails.

![Step6_Handshake_Failed.png](Images/Step6_Handshake_Failed.png)

We obtain this error because our certificate is self-signed and Java does not trust it by default.

To solve the problem, we export the certificate from server.p12 using the following command:

```bash
keytool -exportcert -alias myserver -keystore server.p12 -storepass password123 -rfc -file server.crt
```

Then we import it in a new trust store:

```bash
keytool -importcert -noprompt -alias myserver -file server.crt -storetype PKCS12 -keystore truststore.p12 -storepass trustpass
```

We can check the content of truststore.p12 with keytool -list -v.

![Step6_Truststore.png](Images/Step6_Truststore.png)

What is the difference between the keystore and the trust store?

- The server keystore contains the private key and the certificate.
- The client trust store contains the trusted certificate, without the private key.

To use the trust store in IDEA, we add the following VM options to the client:

```text
-Djavax.net.ssl.trustStore=truststore.p12
-Djavax.net.ssl.trustStorePassword=trustpass
```

We launch the client with trustAll still set to false. This time, the connection is working and we can send messages to the server.

![Step6_Handshake_Success.png](Images/Step6_Handshake_Success.png)

## 4. Is it really encrypted?

### Step 7

In this part, we use Wireshark to compare the communication with and without TLS.

First, we launch our normal TCP server and connect a client to it. We send the message "Hello Server" and use Follow TCP Stream in Wireshark to display the exchanged messages.

![Step7_TCP_Stream.png](Images/Step7_TCP_Stream.png)

As we can see in the figure, the message sent by the client and the response from the server are directly readable. The communication works, but the content is not protected.

Then, we launch our SSL server and SSL client. We capture the packets on the loopback interface and apply the following filter:

```text
tcp.port == 8443
```

![Step7_TLS_Capture.png](Images/Step7_TLS_Capture.png)

This time, we notice that Wireshark displays TLSv1.3 Application Data packets. We can no longer read the original messages directly without the TLS session keys.

The client and the server are still communicating over TCP, but the data is encrypted by TLS before being transmitted.

What information can we still see ?

- Source and destination IP addresses (127.0.0.1 in our case).
- Source and destination TCP ports.
- Packet sizes.
- Transmission time.

We can also notice some TCP ACK packets. TCP is still used to ensure the transport of the data, while TLS protects the content of the communication.

The main difference between the two tests is that with normal TCP, we can directly read the exchanged messages. With TLS, we can observe the communication but not directly read its content.

## Optional : A minimal secure chat

We modify our server to manage a small chat. We create a ChatRoom class with a CopyOnWriteArrayList to keep the connected clients, because several threads can access the list at the same time.

When a client sends a message, the server sends it to the other clients instead of sending it back to the sender.

```java
for (PrintWriter client : clients) {
    if (client != sender) {
        client.println(message);
    }
}
```

On the client side, we separate the sending and reading of messages so a client can receive a message even if it is not typing.

We launch the chat server on port 8444 and connect three clients. We send a message from one client and check the messages received on the other clients.

![Step8_Chat_Client2.png](Images/Step8_Chat_Client2.png)

![Step8_Chat_Client3.png](Images/Step8_Chat_Client3.png)

Finally, we use the /quit command to disconnect a client.

## Tests

We use JUnit to test the chat, the arguments, the SSL configuration and the communication between several clients. After adding the network tests, we run verify in Maven. We obtain 95% instruction coverage and 90% branch coverage with JaCoCo.

![Step12_Final_Coverage.png](Images/Step12_Final_Coverage.png)

## JAR file

We use Maven to create the JAR file (target/tp6.jar). In IDEA, we run clean and verify in the Maven window.

Before launching the server, we generate our own server.p12 as in Step 1, adding `-ext SAN=dns:localhost` to specify the server name. For certificate validation we also create truststore.p12 as in Step 6.

We can launch the server and the client in two terminals:

```bash
java -jar target/tp6.jar server 8443 server.p12 password123
java -jar target/tp6.jar client localhost 8443 true
```

For the chat, we use the following commands:

```bash
java -jar target/tp6.jar chat-server 8444 server.p12 password123
java -jar target/tp6.jar chat-client localhost 8444 true
```

For the client with certificate validation:

```bash
java -Djavax.net.ssl.trustStore=truststore.p12 -Djavax.net.ssl.trustStorePassword=trustpass -jar target/tp6.jar client localhost 8443 false
```

The generated private key is not needed in Git for the final project. The keystore is generated locally before running the server.
