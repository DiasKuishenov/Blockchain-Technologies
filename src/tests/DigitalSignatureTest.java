package tests;

import crypto.RSA;
import crypto.DigitalSignature;

import java.math.BigInteger;

public class DigitalSignatureTest {

    public static void main(String[] args) {

        RSA.KeyPair keys = RSA.generateKeys();
        RSA.KeyPair otherKeys = RSA.generateKeys();

        String message = "Alice -> Bob: 30";

        BigInteger signature = DigitalSignature.sign(
                message, keys.privateKey
        );

        check(DigitalSignature.verify(
                        message, signature, keys.publicKey),
                "Valid signature");

        check(!DigitalSignature.verify(
                        "Alice -> Bob: 300",
                        signature, keys.publicKey),
                "Modified message");

        check(!DigitalSignature.verify(
                        message, signature, otherKeys.publicKey),
                "Wrong public key");

        System.out.println("\nAll digital signature tests passed!");
    }

    private static void check(boolean result, String name) {

        if (result) {
            System.out.println(name + ": PASS");
        } else {
            throw new AssertionError(name + ": FAIL");
        }
    }
}