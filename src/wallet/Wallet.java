package wallet;

import crypto.RSA;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Wallet {

    private final Path file;

    private final List<Account> accounts = new ArrayList<>();

    private final Map<String, RSA.Key> privateKeys =
            new HashMap<>();

    public Wallet(Path file) throws IOException {

        this.file = file;

        if (Files.exists(file)) {
            load();
        }
    }

    public Account createAccount(String name) throws IOException {

        if (name == null || name.isBlank()
                || name.contains("\n") || name.contains("\r")) {

            throw new IllegalArgumentException("Invalid account name");
        }

        RSA.KeyPair keys = RSA.generateKeys();

        Account account = new Account(name, keys.publicKey);

        accounts.add(account);

        privateKeys.put(
                account.getAddress(),
                keys.privateKey
        );

        save();

        return account;
    }

    public List<Account> getAccounts() {

        return new ArrayList<>(accounts);
    }

    public RSA.Key getPrivateKey(String address) {

        return privateKeys.get(address);
    }

    public void save() throws IOException {

        List<String> lines = new ArrayList<>();

        lines.add(String.valueOf(accounts.size()));

        for (Account account : accounts) {

            RSA.Key privateKey = privateKeys.get(
                    account.getAddress()
            );

            lines.add(account.name);
            lines.add(account.getAddress());
            lines.add(privateKey.exponent.toString(16));
        }

        Files.write(file, lines);
    }

    public void load() throws IOException {

        accounts.clear();
        privateKeys.clear();

        List<String> lines = Files.readAllLines(file);

        int index = 0;
        int count = Integer.parseInt(lines.get(index++));

        for (int i = 0; i < count; i++) {

            String name = lines.get(index++);
            String address = lines.get(index++);

            BigInteger exponent = new BigInteger(
                    lines.get(index++), 16
            );

            RSA.Key publicKey = Account.keyFromAddress(address);

            RSA.Key privateKey = new RSA.Key(
                    publicKey.modulus,
                    exponent
            );

            Account account = new Account(name, publicKey);

            accounts.add(account);

            privateKeys.put(address, privateKey);
        }
    }
}