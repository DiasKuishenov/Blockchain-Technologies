package client;

import blockchain.Block;
import blockchain.Blockchain;
import blockchain.MerkleTree;

import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter miner name: ");
        String miner = scanner.nextLine();

        try {

            Blockchain blockchain = new Blockchain();

            while (true) {

                blockchain.reload();

                System.out.println("\n=== My Blockchain ===");
                System.out.println("Student: Dias Kuishenov");
                System.out.println("Interface: automatic");
                System.out.println("Miner: " + miner);
                System.out.println("File: chain.txt");
                System.out.println("Blocks: " + blockchain.getBlocks().size());

                System.out.println("\n1. Add a record");
                System.out.println("2. Show waiting records");
                System.out.println("3. Mine");
                System.out.println("4. Verify");
                System.out.println("5. Show blocks and block details");
                System.out.println("6. Check a record with a Merkle proof");
                System.out.println("0. Exit");

                System.out.print("\nChoose: ");
                String choice = scanner.nextLine();

                blockchain.reload();

                switch (choice) {

                    case "1":
                        System.out.print("Enter record: ");
                        String record = scanner.nextLine();
                        blockchain.addRecord(record);
                        System.out.println("Record added");
                        break;

                    case "2":
                        showWaitingRecords(blockchain);
                        break;

                    case "3":
                        Block block = blockchain.mine(miner);
                        System.out.println("Block mined successfully");
                        showBlock(block);
                        break;

                    case "4":
                        System.out.println(blockchain.verify());
                        break;

                    case "5":
                        for (Block current : blockchain.getBlocks()) {
                            showBlock(current);
                        }
                        break;

                    case "6":
                        checkProof(blockchain, scanner);
                        break;

                    case "0":
                        scanner.close();
                        return;

                    default:
                        System.out.println("Invalid choice");
                }
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void showWaitingRecords(Blockchain blockchain) {

        List<String> records = blockchain.getWaitingRecords();

        if (records.isEmpty()) {
            System.out.println("No waiting records");
            return;
        }

        for (int i = 0; i < records.size(); i++) {
            System.out.println(i + ". " + records.get(i));
        }
    }

    private static void showBlock(Block block) {

        System.out.println("\n=== Block " + block.number + " ===");
        System.out.println("Timestamp: " + block.timestamp);
        System.out.println("Miner: " + block.miner);
        System.out.println("Previous hash: " + block.previousHash);
        System.out.println("Merkle root: " + block.merkleRoot);
        System.out.println("Nonce: " + block.nonce);
        System.out.println("Hash: " + block.hash);
        System.out.println("Number of records: " + block.records.size());

        System.out.println("Records:");

        for (int i = 0; i < block.records.size(); i++) {
            System.out.println(i + ". " + block.records.get(i));
        }
    }

    private static void checkProof(Blockchain blockchain, Scanner scanner) {

        System.out.print("Enter block number: ");
        int number = Integer.parseInt(scanner.nextLine());

        if (number < 0 || number >= blockchain.getBlocks().size()) {
            System.out.println("Invalid block number");
            return;
        }

        Block block = blockchain.getBlocks().get(number);

        for (int i = 0; i < block.records.size(); i++) {
            System.out.println(i + ". " + block.records.get(i));
        }

        System.out.print("Enter record index: ");
        int index = Integer.parseInt(scanner.nextLine());

        if (index < 0 || index >= block.records.size()) {
            System.out.println("Invalid record index");
            return;
        }

        String record = block.records.get(index);

        List<String> proof = MerkleTree.getProof(block.records, index);

        System.out.println("Record: " + record);
        System.out.println("Merkle proof:");

        for (String hash : proof) {
            System.out.println(hash);
        }

        boolean valid = MerkleTree.verifyProof(
                record, index, proof, block.merkleRoot
        );

        if (valid) {
            System.out.println("Merkle proof is valid");
        } else {
            System.out.println("Merkle proof is invalid");
        }
    }
}