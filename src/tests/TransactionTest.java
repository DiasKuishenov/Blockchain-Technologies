package tests;

import crypto.RSA;
import transaction.Transaction;
import transaction.TransactionInput;
import transaction.TransactionOutput;
import transaction.UTXOSet;
import wallet.Account;

import java.util.List;

public class TransactionTest {

    public static void main(String[] args) {

        RSA.KeyPair victor = RSA.generateKeys();
        RSA.KeyPair alice = RSA.generateKeys();
        RSA.KeyPair bob = RSA.generateKeys();

        String v = Account.addressOf(victor.publicKey);
        String a = Account.addressOf(alice.publicKey);
        String b = Account.addressOf(bob.publicKey);

        UTXOSet utxo = new UTXOSet();

        Transaction genesis = new Transaction(
                Transaction.GENESIS,
                List.of(),
                List.of(new TransactionOutput(v, 50, true)),
                "Victor", 0
        );

        utxo.apply(genesis);

        Transaction faucetAlice = new Transaction(
                Transaction.FAUCET,
                List.of(),
                List.of(new TransactionOutput(a, 100, false)),
                "Alice", 1
        );

        Transaction faucetBob = new Transaction(
                Transaction.FAUCET,
                List.of(),
                List.of(new TransactionOutput(b, 100, false)),
                "Bob", 2
        );

        utxo.apply(faucetAlice);
        utxo.apply(faucetBob);

        check(utxo.getBalance(v, true) == 50,
                "Genesis stake");

        check(utxo.getBalance(a, false) == 100
                        && utxo.getBalance(b, false) == 100,
                "Faucet balances");

        Transaction transfer = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(faucetAlice.id, 0)),
                List.of(
                        new TransactionOutput(b, 30, false),
                        new TransactionOutput(a, 70, false)
                ),
                "Payment", 3
        );

        transfer.sign(alice.privateKey);

        check(utxo.validate(transfer) == null,
                "Valid transfer");

        Transaction restored = Transaction.deserialize(
                transfer.serialize()
        );

        check(restored.serialize().equals(transfer.serialize()),
                "Transaction serialization");

        Transaction wrongSignature = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(faucetAlice.id, 0)),
                transfer.outputs,
                "Payment", 4
        );

        wrongSignature.sign(bob.privateKey);

        check("Wrong signature".equals(
                        utxo.validate(wrongSignature)),
                "Wrong signature");

        Transaction invalidAmount = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(faucetAlice.id, 0)),
                List.of(new TransactionOutput(b, -10, false)),
                "Invalid payment", 5
        );

        invalidAmount.sign(alice.privateKey);

        check("Invalid amount".equals(
                        utxo.validate(invalidAmount)),
                "Negative amount");

        Transaction wrongTotal = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(faucetAlice.id, 0)),
                List.of(new TransactionOutput(b, 500, false)),
                "Invalid payment", 6
        );

        wrongTotal.sign(alice.privateKey);

        check(utxo.validate(wrongTotal) != null,
                "Insufficient funds");

        Transaction duplicateInput = new Transaction(
                Transaction.TRANSFER,
                List.of(
                        new TransactionInput(faucetAlice.id, 0),
                        new TransactionInput(faucetAlice.id, 0)
                ),
                List.of(new TransactionOutput(b, 200, false)),
                "Duplicate input", 7
        );

        duplicateInput.sign(alice.privateKey);

        check("Duplicate input".equals(
                        utxo.validate(duplicateInput)),
                "Duplicate input");

        utxo.apply(restored);

        check(utxo.getBalance(a, false) == 70
                        && utxo.getBalance(b, false) == 130,
                "Balances after transfer");

        Transaction doubleSpend = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(faucetAlice.id, 0)),
                List.of(new TransactionOutput(b, 100, false)),
                "Double spend", 8
        );

        doubleSpend.sign(alice.privateKey);

        check(utxo.validate(doubleSpend) != null,
                "Double spending");

        Transaction stake = new Transaction(
                Transaction.STAKE,
                List.of(new TransactionInput(faucetBob.id, 0)),
                List.of(
                        new TransactionOutput(b, 50, true),
                        new TransactionOutput(b, 50, false)
                ),
                "Stake", 9
        );

        stake.sign(bob.privateKey);
        utxo.apply(stake);

        check(utxo.getBalance(b, true) == 50
                        && utxo.getBalance(b, false) == 80,
                "Stake balance");

        Transaction lockedSpend = new Transaction(
                Transaction.TRANSFER,
                List.of(new TransactionInput(stake.id, 0)),
                List.of(new TransactionOutput(a, 50, false)),
                "Locked payment", 10
        );

        lockedSpend.sign(bob.privateKey);

        check("Cannot spend locked coins".equals(
                        utxo.validate(lockedSpend)),
                "Locked coins protection");

        Transaction unstake = new Transaction(
                Transaction.UNSTAKE,
                List.of(new TransactionInput(stake.id, 0)),
                List.of(new TransactionOutput(b, 50, false)),
                "Unstake", 11
        );

        unstake.sign(bob.privateKey);
        utxo.apply(unstake);

        check(utxo.getBalance(b, true) == 0
                        && utxo.getBalance(b, false) == 130,
                "Unstake balance");

        Transaction lastStake = new Transaction(
                Transaction.UNSTAKE,
                List.of(new TransactionInput(genesis.id, 0)),
                List.of(new TransactionOutput(v, 50, false)),
                "Remove last stake", 12
        );

        lastStake.sign(victor.privateKey);

        check("Cannot remove all stakes".equals(
                        utxo.validate(lastStake)),
                "Last stake protection");

        check(utxo.getTotalCoins() == 250,
                "Total coins");

        System.out.println("\nAll transaction tests passed!");
    }

    private static void check(boolean result, String name) {

        if (result) {
            System.out.println(name + ": PASS");
        } else {
            throw new AssertionError(name + ": FAIL");
        }
    }
}