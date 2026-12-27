package blockchain;

import transaction.Transaction;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BlockchainStorage {

    public static final Path FILE = Path.of("chain-pos.txt");

    public static boolean exists(Path file) {

        return Files.exists(file);
    }

    public static void save(Path file, List<Block> blocks,
                            List<Transaction> waitingTransactions)
            throws IOException {

        List<String> lines = new ArrayList<>();

        lines.add(String.valueOf(blocks.size()));

        for (Block block : blocks) {

            lines.add(String.valueOf(block.number));
            lines.add(String.valueOf(block.timestamp));
            lines.add(block.previousHash);
            lines.add(block.merkleRoot);
            lines.add(block.validator);
            lines.add(block.hash);

            lines.add(block.signature == null
                    ? "-" : block.signature.toString(16));

            lines.add(String.valueOf(block.transactions.size()));

            for (Transaction transaction : block.transactions) {
                lines.add(transaction.serialize());
            }
        }

        lines.add(String.valueOf(waitingTransactions.size()));

        for (Transaction transaction : waitingTransactions) {
            lines.add(transaction.serialize());
        }

        Files.write(file, lines);
    }

    public static void load(
            Path file,
            List<Block> blocks,
            List<Transaction> waitingTransactions)
            throws IOException {

        blocks.clear();
        waitingTransactions.clear();

        if (!exists(file)) {
            return;
        }

        List<String> lines = Files.readAllLines(file);

        int index = 0;
        int blockCount = Integer.parseInt(lines.get(index++));

        for (int i = 0; i < blockCount; i++) {

            try {

                int number = Integer.parseInt(lines.get(index++));
                long timestamp = Long.parseLong(lines.get(index++));

                String previousHash = lines.get(index++);
                String merkleRoot = lines.get(index++);
                String validator = lines.get(index++);
                String hash = lines.get(index++);
                String signature = lines.get(index++);

                int transactionCount = Integer.parseInt(
                        lines.get(index++)
                );

                List<Transaction> transactions = new ArrayList<>();

                for (int j = 0; j < transactionCount; j++) {

                    transactions.add(Transaction.deserialize(
                            lines.get(index++)
                    ));
                }

                Block block = new Block(
                        number, timestamp, previousHash,
                        validator, transactions
                );

                block.merkleRoot = merkleRoot;
                block.hash = hash;

                if (!signature.equals("-")) {
                    block.signature = new BigInteger(signature, 16);
                }

                blocks.add(block);

            } catch (RuntimeException e) {

                throw new IOException(
                        "Block " + i + ": invalid stored data", e
                );
            }
        }

        int waitingCount = Integer.parseInt(lines.get(index++));

        for (int i = 0; i < waitingCount; i++) {

            waitingTransactions.add(Transaction.deserialize(
                    lines.get(index++)
            ));
        }

        if (index != lines.size()) {
            throw new IOException("Invalid blockchain file");
        }
    }
}