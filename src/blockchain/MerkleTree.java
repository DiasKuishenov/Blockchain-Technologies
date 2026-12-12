package blockchain;

import hashing.SHA256;
import java.util.ArrayList;
import java.util.List;

public class MerkleTree {

    private static List<String> hashRecords(List<String> records) {

        List<String> hashes = new ArrayList<>();

        for (String record : records) {
            hashes.add(SHA256.hash(record));
        }

        return hashes;
    }

    private static List<String> nextLevel(List<String> hashes) {

        List<String> next = new ArrayList<>();

        for (int i = 0; i < hashes.size(); i += 2) {

            String left = hashes.get(i);
            String right = left;

            if (i + 1 < hashes.size()) {
                right = hashes.get(i + 1);
            }

            next.add(SHA256.hash(left + right));
        }

        return next;
    }

    public static String getRoot(List<String> records) {

        if (records.isEmpty()) {
            throw new IllegalArgumentException("No records");
        }

        List<String> hashes = hashRecords(records);

        while (hashes.size() > 1) {
            hashes = nextLevel(hashes);
        }

        return hashes.get(0);
    }

    public static List<String> getProof(List<String> records, int index) {

        if (index < 0 || index >= records.size()) {
            throw new IllegalArgumentException("Invalid index");
        }

        List<String> hashes = hashRecords(records);
        List<String> proof = new ArrayList<>();

        while (hashes.size() > 1) {

            int neighbor;

            if (index % 2 == 0) {
                neighbor = index + 1;

                if (neighbor >= hashes.size()) {
                    neighbor = index;
                }
            } else {
                neighbor = index - 1;
            }

            proof.add(hashes.get(neighbor));

            hashes = nextLevel(hashes);
            index = index / 2;
        }

        return proof;
    }

    public static boolean verifyProof(String record, int index,
                                      List<String> proof, String root) {

        if (index < 0) {
            return false;
        }

        String hash = SHA256.hash(record);

        for (String neighbor : proof) {

            if (index % 2 == 0) {
                hash = SHA256.hash(hash + neighbor);
            } else {
                hash = SHA256.hash(neighbor + hash);
            }

            index = index / 2;
        }

        return index == 0 && hash.equals(root);
    }
}