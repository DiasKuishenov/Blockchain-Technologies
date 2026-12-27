package tests;

import crypto.RSA;
import crypto.DigitalSignature;
import wallet.Account;
import wallet.Wallet;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;

public class WalletTest {

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("wallet-test");
        Path file = directory.resolve("test.wallet");

        try {

            Wallet wallet = new Wallet(file);

            Account alice = wallet.createAccount("Alice");
            Account bob = wallet.createAccount("Bob");

            check(wallet.getAccounts().size() == 2,
                    "Account creation");

            check(!alice.getAddress().equals(bob.getAddress()),
                    "Unique addresses");

            check(Files.exists(file),
                    "Wallet file creation");

            Wallet second = new Wallet(file);

            check(second.getAccounts().size() == 2,
                    "Wallet loading");

            check(second.getAccounts().get(0).getAddress()
                            .equals(alice.getAddress()),
                    "Saved address");

            RSA.Key privateKey = second.getPrivateKey(
                    alice.getAddress()
            );

            check(privateKey != null,
                    "Saved private key");

            String message = "Test transaction";

            BigInteger signature = DigitalSignature.sign(
                    message, privateKey
            );

            check(DigitalSignature.verify(
                            message, signature, alice.publicKey),
                    "Loaded key signature");

            System.out.println("\nAll wallet tests passed!");

        } finally {

            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void check(boolean result, String name) {

        if (result) {
            System.out.println(name + ": PASS");
        } else {
            throw new AssertionError(name + ": FAIL");
        }
    }
}