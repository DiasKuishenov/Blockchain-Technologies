package tests;

import blockchain.Block;
import blockchain.Blockchain;
import blockchain.BlockchainStorage;
import transaction.Transaction;
import transaction.TransactionInput;
import transaction.TransactionOutput;
import wallet.Account;
import wallet.Wallet;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class AttackTest {

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("attack-test");

        Path original = directory.resolve("original.txt");

        try {

            Wallet wallet = new Wallet(
                    directory.resolve("test.wallet")
            );

            Blockchain blockchain = new Blockchain(
                    original, wallet
            );

            Account alice = blockchain.createAccount("Alice");
            Account bob = blockchain.createAccount("Bob");

            blockchain.createBlock();

            Transaction transfer = blockchain.transfer(
                    alice.getAddress(),
                    bob.getAddress(),
                    30,
                    "Payment"
            );

            TransactionInput input = transfer.inputs.get(0);

            Transaction duplicate = new Transaction(
                    Transaction.TRANSFER,
                    List.of(new TransactionInput(
                            input.transactionId, input.outputIndex
                    )),
                    transfer.outputs,
                    "Double spending attack",
                    transfer.timestamp + 1
            );

            duplicate.sign(
                    wallet.getPrivateKey(alice.getAddress())
            );

            boolean rejected = false;

            try {
                blockchain.addTransaction(duplicate);
            } catch (IllegalArgumentException e) {
                rejected = true;
            }

            if (!rejected) {
                throw new AssertionError("Waiting double spend: FAIL");
            }

            System.out.println("Waiting double spend: PASS");

            blockchain.createBlock();

            Path amountFile = directory.resolve("amount.txt");

            Blockchain amountAttack = copyChain(
                    original, amountFile, wallet
            );

            Block block = amountAttack.getBlocks().get(2);

            Transaction transaction = block.transactions.get(0);
            TransactionOutput output = transaction.outputs.get(0);

            transaction.outputs.set(0, new TransactionOutput(
                    output.address, 300, output.locked
            ));

            seal(block, wallet);

            checkAttack(
                    amountFile, amountAttack,
                    "Changed amount",
                    "Block 2: Wrong transaction ID"
            );

            Path doubleFile = directory.resolve("double.txt");

            Blockchain doubleAttack = copyChain(
                    original, doubleFile, wallet
            );

            block = doubleAttack.getBlocks().get(2);

            block.transactions.add(1, duplicate);

            seal(block, wallet);

            checkAttack(
                    doubleFile, doubleAttack,
                    "Double spending",
                    "Block 2: Input does not exist or is already spent"
            );

            Path signatureFile = directory.resolve("signature.txt");

            Blockchain signatureAttack = copyChain(
                    original, signatureFile, wallet
            );

            block = signatureAttack.getBlocks().get(2);

            block.transactions.get(0).inputs.get(0).signature =
                    BigInteger.ZERO;

            seal(block, wallet);

            checkAttack(
                    signatureFile, signatureAttack,
                    "Forged signature",
                    "Block 2: Wrong signature"
            );

            Path validatorFile = directory.resolve("validator.txt");

            Blockchain validatorAttack = copyChain(
                    original, validatorFile, wallet
            );

            block = validatorAttack.getBlocks().get(1);

            block.validator = alice.getAddress();

            seal(block, wallet);

            checkAttack(
                    validatorFile, validatorAttack,
                    "Wrong validator",
                    "Block 1: Wrong validator"
            );

            System.out.println("\nAll attacks detected!");

        } finally {

            try (var files = Files.list(directory)) {

                for (Path file : files.toList()) {
                    Files.deleteIfExists(file);
                }
            }

            Files.deleteIfExists(directory);
        }
    }

    private static Blockchain copyChain(
            Path original, Path copy, Wallet wallet)
            throws Exception {

        Files.copy(original, copy);

        return new Blockchain(copy, wallet);
    }

    private static void seal(Block block, Wallet wallet) {

        block.merkleRoot = block.calculateMerkleRoot();
        block.hash = block.calculateHash();

        block.sign(wallet.getPrivateKey(block.validator));
    }

    private static void checkAttack(
            Path file, Blockchain blockchain,
            String name, String expected) throws Exception {

        BlockchainStorage.save(
                file,
                blockchain.getBlocks(),
                blockchain.getWaitingTransactions()
        );

        blockchain.reload();

        String result = blockchain.verify();

        if (!expected.equals(result)) {

            throw new AssertionError(
                    name + ": FAIL. " + result
            );
        }

        System.out.println("\n" + name + ": PASS");
        System.out.println("Detected: " + result);
    }
}