package tests;

import hashing.SHA256;
import blockchain.Block;
import blockchain.Blockchain;
import blockchain.MerkleTree;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class BlockchainTest {

    public static void main(String[] args) throws Exception {

        testHash();
        testMerkleTree();
        testBlockchain();

        System.out.println("\nAll tests passed!");
    }

    private static void check(boolean result, String name) {

        if (result) {
            System.out.println(name + ": PASS");
        } else {
            throw new AssertionError(name + ": FAIL");
        }
    }

    private static void testHash() {

        String empty = SHA256.hash("");
        String abc = SHA256.hash("abc");

        check(empty.equals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        ), "Empty string");

        check(abc.equals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        ), "SHA-256 abc");

        check(abc.equals(SHA256.hash("abc")),
                "Same input");

        String abd = SHA256.hash("abd");
        int changedBits = 0;

        for (int i = 0; i < abc.length(); i++) {

            int first = Integer.parseInt(
                    abc.substring(i, i + 1), 16);

            int second = Integer.parseInt(
                    abd.substring(i, i + 1), 16);

            int difference = first ^ second;

            while (difference != 0) {
                changedBits += difference & 1;
                difference = difference >>> 1;
            }
        }

        System.out.println("Avalanche effect: "
                + changedBits + "/256 bits changed");
    }

    private static void testMerkleTree() {

        List<String> records = List.of("a", "b", "c");

        check(MerkleTree.getRoot(List.of("a"))
                        .equals(SHA256.hash("a")),
                "Single record");

        check(MerkleTree.getRoot(List.of("a", "b")).equals(
                "62af5c3cb8da3e4f25061e829ebeea5c7513c54949115b1acc225930a90154da"
        ), "Merkle tree with 2 records");

        String root = MerkleTree.getRoot(records);

        check(root.equals(
                "0bdf27bf7ec894ca7cadfe491ec1a3ece840f117989e8c5e9bd7086467bf6c38"
        ), "Merkle tree with 3 records");

        List<String> proof = MerkleTree.getProof(records, 1);

        check(MerkleTree.verifyProof("b", 1, proof, root),
                "Valid Merkle proof");

        check(!MerkleTree.verifyProof("x", 1, proof, root),
                "Invalid Merkle proof");
    }

    private static void testBlockchain() throws Exception {

        Path file = Path.of("chain.txt");

        if (Files.exists(file)) {
            throw new IllegalStateException(
                    "Run tests in a folder without chain.txt");
        }

        try {

            Blockchain blockchain = new Blockchain();

            check(blockchain.getBlocks().size() == 1,
                    "Genesis block");

            blockchain.addRecord("Alice -> Bob: 30");
            blockchain.addRecord("Bob -> Carol: 20");
            blockchain.addRecord("Carol -> Alice: 10");

            Block block = blockchain.mine("Miner1");

            check(block.hash.startsWith("00"),
                    "Proof of Work");

            check(block.records.size() == 4,
                    "Number of records");

            check(block.records.get(0)
                            .equals("reward -> Miner1: 50"),
                    "Mining reward");

            check(blockchain.getWaitingRecords().isEmpty(),
                    "Waiting records cleared");

            Blockchain second = new Blockchain();

            check(second.getBlocks().size() == 2,
                    "Shared file");

            check(second.verify().equals("Blockchain is valid"),
                    "Valid blockchain");

            List<String> lines = Files.readAllLines(file);

            int index = lines.indexOf("Alice -> Bob: 30");

            lines.set(index, "Alice -> Bob: 300");

            Files.write(file, lines);

            second.reload();

            check(second.verify().equals(
                            "Block 1: wrong Merkle root"),
                    "Modified blockchain");

        } finally {
            Files.deleteIfExists(file);
        }
    }
}