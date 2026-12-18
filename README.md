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

From this part, we reorganized the project with Maven and Java packages. The first steps above describe our initial server. In the final version, we separated the TLS configuration into `SSLContextFactory`, the server into `SSLTCPServer` and the connection with each client into `ClientHandler`. We also added a `Main` class to launch the different modes from the terminal.

### Step 5

We create an SSLClient based on the TCP client used in the previous lab. The client connects to the server by using an SSLSocket and starts the TLS handshake before sending messages.

We first test the client with trustAll set to true. To do this, we use a TrustManager that accepts all certificates. The following code is the part that allows us to accept the self-signed certificate for our test:

```java
public void checkServerTrusted(X509Certificate[] certificates,
                               String authType) {
}
```

We launch the server on port 8443 and start the client with the following arguments:

```text
client localhost 8443 true
```

We send three messages to the server. As shown in the following figure, the server receives the messages and uses TLSv1.3 with the cipher suite TLS_AES_256_GCM_SHA384.

![Step5_SSL_Server.png](Images/Step5_SSL_Server.png)

The server returns the message with the client address. Even if the communication is encrypted, the client does not check the identity of the server in this mode. This is why trustAll should only be used for testing.

### Step 6

For the second test, we change the trustAll argument from true to false in order to verify the server certificate.

```text
client localhost 8443 false
```

At the beginning, the connection is not working. We obtain the following error:

![Step6_Handshake_Failed.png](Images/Step6_Handshake_Failed.png)

Why does the handshake fail? Our certificate is self-signed and it is not present in the default Java trust store. The client refuses the TLS connection because it cannot find a trusted certification path.

To solve this problem, we export the certificate from server.p12 using keytool.

```bash
keytool -exportcert -alias myserver -keystore server.p12 -storepass password123 -rfc -file server.crt
```

Then we import the certificate into a new trust store:

```bash
keytool -importcert -noprompt -alias myserver -file server.crt -storetype PKCS12 -keystore truststore.p12 -storepass trustpass
```

We display the content of this file with the following command:

```bash
keytool -list -v -keystore truststore.p12 -storepass trustpass
```

What is the difference between the keystore and the trust store?

- server.p12 contains the private key and the certificate of our server.
- truststore.p12 contains the certificate that we want the client to trust. It does not contain the private key.

To use the trust store, we add the following VM options to the client configuration in IntelliJ IDEA:

```text
-Djavax.net.ssl.trustStore=truststore.p12
-Djavax.net.ssl.trustStorePassword=trustpass
```

We keep trustAll set to false. With the correct trust store, the TLS handshake can now succeed without accepting all certificates. The client also checks that the server name matches the certificate.

## 4. Is it really encrypted?

### Step 7

We use Wireshark to check if the messages can be read on the network. Since our client and server are running on the same computer, we select the loopback interface and use the following filter:

```text
tcp.port == 8443
```

We send several messages to the SSL server. In the capture, we notice TCP packets and TLS 1.3 Application Data instead of the original text.

![Step7_TLS_Capture.png](Images/Step7_TLS_Capture.png)

To compare the two cases, we reuse a normal TCP server from our previous lab (TP5). We send the message Hello Server and use the Follow TCP Stream option in Wireshark.

With normal TCP, we can directly read the message and the echo from the server. With TLS, we cannot directly read the same message in the captured stream without the session keys.

![Step7_TCP_TLS_Comparison.png](Images/Step7_TCP_TLS_Comparison.png)

What can an attacker on the network still see?

The IP addresses, TCP ports, packet sizes and timing of the packets are still visible. TLS protects the content of the application messages, but it does not hide all the information about the communication.

## 5. A minimal secure chat

### Step 8

In this part, we modify our multithreaded SSL server to create a small chat. We keep the original echo mode and add a chat mode.

We create a ChatRoom class to store the connected clients. We use a CopyOnWriteArrayList because several threads can access the list at the same time.

Instead of sending a message back to the same client, we send it to the other clients:

```java
for (PrintWriter client : clients) {
    if (client != sender) {
        client.println(message);
    }
}
```

On the client side, we need to send and receive messages independently. A client can receive a message from another client even when it is not typing anything.

We use port 8444 for the chat server. For the testing mode, we launch three clients and use the same TLS configuration as for the SSL echo server.

