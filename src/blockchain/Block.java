package blockchain;

import hashing.SHA256;
import java.util.ArrayList;
import java.util.List;

public class Block {

    public int number;
    public long timestamp;
    public String previousHash;
    public String merkleRoot;
    public String miner;
    public int nonce;
    public String hash;
    public List<String> records;

    public Block(int number, long timestamp, String previousHash,
                 String miner, List<String> records) {

        this.number = number;
        this.timestamp = timestamp;
        this.previousHash = previousHash;
        this.miner = miner;
        this.records = new ArrayList<>(records);
        this.nonce = 0;
        this.merkleRoot = MerkleTree.getRoot(this.records);
        this.hash = calculateHash();
    }

    public String getHeader() {

        return number + "|" + timestamp + "|" +
                previousHash + "|" + merkleRoot + "|" +
                miner + "|" + nonce;
    }

    public String calculateHash() {
        return SHA256.hash(getHeader());
    }
}