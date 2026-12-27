package tests;

import crypto.RSA;

import java.math.BigInteger;
import java.util.List;

public class RSATest {

    public static void main(String[] args) {

        testModPow();
        testRSAExample();
        testRSA();

        System.out.println("\nAll RSA tests passed!");
    }

    private static void check(boolean result, String name) {

        if (result) {
            System.out.println(name + ": PASS");
        } else {
            throw new AssertionError(name + ": FAIL");
        }
    }

    private static void testModPow() {

        BigInteger result = RSA.modPow(
                BigInteger.valueOf(4),
                BigInteger.valueOf(13),
                BigInteger.valueOf(497)
        );

        check(result.equals(BigInteger.valueOf(445)),
                "Modular exponentiation");
    }

    private static void testRSAExample() {

        BigInteger n = BigInteger.valueOf(3233);
        BigInteger e = BigInteger.valueOf(17);
        BigInteger d = BigInteger.valueOf(2753);
        BigInteger message = BigInteger.valueOf(65);

        BigInteger encrypted = RSA.modPow(message, e, n);
        BigInteger decrypted = RSA.modPow(encrypted, d, n);

        check(encrypted.equals(BigInteger.valueOf(2790)),
                "RSA example encryption");

        check(decrypted.equals(message),
                "RSA example decryption");
    }

    private static void testRSA() {

        RSA.KeyPair keys = RSA.generateKeys();
        RSA.KeyPair otherKeys = RSA.generateKeys();

        check(keys.publicKey.modulus.bitLength() >= 512,
                "RSA key size");

        check(!keys.publicKey.modulus.equals(
                        otherKeys.publicKey.modulus),
                "Different key pairs");

        String message = "Hello Blockchain";

        List<BigInteger> encrypted = RSA.encrypt(
                message, keys.publicKey
        );

        String decrypted = RSA.decrypt(
                encrypted, keys.privateKey
        );

        check(message.equals(decrypted),
                "Encryption and decryption");

        String longMessage = message.repeat(20);

        List<BigInteger> encryptedLong = RSA.encrypt(
                longMessage, keys.publicKey
        );

        check(encryptedLong.size() > 1,
                "Message splitting");

        check(longMessage.equals(RSA.decrypt(
                        encryptedLong, keys.privateKey)),
                "Long message decryption");

        boolean wrongKey;

        try {

            String result = RSA.decrypt(
                    encrypted, otherKeys.privateKey
            );

            wrongKey = !message.equals(result);

        } catch (IllegalArgumentException e) {
            wrongKey = true;
        }

        check(wrongKey, "Wrong private key");
    }
}