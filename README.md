# Java_For_Networks4

## 1  A self-signed certificate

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

We test
## 2 SSL server

### Step 3

### Step 4