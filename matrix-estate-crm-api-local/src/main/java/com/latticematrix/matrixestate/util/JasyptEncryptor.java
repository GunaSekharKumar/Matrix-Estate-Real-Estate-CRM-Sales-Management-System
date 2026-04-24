package com.latticematrix.matrixestate.util;

import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import java.security.Security;

@Slf4j
public class JasyptEncryptor {

    public static void main(String[] args) {
        Security.addProvider(new BouncyCastleProvider());
        // 1️⃣ Set your encryption password (keep it safe!)
        String masterPassword = System.getenv("JASYPT_PASSWORD");

        // 2️⃣ Create encryptor
        StandardPBEStringEncryptor textEncryptor = new StandardPBEStringEncryptor();
        textEncryptor.setPassword(masterPassword);
        textEncryptor.setAlgorithm("PBEWithSHA256And256BitAES-CBC-BC");

        // 3️⃣ AWS keys to encrypt
        String keyToEncrypt = "abc";

        // 4️⃣ Encrypt
        String encryptedKey = textEncryptor.encrypt(keyToEncrypt);
        log.info("keyToEncrypt is:{}",keyToEncrypt);
        log.info("Encrypted Key: ENC(" + encryptedKey + ")");
    }
}
