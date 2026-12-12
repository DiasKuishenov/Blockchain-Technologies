package blockchain;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Blockchain {

    private final List<Block> blocks = new ArrayList<>();
    private final List<String> waitingRecords = new ArrayList<>();

    private static final int REWARD = 50;
    private static final String DIFFICULTY = "00";

    public Blockchain() throws IOException {

        if (BlockchainStorage.exists()) {
            reload();
        } else {

            List<String> records = new ArrayList<>();
            records.add("Genesis Block");

            Block genesis = new Block(
                    0,
                    System.currentTimeMillis(),
                    "0",
                    "Genesis",
                    records
            );

            blocks.add(genesis);

            save();
        }
    }

    public void reload() throws IOException {
        BlockchainStorage.load(blocks, waitingRecords);
    }

    private void save() throws IOException {
        BlockchainStorage.save(blocks, waitingRecords);
    }

    public List<Block> getBlocks() {
        return blocks;
    }

    public List<String> getWaitingRecords() {
        return waitingRecords;
    }

    public void addRecord(String record) throws IOException {

        waitingRecords.add(record);
        save();
    }

    public Block mine(String miner) throws IOException {

        List<String> records = new ArrayList<>();

        records.add("reward -> " + miner + ": " + REWARD);
        records.addAll(waitingRecords);

        Block previousBlock = blocks.get(blocks.size() - 1);

        Block block = new Block(
                previousBlock.number + 1,
                System.currentTimeMillis(),
                previousBlock.hash,
                miner,
                records
        );

        while (!block.hash.startsWith(DIFFICULTY)) {

            block.nonce++;
            block.hash = block.calculateHash();
        }

        blocks.add(block);
        waitingRecords.clear();

        save();

        return block;
    }

    public String verify() {

        if (blocks.isEmpty()) {
            return "Blockchain is empty";
        }

        for (int i = 0; i < blocks.size(); i++) {

            Block block = blocks.get(i);

            if (block.number != i) {
                return "Block " + i + ": wrong block number";
            }

            String previousHash = "0";

            if (i > 0) {
                previousHash = blocks.get(i - 1).hash;
            }

            if (!block.previousHash.equals(previousHash)) {
                return "Block " + i + ": wrong previous hash";
            }

            if (block.records.isEmpty()) {
                return "Block " + i + ": no records";
            }

            String root = MerkleTree.getRoot(block.records);

            if (!block.merkleRoot.equals(root)) {
                return "Block " + i + ": wrong Merkle root";
            }

            if (!block.hash.equals(block.calculateHash())) {
                return "Block " + i + ": wrong block hash";
            }

            if (i > 0 && !block.hash.startsWith(DIFFICULTY)) {
                return "Block " + i + ": invalid Proof of Work";
            }
        }

        return "Blockchain is valid";
    }
}