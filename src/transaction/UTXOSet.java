package transaction;

import crypto.DigitalSignature;
import wallet.Account;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class UTXOSet {

    private final Map<String, TransactionOutput> outputs =
            new LinkedHashMap<>();

    private final Map<String, String> names =
            new LinkedHashMap<>();

    private final Set<String> transactionIds = new HashSet<>();

    public String validate(Transaction transaction) {

        if (!transaction.id.equals(transaction.calculateId())) {
            return "Wrong transaction ID";
        }

        if (transactionIds.contains(transaction.id)) {
            return "Duplicate transaction";
        }

        if (transaction.outputs.isEmpty()) {
            return "No outputs";
        }

        long outputTotal = 0;
        long lockedTotal = 0;

        for (TransactionOutput output : transaction.outputs) {

            if (output.amount <= 0) {
                return "Invalid amount";
            }

            try {
                Account.keyFromAddress(output.address);

                outputTotal = Math.addExact(
                        outputTotal, output.amount
                );

                if (output.locked) {
                    lockedTotal = Math.addExact(
                            lockedTotal, output.amount
                    );
                }

            } catch (ArithmeticException e) {
                return "Amount overflow";
            } catch (IllegalArgumentException e) {
                return "Invalid address";
            }
        }

        String type = transaction.type;

        if (type.equals(Transaction.GENESIS)
                || type.equals(Transaction.FAUCET)
                || type.equals(Transaction.REWARD)) {

            return validateSystemTransaction(transaction);
        }

        if (!type.equals(Transaction.TRANSFER)
                && !type.equals(Transaction.STAKE)
                && !type.equals(Transaction.UNSTAKE)) {

            return "Unknown transaction type";
        }

        if (transaction.inputs.isEmpty()) {
            return "No inputs";
        }

        Set<String> usedInputs = new HashSet<>();

        long inputTotal = 0;
        String owner = null;

        for (TransactionInput input : transaction.inputs) {

            String reference = input.getReference();

            if (!usedInputs.add(reference)) {
                return "Duplicate input";
            }

            TransactionOutput previous = outputs.get(reference);

            if (previous == null) {
                return "Input does not exist or is already spent";
            }

            if (owner == null) {
                owner = previous.address;
            }

            if (!owner.equals(previous.address)) {
                return "Inputs belong to different owners";
            }

            if (input.signature == null
                    || !DigitalSignature.verify(
                    transaction.getData(),
                    input.signature,
                    Account.keyFromAddress(previous.address))) {

                return "Wrong signature";
            }

            if (type.equals(Transaction.UNSTAKE)) {

                if (!previous.locked) {
                    return "Input is not locked";
                }

            } else if (previous.locked) {

                return "Cannot spend locked coins";
            }

            try {
                inputTotal = Math.addExact(
                        inputTotal, previous.amount
                );

            } catch (ArithmeticException e) {
                return "Amount overflow";
            }
        }

        if (inputTotal != outputTotal) {
            return "Input and output amounts do not match";
        }

        for (TransactionOutput output : transaction.outputs) {

            if (!names.containsKey(output.address)) {
                return "Unknown account";
            }

            if (type.equals(Transaction.TRANSFER)
                    && output.locked) {

                return "Transfer cannot lock coins";
            }

            if (!type.equals(Transaction.TRANSFER)
                    && !output.address.equals(owner)) {

                return "Invalid stake owner";
            }
        }

        if (type.equals(Transaction.STAKE) && lockedTotal == 0) {
            return "No coins to stake";
        }

        if (type.equals(Transaction.UNSTAKE)) {

            if (lockedTotal == outputTotal) {
                return "No coins to unstake";
            }

            if (getTotalLocked() - inputTotal + lockedTotal == 0) {
                return "Cannot remove all stakes";
            }
        }

        return null;
    }

    private String validateSystemTransaction(
            Transaction transaction) {

        if (!transaction.inputs.isEmpty()
                || transaction.outputs.size() != 1) {

            return "Invalid system transaction";
        }

        TransactionOutput output = transaction.outputs.get(0);

        switch (transaction.type) {

            case Transaction.GENESIS:

                if (!transactionIds.isEmpty()
                        || output.amount != 50
                        || !output.locked
                        || transaction.note.isBlank()) {

                    return "Invalid genesis transaction";
                }

                break;

            case Transaction.FAUCET:

                if (transactionIds.isEmpty()
                        || output.amount != 100
                        || output.locked
                        || names.containsKey(output.address)
                        || transaction.note.isBlank()) {

                    return "Invalid faucet transaction";
                }

                break;

            case Transaction.REWARD:

                if (output.amount != 10
                        || output.locked
                        || !names.containsKey(output.address)) {

                    return "Invalid reward transaction";
                }

                break;
        }

        return null;
    }

    public void apply(Transaction transaction) {

        String error = validate(transaction);

        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        for (TransactionInput input : transaction.inputs) {
            outputs.remove(input.getReference());
        }

        for (int i = 0; i < transaction.outputs.size(); i++) {

            outputs.put(
                    transaction.id + ":" + i,
                    transaction.outputs.get(i)
            );
        }

        if (transaction.type.equals(Transaction.GENESIS)
                || transaction.type.equals(Transaction.FAUCET)) {

            names.put(
                    transaction.outputs.get(0).address,
                    transaction.note
            );
        }

        transactionIds.add(transaction.id);
    }

    public TransactionOutput getOutput(TransactionInput input) {

        return outputs.get(input.getReference());
    }

    public long getBalance(String address, boolean locked) {

        long balance = 0;

        for (TransactionOutput output : outputs.values()) {

            if (output.address.equals(address)
                    && output.locked == locked) {

                balance += output.amount;
            }
        }

        return balance;
    }

    public long getTotalLocked() {

        long total = 0;

        for (TransactionOutput output : outputs.values()) {

            if (output.locked) {
                total += output.amount;
            }
        }

        return total;
    }

    public long getTotalCoins() {

        long total = 0;

        for (TransactionOutput output : outputs.values()) {
            total += output.amount;
        }

        return total;
    }

    public Map<String, String> getNames() {

        return new LinkedHashMap<>(names);
    }

    public Map<String, Long> getStakes() {

        Map<String, Long> stakes = new TreeMap<>();

        for (TransactionOutput output : outputs.values()) {

            if (output.locked) {

                long amount = stakes.getOrDefault(
                        output.address, 0L
                );

                stakes.put(
                        output.address,
                        amount + output.amount
                );
            }
        }

        return stakes;
    }

    public List<TransactionInput> selectInputs(
            String address, long amount, boolean locked) {

        if (amount <= 0) {
            throw new IllegalArgumentException("Invalid amount");
        }

        List<TransactionInput> inputs = new ArrayList<>();

        long total = 0;

        for (Map.Entry<String, TransactionOutput> entry
                : outputs.entrySet()) {

            TransactionOutput output = entry.getValue();

            if (output.address.equals(address)
                    && output.locked == locked) {

                String reference = entry.getKey();
                int separator = reference.lastIndexOf(":");

                inputs.add(new TransactionInput(
                        reference.substring(0, separator),
                        Integer.parseInt(
                                reference.substring(separator + 1)
                        )
                ));

                total += output.amount;

                if (total >= amount) {
                    return inputs;
                }
            }
        }

        throw new IllegalArgumentException("Insufficient balance");
    }
}