package tests;

import blockchain.Block;
import blockchain.Blockchain;
import transaction.UTXOSet;
import wallet.Account;
import wallet.Wallet;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ProofOfStakeTest {

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("pos-test");

        Path chainFile = directory.resolve("chain-pos.txt");
        Path walletFile = directory.resolve("test.wallet");

        try {

            Wallet wallet = new Wallet(walletFile);

            Blockchain blockchain = new Blockchain(
                    chainFile, wallet
            );

            Account alice = blockchain.createAccount("Alice");
            Account bob = blockchain.createAccount("Bob");

            blockchain.createBlock();

            blockchain.stake(alice.getAddress(), 30);
            blockchain.stake(bob.getAddress(), 20);

            blockchain.createBlock();

            UTXOSet state = blockchain.getState();

            Map<String, Long> stakes = state.getStakes();
            Map<String, Integer> results = new HashMap<>();

            int totalBlocks = 100;

            for (int i = 0; i < totalBlocks; i++) {

                Block block = blockchain.createBlock();

                int count = results.getOrDefault(
                        block.validator, 0
                );

                results.put(block.validator, count + 1);
            }

            System.out.println("=== Proof of Stake Experiment ===");
            System.out.println("Blocks created: " + totalBlocks);
            System.out.println();

            System.out.printf(
                    "%-12s %-10s %-12s %-10s %-12s%n",
                    "Validator", "Stake", "Expected", "Blocks", "Actual"
            );

            for (String address : stakes.keySet()) {

                String name = state.getNames().get(address);

                long stake = stakes.get(address);

                double expected = 100.0 * stake
                        / state.getTotalLocked();

                int count = results.getOrDefault(address, 0);

                double actual = 100.0 * count / totalBlocks;

                System.out.printf(
                        "%-12s %-10d %-11.1f%% %-10d %-11.1f%%%n",
                        name, stake, expected, count, actual
                );
            }

            System.out.println("\n" + blockchain.verify());

        } finally {

            Files.deleteIfExists(chainFile);
            Files.deleteIfExists(walletFile);
            Files.deleteIfExists(directory);
        }
    }
}