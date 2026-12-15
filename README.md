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
