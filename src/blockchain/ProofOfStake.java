package blockchain;

import hashing.SHA256;

import java.math.BigInteger;
import java.util.Map;
import java.util.TreeMap;

public class ProofOfStake {

    public static String selectValidator(
            String previousHash,
            int blockNumber,
            Map<String, Long> stakes) {

        Map<String, Long> validators = new TreeMap<>(stakes);

        long totalStake = 0;

        for (long stake : validators.values()) {

            if (stake > 0) {
                totalStake += stake;
            }
        }

        if (totalStake == 0) {
            throw new IllegalStateException("No validators");
        }

        String hash = SHA256.hash(
                previousHash + blockNumber
        );

        BigInteger seed = new BigInteger(hash, 16);

        long ticket = seed.mod(
                BigInteger.valueOf(totalStake)
        ).longValue();

        long current = 0;

        for (Map.Entry<String, Long> entry
                : validators.entrySet()) {

            if (entry.getValue() <= 0) {
                continue;
            }

            current += entry.getValue();

            if (current > ticket) {
                return entry.getKey();
            }
        }

        throw new IllegalStateException("Validator not found");
    }
}