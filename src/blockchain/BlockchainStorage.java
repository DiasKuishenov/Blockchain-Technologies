package blockchain;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BlockchainStorage {

    private static final Path FILE = Path.of("chain.txt");

    public static boolean exists() {
        return Files.exists(FILE);
    }

    public static void save(List<Block> blocks,
                            List<String> waitingRecords) throws IOException {

        List<String> lines = new ArrayList<>();

        lines.add(String.valueOf(blocks.size()));

        for (Block block : blocks) {

            lines.add(String.valueOf(block.number));
            lines.add(String.valueOf(block.timestamp));
            lines.add(block.previousHash);
            lines.add(block.merkleRoot);
            lines.add(block.miner);
            lines.add(String.valueOf(block.nonce));
            lines.add(block.hash);

            lines.add(String.valueOf(block.records.size()));
            lines.addAll(block.records);
        }

        lines.add(String.valueOf(waitingRecords.size()));
        lines.addAll(waitingRecords);

        Files.write(FILE, lines);
    }

    public static void load(List<Block> blocks,
                            List<String> waitingRecords) throws IOException {

        blocks.clear();
        waitingRecords.clear();

        if (!exists()) {
            return;
        }

        List<String> lines = Files.readAllLines(FILE);

        int index = 0;
        int blockCount = Integer.parseInt(lines.get(index++));

        for (int i = 0; i < blockCount; i++) {

            int number = Integer.parseInt(lines.get(index++));
            long timestamp = Long.parseLong(lines.get(index++));
            String previousHash = lines.get(index++);
            String merkleRoot = lines.get(index++);
            String miner = lines.get(index++);
            int nonce = Integer.parseInt(lines.get(index++));
            String hash = lines.get(index++);

            int recordCount = Integer.parseInt(lines.get(index++));

            List<String> records = new ArrayList<>();

            for (int j = 0; j < recordCount; j++) {
                records.add(lines.get(index++));
            }

            Block block = new Block(number, timestamp,
                    previousHash, miner, records);

            block.merkleRoot = merkleRoot;
            block.nonce = nonce;
            block.hash = hash;

            blocks.add(block);
        }

        int waitingCount = Integer.parseInt(lines.get(index++));

        for (int i = 0; i < waitingCount; i++) {
            waitingRecords.add(lines.get(index++));
        }
    }
}