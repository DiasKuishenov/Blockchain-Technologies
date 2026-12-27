package wallet;

import crypto.RSA;

import java.math.BigInteger;

public class Account {

    public final String name;
    public final RSA.Key publicKey;

    public Account(String name, RSA.Key publicKey) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Invalid account name");
        }

        this.name = name;
        this.publicKey = publicKey;
    }

    public String getAddress() {

        return addressOf(publicKey);
    }

    public static String addressOf(RSA.Key publicKey) {

        return publicKey.modulus.toString(16) + ":"
                + publicKey.exponent.toString(16);
    }

    public static RSA.Key keyFromAddress(String address) {

        String[] parts = address.split(":", -1);

        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid address");
        }

        BigInteger modulus = new BigInteger(parts[0], 16);
        BigInteger exponent = new BigInteger(parts[1], 16);

        if (modulus.bitLength() < 512
                || modulus.signum() <= 0
                || exponent.signum() <= 0
                || exponent.compareTo(modulus) >= 0) {

            throw new IllegalArgumentException("Invalid public key");
        }

        RSA.Key key = new RSA.Key(modulus, exponent);

        if (!addressOf(key).equals(address)) {
            throw new IllegalArgumentException("Invalid address format");
        }

        return key;
    }
}