Our network integration tests check that a message sent by one client is received by the other clients. We also check that the remaining clients can continue to communicate after one client leaves the room.

To leave the chat, the client can use the /quit command.

## 6. Command line arguments

### Step 9

We add a Main class to choose the application mode using the arguments given in the terminal.

| Mode | Arguments |
|---|---|
| server | port keystore password |
| client | host port trustAll |
| chat-server | port keystore password |
| chat-client | host port trustAll |

We also check the arguments given by the user. For example, the port must be between 1 and 65535 and trustAll must be true or false. Otherwise, the application displays an error message and the available commands.

## 7. Unit testing and code coverage

### Step 10

We use JUnit to test the application instead of repeating all the tests manually. At first, we test the functions of ChatRoom, the command line arguments and the SSL context.

The tests are placed in src/test/java. We use temporary certificates in the tests so that the test suite does not depend on the certificate generated for the manual experiments.

We then use JaCoCo to check the code coverage. At this step, we obtain an instruction coverage of 26%. We notice that the server and client packages are not covered by the first tests.

![Step10_Initial_Coverage.png](Images/Step10_Initial_Coverage.png)

### Step 11

To improve this result, we add network integration tests. These tests start the server on an available port and connect clients automatically.

We test the following cases:

- Two clients connected to the SSL echo server.
- Messages sent between three chat clients.
- The SSL client in testing mode.
- Rejection of an untrusted certificate.
- Communication with a trusted certificate.

After adding these tests, the instruction coverage increases from 26% to 83%.

![Step11_Improved_Coverage.png](Images/Step11_Improved_Coverage.png)

### Step 12

Finally, we add more tests for the real SSL chat client, the server shutdown and the command line arguments with a missing keystore.

The final suite contains 27 test methods. We obtain the following result with JaCoCo:

![Step12_Final_Coverage.png](Images/Step12_Final_Coverage.png)

| Metric | Final result |
|---|---:|
| Instruction coverage | 95.49% (678/710) |
| Branch coverage | 90.16% (55/61) |
| Line coverage | 92.48% (209/226) |
| Method coverage | 91.67% (33/36) |
| Class coverage | 100% (7/7) |

We can notice that the instruction coverage reaches 95%, but some exception handling and other branches are still not covered. The coverage does not mean that all possible errors have been tested.

## 8. Building and running the final application

### Step 13

We use Maven to compile the project, run the tests and create an executable JAR file. Java 17 or higher is required. We performed the lab using Java 21.

In IntelliJ IDEA, we open the project as a Maven project using pom.xml. We run clean and verify in the Maven Lifecycle window.
If Maven is installed in the terminal, we can also use:

```bash
mvn clean verify
```

The JAR is created in target/tp6.jar and the JaCoCo report is available in target/site/jacoco/index.html.

The following commands are executed from the root directory of the project.

Before launching the application, create the server keystore using the command in Step 1, or use the following command for the final version. We add the server name localhost in the SAN extension:

```bash
keytool -genkeypair -alias myserver -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 -keystore server.p12 -ext SAN=dns:localhost -dname "CN=localhost, OU=3RTS, O=ENSEA, L=Cergy, ST=France, C=FR" -storepass password123
```

To launch the server and the client in testing mode, we use two different terminals:

```bash
java -jar target/tp6.jar server 8443 server.p12 password123
```

```bash
java -jar target/tp6.jar client localhost 8443 true
```

For certificate validation, first create truststore.p12 using the commands in Step 6. Then launch the client:

```bash
java -Djavax.net.ssl.trustStore=truststore.p12 -Djavax.net.ssl.trustStorePassword=trustpass -jar target/tp6.jar client localhost 8443 false
```

To use the secure chat, we launch the chat server on port 8444:

```bash
java -jar target/tp6.jar chat-server 8444 server.p12 password123
```

We open other terminals to launch the chat clients:

```bash
java -jar target/tp6.jar chat-client localhost 8444 true
```

For the verified chat mode, we can use:

```bash
java -Djavax.net.ssl.trustStore=truststore.p12 -Djavax.net.ssl.trustStorePassword=trustpass -jar target/tp6.jar chat-client localhost 8444 false
```

The passwords used here are only examples for the lab. For the final version each user should generate their own keystore and trust store, and the private key should not be committed to GitHub.
