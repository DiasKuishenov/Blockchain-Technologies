package client;

import blockchain.Block;
import blockchain.Blockchain;
import blockchain.MerkleTree;
import transaction.Transaction;
import transaction.TransactionInput;
import transaction.TransactionOutput;
import transaction.UTXOSet;
import wallet.Account;
import wallet.Wallet;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        try {

            System.out.print("Enter wallet name (default: main): ");
            String walletName = scanner.nextLine().trim();

            if (walletName.isEmpty()) {
                walletName = "main";
            }

            if (!walletName.matches("[a-zA-Z0-9_-]+")) {
                throw new IllegalArgumentException("Invalid wallet name");
            }

            Path walletFile = Path.of(walletName + ".wallet");

            Wallet wallet = new Wallet(walletFile);
            Blockchain blockchain = new Blockchain(wallet);

            while (true) {

                blockchain.reload();

                if (Files.exists(walletFile)) {
                    wallet.load();
                }

                System.out.println("\n=== My Blockchain ===");
                System.out.println("Student: Dias Kuishenov");
                System.out.println("Consensus: Proof of Stake");
                System.out.println("Wallet: " + walletName);
                System.out.println("File: chain-pos.txt");
                System.out.println("Blocks: "
                        + blockchain.getBlocks().size());

                System.out.println("\n1. Create account");
                System.out.println("2. Show accounts and balances");
                System.out.println("3. Transfer coins");
                System.out.println("4. Stake coins");
                System.out.println("5. Unstake coins");
                System.out.println("6. Create block");
                System.out.println("7. Verify blockchain");
                System.out.println("8. Show block details");
                System.out.println("9. Search transaction");
                System.out.println("10. Account transactions");
                System.out.println("11. Show waiting transactions");
                System.out.println("12. Check Merkle proof");
                System.out.println("0. Exit");

                System.out.print("\nChoose: ");
                String choice = scanner.nextLine();

                try {

                    blockchain.reload();

                    switch (choice) {

                        case "1":

                            System.out.print("Enter account name: ");

                            Account account = blockchain.createAccount(
                                    scanner.nextLine()
                            );

                            System.out.println("Account created: "
                                    + account.name);

                            System.out.println("Address: "
                                    + account.getAddress());

                            System.out.println(
                                    "Faucet transaction is waiting"
                            );

                            break;

                        case "2":
                            showAccounts(blockchain);
                            break;

                        case "3":
                            transfer(blockchain, wallet, scanner);
                            break;

                        case "4":
                            changeStake(
                                    blockchain, wallet, scanner, true
                            );
                            break;

                        case "5":
                            changeStake(
                                    blockchain, wallet, scanner, false
                            );
                            break;

                        case "6":

                            Block block = blockchain.createBlock();

                            System.out.println(
                                    "Block created successfully"
                            );

                            showBlock(block,
                                    blockchain.getState().getNames());

                            break;

                        case "7":
                            System.out.println(blockchain.verify());
                            break;

                        case "8":

                            showBlock(
                                    chooseBlock(blockchain, scanner),
                                    blockchain.getState().getNames()
                            );

                            break;

                        case "9":
                            searchTransaction(blockchain, scanner);
                            break;

                        case "10":
                            showAccountTransactions(
                                    blockchain, wallet, scanner
                            );
                            break;

                        case "11":

                            for (Transaction transaction
                                    : blockchain.getWaitingTransactions()) {

                                showTransaction(
                                        transaction,
                                        blockchain.getPendingState()
                                                .getNames()
                                );
                            }

                            if (blockchain.getWaitingTransactions()
                                    .isEmpty()) {

                                System.out.println(
                                        "No waiting transactions"
                                );
                            }

                            break;

                        case "12":
                            checkProof(blockchain, scanner);
                            break;

                        case "0":
                            scanner.close();
                            return;

                        default:
                            System.out.println("Invalid choice");
                    }

                } catch (Exception e) {

                    System.out.println("Error: " + e.getMessage());
                }
            }

        } catch (Exception e) {

            System.out.println("Error: " + e.getMessage());
        }
    }

    private static String accountLabel(
            String address, Map<String, String> names) {

        String shortAddress = address.substring(
                0, Math.min(8, address.length())
        );

        return names.getOrDefault(address, "Unknown")
                + " (" + shortAddress + "...)";
    }

    private static void showAccounts(Blockchain blockchain) {

        UTXOSet state = blockchain.getState();
        UTXOSet pending = blockchain.getPendingState();

        System.out.println("\n=== Accounts ===");

        for (String address : pending.getNames().keySet()) {

            System.out.println(
                    accountLabel(address, pending.getNames())
            );

            System.out.println("Available: "
                    + state.getBalance(address, false));

            System.out.println("Locked: "
                    + state.getBalance(address, true));

            if (!state.getNames().containsKey(address)) {
                System.out.println("Status: Waiting for faucet");
            }

            System.out.println();
        }

        System.out.println("Total coins: " + state.getTotalCoins());

        String validator = blockchain.getNextValidator();

        System.out.println("Next validator: "
                + accountLabel(validator, state.getNames()));
    }

    private static String chooseAccount(
            Blockchain blockchain, Wallet wallet,
            Scanner scanner, String prompt, boolean ownedOnly) {

        Map<String, String> names =
                blockchain.getPendingState().getNames();

        List<String> addresses = new ArrayList<>();

        System.out.println("\n" + prompt);

        for (String address : names.keySet()) {

            if (ownedOnly && wallet.getPrivateKey(address) == null) {
                continue;
            }

            addresses.add(address);

            System.out.println(addresses.size() + ". "
                    + accountLabel(address, names));
        }

        if (addresses.isEmpty()) {
            throw new IllegalArgumentException("No accounts");
        }

        System.out.print("Choose account: ");

        int index = Integer.parseInt(scanner.nextLine()) - 1;

        if (index < 0 || index >= addresses.size()) {
            throw new IllegalArgumentException("Invalid account");
        }

        return addresses.get(index);
    }

    private static void transfer(
            Blockchain blockchain, Wallet wallet,
            Scanner scanner) throws Exception {

        String from = chooseAccount(
                blockchain, wallet, scanner, "From:", true
        );

        String to = chooseAccount(
                blockchain, wallet, scanner, "To:", false
        );

        System.out.print("Amount: ");
        long amount = Long.parseLong(scanner.nextLine());

        System.out.print("Note: ");
        String note = scanner.nextLine();

        Transaction transaction = blockchain.transfer(
                from, to, amount, note
        );

        System.out.println("Transaction added");
        System.out.println("ID: " + transaction.id);
    }

    private static void changeStake(
            Blockchain blockchain, Wallet wallet,
            Scanner scanner, boolean stake) throws Exception {

        String address = chooseAccount(
                blockchain, wallet, scanner, "Account:", true
        );

        System.out.print("Amount: ");
        long amount = Long.parseLong(scanner.nextLine());

        Transaction transaction;

        if (stake) {
            transaction = blockchain.stake(address, amount);
        } else {
            transaction = blockchain.unstake(address, amount);
        }

        System.out.println("Transaction added");
        System.out.println("ID: " + transaction.id);
    }

    private static Block chooseBlock(
            Blockchain blockchain, Scanner scanner) {

        System.out.print("Enter block number: ");
        int number = Integer.parseInt(scanner.nextLine());

        List<Block> blocks = blockchain.getBlocks();

        if (number < 0 || number >= blocks.size()) {
            throw new IllegalArgumentException("Invalid block number");
        }

        return blocks.get(number);
    }

    private static void showBlock(
            Block block, Map<String, String> names) {

        System.out.println("\n=== Block " + block.number + " ===");

        System.out.println("Timestamp: "
                + Instant.ofEpochMilli(block.timestamp));

        System.out.println("Previous hash: " + block.previousHash);
        System.out.println("Merkle root: " + block.merkleRoot);
        System.out.println("Hash: " + block.hash);

        if (block.number == 0) {
            System.out.println("Validator: Genesis");
        } else {

            System.out.println("Validator: "
                    + accountLabel(block.validator, names));
        }

        System.out.println("Number of transactions: "
                + block.transactions.size());

        for (Transaction transaction : block.transactions) {
            showTransaction(transaction, names);
        }
    }

    private static void showTransaction(
            Transaction transaction, Map<String, String> names) {

        System.out.println("\nTransaction ID: " + transaction.id);
        System.out.println("Type: " + transaction.type);

        System.out.println("Timestamp: "
                + Instant.ofEpochMilli(transaction.timestamp));

        System.out.println("Note: " + transaction.note);
        System.out.println("Inputs:");

        for (TransactionInput input : transaction.inputs) {

            System.out.println("  " + input.getReference());
            System.out.println("  Signature: " + input.signature);
        }

        if (transaction.inputs.isEmpty()) {
            System.out.println("  No inputs");
        }

        System.out.println("Outputs:");

        for (TransactionOutput output : transaction.outputs) {

            System.out.println("  "
                    + accountLabel(output.address, names)
                    + ": " + output.amount
                    + (output.locked ? " (Locked)" : " (Available)"));
        }
    }

    private static void searchTransaction(
            Blockchain blockchain, Scanner scanner) {

        System.out.print("Enter transaction ID: ");
        String id = scanner.nextLine();

        Map<String, String> names =
                blockchain.getPendingState().getNames();

        for (Block block : blockchain.getBlocks()) {

            for (Transaction transaction : block.transactions) {

                if (transaction.id.equals(id)) {

                    System.out.println("Status: Confirmed");
                    System.out.println("Block: " + block.number);

                    showTransaction(transaction, names);

                    return;
                }
            }
        }

        for (Transaction transaction
                : blockchain.getWaitingTransactions()) {

            if (transaction.id.equals(id)) {

                System.out.println("Status: Waiting");

                showTransaction(transaction, names);

                return;
            }
        }

        System.out.println("Transaction not found");
    }

    private static void showAccountTransactions(
            Blockchain blockchain, Wallet wallet, Scanner scanner) {

        String address = chooseAccount(
                blockchain, wallet, scanner, "Account:", false
        );

        Map<String, TransactionOutput> previousOutputs =
                new HashMap<>();

        boolean found = false;

        for (Block block : blockchain.getBlocks()) {

            for (Transaction transaction : block.transactions) {

                if (showAccountTransaction(
                        transaction, address,
                        "Block " + block.number, previousOutputs)) {

                    found = true;
                }
            }
        }

        for (Transaction transaction
                : blockchain.getWaitingTransactions()) {

            if (showAccountTransaction(
                    transaction, address, "Waiting", previousOutputs)) {

                found = true;
            }
        }

        if (!found) {
            System.out.println("No account transactions");
        }
    }

    private static boolean showAccountTransaction(
            Transaction transaction, String address,
            String location,
            Map<String, TransactionOutput> previousOutputs) {

        long spent = 0;
        long received = 0;

        for (TransactionInput input : transaction.inputs) {

            TransactionOutput previous = previousOutputs.get(
                    input.getReference()
            );

            if (previous != null
                    && previous.address.equals(address)) {

                spent += previous.amount;
            }
        }

        for (int i = 0; i < transaction.outputs.size(); i++) {

            TransactionOutput output = transaction.outputs.get(i);

            if (output.address.equals(address)) {
                received += output.amount;
            }

            previousOutputs.put(
                    transaction.id + ":" + i, output
            );
        }

        if (spent == 0 && received == 0) {
            return false;
        }

        System.out.println("\n" + location
                + " | " + transaction.type
                + " | Change: " + (received - spent));

        System.out.println("Transaction ID: " + transaction.id);

        return true;
    }

    private static void checkProof(
            Blockchain blockchain, Scanner scanner) {

        Block block = chooseBlock(blockchain, scanner);

        List<String> records = block.getRecords();

        for (int i = 0; i < block.transactions.size(); i++) {

            System.out.println(i + ". "
                    + block.transactions.get(i).id);
        }

        System.out.print("Enter transaction index: ");
        int index = Integer.parseInt(scanner.nextLine());

        if (index < 0 || index >= records.size()) {
            throw new IllegalArgumentException("Invalid index");
        }

        List<String> proof = MerkleTree.getProof(records, index);

        System.out.println("Merkle proof:");

        for (String hash : proof) {
            System.out.println(hash);
        }

        boolean valid = MerkleTree.verifyProof(
                records.get(index), index, proof, block.merkleRoot
        );

        System.out.println(valid
                ? "Merkle proof is valid"
                : "Merkle proof is invalid");
    }
}