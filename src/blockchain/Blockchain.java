package blockchain;

import crypto.RSA;
import transaction.Transaction;
import transaction.TransactionInput;
import transaction.TransactionOutput;
import transaction.UTXOSet;
import wallet.Account;
import wallet.Wallet;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Blockchain {

    private final Path file;
    private final Wallet wallet;

    private final List<Block> blocks = new ArrayList<>();

    private final List<Transaction> waitingTransactions =
            new ArrayList<>();

    public Blockchain(Wallet wallet) throws IOException {

        this(BlockchainStorage.FILE, wallet);
    }

    public Blockchain(Path file, Wallet wallet) throws IOException {

        this.file = file;
        this.wallet = wallet;

        if (BlockchainStorage.exists(file)) {
            reload();
        } else {
            createGenesis();
        }
    }

    private void createGenesis() throws IOException {

        Account validator = wallet.createAccount("Victor");

        Transaction transaction = new Transaction(
                Transaction.GENESIS,
                List.of(),
                List.of(new TransactionOutput(
                        validator.getAddress(), 50, true
                )),
                validator.name,
                System.currentTimeMillis()
        );

        Block genesis = new Block(
                0,
                System.currentTimeMillis(),
                "0",
                "",
                List.of(transaction)
        );

        blocks.add(genesis);

        save();
    }

    public void reload() throws IOException {

        BlockchainStorage.load(
                file, blocks, waitingTransactions
        );
    }

    private void save() throws IOException {

        BlockchainStorage.save(
                file, blocks, waitingTransactions
        );
    }

    public List<Block> getBlocks() {

        return blocks;
    }

    public List<Transaction> getWaitingTransactions() {

        return waitingTransactions;
    }

    public Account createAccount(String name) throws IOException {

        getPendingState();

        Account account = wallet.createAccount(name);

        Transaction faucet = new Transaction(
                Transaction.FAUCET,
                List.of(),
                List.of(new TransactionOutput(
                        account.getAddress(), 100, false
                )),
                account.name,
                System.currentTimeMillis()
        );

        queue(faucet);

        return account;
    }

    public Transaction transfer(String from, String to,
                                long amount, String note)
            throws IOException {

        return createTransaction(
                Transaction.TRANSFER, from, to, amount, note
        );
    }

    public Transaction stake(String address, long amount)
            throws IOException {

        return createTransaction(
                Transaction.STAKE, address, address,
                amount, "Stake"
        );
    }

    public Transaction unstake(String address, long amount)
            throws IOException {

        return createTransaction(
                Transaction.UNSTAKE, address, address,
                amount, "Unstake"
        );
    }

    private Transaction createTransaction(
            String type, String from, String to,
            long amount, String note) throws IOException {

        UTXOSet state = getPendingState();

        RSA.Key privateKey = wallet.getPrivateKey(from);

        if (privateKey == null) {
            throw new IllegalArgumentException(
                    "Private key not found in wallet"
            );
        }

        boolean lockedInputs = type.equals(Transaction.UNSTAKE);

        List<TransactionInput> inputs = state.selectInputs(
                from, amount, lockedInputs
        );

        long total = 0;

        for (TransactionInput input : inputs) {
            total += state.getOutput(input).amount;
        }

        List<TransactionOutput> outputs = new ArrayList<>();

        outputs.add(new TransactionOutput(
                to, amount, type.equals(Transaction.STAKE)
        ));

        if (total > amount) {

            outputs.add(new TransactionOutput(
                    from, total - amount, lockedInputs
            ));
        }

        Transaction transaction = new Transaction(
                type, inputs, outputs, note,
                System.currentTimeMillis()
        );

        transaction.sign(privateKey);

        addTransaction(transaction);

        return transaction;
    }

    public void addTransaction(Transaction transaction)
            throws IOException {

        if (!transaction.type.equals(Transaction.TRANSFER)
                && !transaction.type.equals(Transaction.STAKE)
                && !transaction.type.equals(Transaction.UNSTAKE)) {

            throw new IllegalArgumentException(
                    "System transactions cannot be added by users"
            );
        }

        queue(transaction);
    }

    private void queue(Transaction transaction)
            throws IOException {

        UTXOSet state = getPendingState();

        state.apply(transaction);

        waitingTransactions.add(transaction);

        save();
    }

    public UTXOSet getPendingState() {

        UTXOSet state = getState();

        applyWaiting(state);

        return state;
    }

    private void applyWaiting(UTXOSet state) {

        for (Transaction transaction : waitingTransactions) {

            if (transaction.type.equals(Transaction.GENESIS)
                    || transaction.type.equals(Transaction.REWARD)) {

                throw new IllegalStateException(
                        "Invalid waiting transaction"
                );
            }

            state.apply(transaction);
        }
    }

    public String getNextValidator() {

        Block previous = blocks.get(blocks.size() - 1);

        return ProofOfStake.selectValidator(
                previous.hash,
                previous.number + 1,
                getState().getStakes()
        );
    }

    public Block createBlock() throws IOException {

        UTXOSet state = getState();

        Block previous = blocks.get(blocks.size() - 1);

        int number = previous.number + 1;

        String validator = ProofOfStake.selectValidator(
                previous.hash, number, state.getStakes()
        );

        RSA.Key privateKey = wallet.getPrivateKey(validator);

        if (privateKey == null) {

            throw new IllegalStateException(
                    "Selected validator: "
                            + state.getNames().get(validator)
                            + ". Private key not found in wallet"
            );
        }

        applyWaiting(state);

        Transaction reward = new Transaction(
                Transaction.REWARD,
                List.of(),
                List.of(new TransactionOutput(
                        validator, 10, false
                )),
                "Block " + number,
                System.currentTimeMillis()
        );

        state.apply(reward);

        List<Transaction> transactions =
                new ArrayList<>(waitingTransactions);

        transactions.add(reward);

        Block block = new Block(
                number,
                System.currentTimeMillis(),
                previous.hash,
                validator,
                transactions
        );

        block.sign(privateKey);

        if (!block.verifySignature()) {
            throw new IllegalStateException("Invalid block signature");
        }

        blocks.add(block);

        waitingTransactions.clear();

        save();

        return block;
    }

    public UTXOSet getState() {

        if (blocks.isEmpty()) {
            throw new IllegalStateException("Blockchain is empty");
        }

        UTXOSet state = new UTXOSet();

        for (int i = 0; i < blocks.size(); i++) {

            try {

                Block block = blocks.get(i);

                if (block.number != i) {
                    throw new IllegalStateException(
                            "Wrong block number"
                    );
                }

                String previousHash = i == 0
                        ? "0" : blocks.get(i - 1).hash;

                if (!block.previousHash.equals(previousHash)) {
                    throw new IllegalStateException(
                            "Wrong previous hash"
                    );
                }

                if (block.transactions.isEmpty()) {
                    throw new IllegalStateException(
                            "No transactions"
                    );
                }

                if (!block.merkleRoot.equals(
                        block.calculateMerkleRoot())) {

                    throw new IllegalStateException(
                            "Wrong Merkle root"
                    );
                }

                if (!block.hash.equals(block.calculateHash())) {

                    throw new IllegalStateException(
                            "Wrong block hash"
                    );
                }

                if (i == 0) {

                    if (!block.validator.isEmpty()
                            || block.signature != null
                            || block.transactions.size() != 1
                            || !block.transactions.get(0).type
                            .equals(Transaction.GENESIS)) {

                        throw new IllegalStateException(
                                "Invalid genesis block"
                        );
                    }

                    state.apply(block.transactions.get(0));

                } else {

                    String expectedValidator =
                            ProofOfStake.selectValidator(
                                    previousHash, i, state.getStakes()
                            );

                    if (!block.validator.equals(expectedValidator)) {

                        throw new IllegalStateException(
                                "Wrong validator"
                        );
                    }

                    if (!block.verifySignature()) {

                        throw new IllegalStateException(
                                "Wrong block signature"
                        );
                    }

                    int rewards = 0;

                    for (Transaction transaction
                            : block.transactions) {

                        if (transaction.type.equals(
                                Transaction.GENESIS)) {

                            throw new IllegalStateException(
                                    "Unexpected genesis transaction"
                            );
                        }

                        if (transaction.type.equals(
                                Transaction.REWARD)) {

                            rewards++;

                            if (transaction.outputs.size() != 1
                                    || !transaction.outputs.get(0)
                                    .address.equals(block.validator)) {

                                throw new IllegalStateException(
                                        "Wrong reward recipient"
                                );
                            }
                        }

                        state.apply(transaction);
                    }

                    if (rewards != 1) {

                        throw new IllegalStateException(
                                "Wrong number of rewards"
                        );
                    }
                }

                long expectedCoins = 50
                        + 100L * (state.getNames().size() - 1)
                        + 10L * i;

                if (state.getTotalCoins() != expectedCoins) {

                    throw new IllegalStateException(
                            "Wrong total coin supply"
                    );
                }

            } catch (RuntimeException e) {

                throw new IllegalStateException(
                        "Block " + i + ": " + e.getMessage()
                );
            }
        }

        return state;
    }

    public String verify() {

        try {

            getState();

            return "Blockchain is valid";

        } catch (RuntimeException e) {

            return e.getMessage();
        }
    }
}