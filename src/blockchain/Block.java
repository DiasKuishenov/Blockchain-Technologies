package blockchain;

import crypto.RSA;
import crypto.DigitalSignature;
import hashing.SHA256;
import transaction.Transaction;
import wallet.Account;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

public class Block {

    public int number;
    public long timestamp;
    public String previousHash;
    public String merkleRoot;
    public String validator;
    public String hash;
    public BigInteger signature;
    public List<Transaction> transactions;

    public Block(int number, long timestamp, String previousHash,
                 String validator, List<Transaction> transactions) {

        this.number = number;
        this.timestamp = timestamp;
        this.previousHash = previousHash;
        this.validator = validator;
        this.transactions = new ArrayList<>(transactions);
        this.merkleRoot = calculateMerkleRoot();
        this.hash = calculateHash();
    }

    public List<String> getRecords() {

        List<String> records = new ArrayList<>();

        for (Transaction transaction : transactions) {
            records.add(transaction.serialize());
        }

        return records;
    }

    public String calculateMerkleRoot() {

        return MerkleTree.getRoot(getRecords());
    }

    public String getHeader() {

        return number + "|" + timestamp + "|"
                + previousHash + "|" + merkleRoot + "|"
                + validator;
    }

    public String calculateHash() {

        return SHA256.hash(getHeader());
    }

    public void sign(RSA.Key privateKey) {

        signature = DigitalSignature.sign(
                getHeader(), privateKey
        );
    }

    public boolean verifySignature() {

        if (signature == null) {
            return false;
        }

        return DigitalSignature.verify(
                getHeader(),
                signature,
                Account.keyFromAddress(validator)
        );
    }
}