package tests;

import hashing.SHA256;
import blockchain.Block;
import blockchain.Blockchain;
import blockchain.MerkleTree;
import transaction.UTXOSet;
import wallet.Account;
import wallet.Wallet;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class BlockchainTest {

    public static void main(String[] args) throws Exception {

        testHash();
        testMerkleTree();
        testBlockchain();

        System.out.println("\nAll blockchain tests passed!");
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

        check(abc.equals(SHA256.hash("abc")), "Same input");

        String abd = SHA256.hash("abd");
        int changedBits = 0;

        for (int i = 0; i < abc.length(); i++) {

            int first = Integer.parseInt(
                    abc.substring(i, i + 1), 16
            );

            int second = Integer.parseInt(
                    abd.substring(i, i + 1), 16
            );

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

        Path directory = Files.createTempDirectory("blockchain-test");

        Path chainFile = directory.resolve("chain-pos.txt");
        Path walletFile = directory.resolve("main.wallet");
        Path secondFile = directory.resolve("second.wallet");

        try {

            Wallet wallet = new Wallet(walletFile);

            Blockchain blockchain = new Blockchain(
                    chainFile, wallet
            );

            String victor = wallet.getAccounts()
                    .get(0).getAddress();

            check(blockchain.getBlocks().size() == 1,
                    "Genesis block");

            check(blockchain.getState().getBalance(victor, true) == 50,
                    "Genesis stake");

            Account alice = blockchain.createAccount("Alice");
            Account bob = blockchain.createAccount("Bob");

            check(blockchain.getWaitingTransactions().size() == 2,
                    "Waiting faucet transactions");

            Block first = blockchain.createBlock();

            String a = alice.getAddress();
            String b = bob.getAddress();

            UTXOSet state = blockchain.getState();

            check(state.getBalance(a, false) == 100
                            && state.getBalance(b, false) == 100,
                    "Confirmed faucet balances");

            check(first.validator.equals(victor),
                    "First validator");

            check(first.verifySignature(),
                    "Block signature");

            check(state.getBalance(victor, false) == 10,
                    "Validator reward");

            blockchain.transfer(a, b, 30, "Payment");

            blockchain.createBlock();

            state = blockchain.getState();

            check(state.getBalance(a, false) == 70
                            && state.getBalance(b, false) == 130,
                    "Confirmed transfer");

            check(state.getBalance(victor, false) == 20,
                    "Second validator reward");

            boolean rejected = false;

            try {
                blockchain.transfer(a, b, 500, "Invalid payment");
            } catch (IllegalArgumentException e) {
                rejected = true;
            }

            check(rejected, "Insufficient balance");

            blockchain.stake(b, 50);
            blockchain.createBlock();

            state = blockchain.getState();

            check(state.getBalance(b, false) == 80
                            && state.getBalance(b, true) == 50,
                    "Confirmed stake");

            rejected = false;

            try {
                blockchain.transfer(b, a, 130, "Invalid payment");
            } catch (IllegalArgumentException e) {
                rejected = true;
            }

            check(rejected, "Locked balance protection");

            boolean bobSelected = false;

            for (int i = 0; i < 30; i++) {

                Block block = blockchain.createBlock();

                if (block.validator.equals(b)) {
                    bobSelected = true;
                    break;
                }
            }

            check(bobSelected, "Second validator selected");

            check(blockchain.getWaitingTransactions().isEmpty(),
                    "Waiting transactions cleared");

            check(blockchain.verify().equals("Blockchain is valid"),
                    "Valid blockchain");

            Wallet secondWallet = new Wallet(secondFile);

            Blockchain second = new Blockchain(
                    chainFile, secondWallet
            );

            check(second.getBlocks().size()
                            == blockchain.getBlocks().size(),
                    "Shared blockchain file");

            check(second.verify().equals("Blockchain is valid"),
                    "Second client verification");

            check(second.getState().getTotalCoins()
                            == blockchain.getState().getTotalCoins(),
                    "Shared balances");

        } finally {

            Files.deleteIfExists(chainFile);
            Files.deleteIfExists(walletFile);
            Files.deleteIfExists(secondFile);
            Files.deleteIfExists(directory);
        }
    }
}