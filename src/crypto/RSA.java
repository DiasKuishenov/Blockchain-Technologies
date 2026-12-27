package crypto;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RSA {

    private static final Random RANDOM = new Random();
    private static final BigInteger E = BigInteger.valueOf(65537);

    public static class Key {

        public final BigInteger modulus;
        public final BigInteger exponent;

        public Key(BigInteger modulus, BigInteger exponent) {
            this.modulus = modulus;
            this.exponent = exponent;
        }
    }

    public static class KeyPair {

        public final Key publicKey;
        public final Key privateKey;

        public KeyPair(Key publicKey, Key privateKey) {
            this.publicKey = publicKey;
            this.privateKey = privateKey;
        }
    }

    public static BigInteger modPow(BigInteger base,
                                    BigInteger exponent,
                                    BigInteger modulus) {

        if (modulus.signum() <= 0 || exponent.signum() < 0) {
            throw new IllegalArgumentException("Invalid arguments");
        }

        BigInteger result = BigInteger.ONE.mod(modulus);
        base = base.mod(modulus);

        while (exponent.signum() > 0) {

            if (exponent.testBit(0)) {
                result = result.multiply(base).mod(modulus);
            }

            base = base.multiply(base).mod(modulus);
            exponent = exponent.divide(BigInteger.TWO);
        }

        return result;
    }

    private static BigInteger gcd(BigInteger a, BigInteger b) {

        while (!b.equals(BigInteger.ZERO)) {

            BigInteger remainder = a.remainder(b);

            a = b;
            b = remainder;
        }

        return a;
    }

    private static BigInteger inverse(BigInteger number,
                                      BigInteger modulus) {

        BigInteger a = modulus;
        BigInteger b = number;
        BigInteger x = BigInteger.ZERO;
        BigInteger y = BigInteger.ONE;

        while (!b.equals(BigInteger.ZERO)) {

            BigInteger quotient = a.divide(b);
            BigInteger remainder = a.subtract(quotient.multiply(b));
            BigInteger next = x.subtract(quotient.multiply(y));

            a = b;
            b = remainder;
            x = y;
            y = next;
        }

        if (!a.equals(BigInteger.ONE)) {
            throw new IllegalArgumentException("Inverse does not exist");
        }

        return x.mod(modulus);
    }

    private static boolean isPrime(BigInteger number) {

        if (number.equals(BigInteger.TWO)
                || number.equals(BigInteger.valueOf(3))) {
            return true;
        }

        if (number.compareTo(BigInteger.TWO) < 0
                || !number.testBit(0)) {
            return false;
        }

        BigInteger last = number.subtract(BigInteger.ONE);
        BigInteger d = last;
        int s = 0;

        while (!d.testBit(0)) {

            d = d.divide(BigInteger.TWO);
            s++;
        }

        for (int i = 0; i < 24; i++) {

            BigInteger a;

            do {
                a = new BigInteger(number.bitLength(), RANDOM);

            } while (a.compareTo(BigInteger.TWO) < 0
                    || a.compareTo(last) >= 0);

            BigInteger x = modPow(a, d, number);

            if (x.equals(BigInteger.ONE) || x.equals(last)) {
                continue;
            }

            boolean passed = false;

            for (int j = 1; j < s; j++) {

                x = x.multiply(x).mod(number);

                if (x.equals(last)) {
                    passed = true;
                    break;
                }
            }

            if (!passed) {
                return false;
            }
        }

        return true;
    }

    private static BigInteger generatePrime() {

        BigInteger number;

        do {
            number = new BigInteger(256, RANDOM)
                    .setBit(255)
                    .setBit(0);

        } while (!isPrime(number));

        return number;
    }

    public static KeyPair generateKeys() {

        while (true) {

            BigInteger p = generatePrime();
            BigInteger q = generatePrime();

            if (p.equals(q)) {
                continue;
            }

            BigInteger n = p.multiply(q);

            BigInteger phi = p.subtract(BigInteger.ONE)
                    .multiply(q.subtract(BigInteger.ONE));

            if (n.bitLength() < 512
                    || !gcd(E, phi).equals(BigInteger.ONE)) {
                continue;
            }

            BigInteger d = inverse(E, phi);

            return new KeyPair(
                    new Key(n, E),
                    new Key(n, d)
            );
        }
    }

    private static BigInteger transform(BigInteger number,
                                        Key key) {

        if (number.signum() < 0
                || number.compareTo(key.modulus) >= 0) {
            throw new IllegalArgumentException(
                    "Number is outside key range"
            );
        }

        return modPow(number, key.exponent, key.modulus);
    }

    public static List<BigInteger> encrypt(String message,
                                           Key publicKey) {

        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        List<BigInteger> encrypted = new ArrayList<>();

        int blockSize = (publicKey.modulus.bitLength() - 2) / 8;

        if (blockSize < 1) {
            throw new IllegalArgumentException("Key is too small");
        }

        for (int i = 0; i < data.length; i += blockSize) {

            int length = Math.min(blockSize, data.length - i);

            byte[] block = new byte[length + 1];
            block[0] = 1;

            for (int j = 0; j < length; j++) {
                block[j + 1] = data[i + j];
            }

            encrypted.add(
                    transform(new BigInteger(block), publicKey)
            );
        }

        return encrypted;
    }

    public static String decrypt(List<BigInteger> encrypted,
                                 Key privateKey) {

        ByteArrayOutputStream result = new ByteArrayOutputStream();

        for (BigInteger number : encrypted) {

            byte[] block = transform(number, privateKey)
                    .toByteArray();

            if (block.length < 2 || block[0] != 1) {
                throw new IllegalArgumentException(
                        "Invalid message or key"
                );
            }

            result.write(block, 1, block.length - 1);
        }

        return new String(
                result.toByteArray(),
                StandardCharsets.UTF_8
        );
    }
}