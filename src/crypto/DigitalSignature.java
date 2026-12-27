package crypto;

import hashing.SHA256;

import java.math.BigInteger;

public class DigitalSignature {

    public static BigInteger sign(String message,
                                  RSA.Key privateKey) {

        String hash = SHA256.hash(message);

        BigInteger number = new BigInteger(hash, 16);

        return RSA.modPow(
                number,
                privateKey.exponent,
                privateKey.modulus
        );
    }

    public static boolean verify(String message,
                                 BigInteger signature,
                                 RSA.Key publicKey) {

        if (signature.signum() < 0
                || signature.compareTo(publicKey.modulus) >= 0) {
            return false;
        }

        String hash = SHA256.hash(message);

        BigInteger number = new BigInteger(hash, 16);

        BigInteger result = RSA.modPow(
                signature,
                publicKey.exponent,
                publicKey.modulus
        );

        return result.equals(number);
    }
}