package transaction;

import crypto.RSA;
import crypto.DigitalSignature;
import hashing.SHA256;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class Transaction {

    public static final String GENESIS = "genesis";
    public static final String FAUCET = "faucet";
    public static final String REWARD = "reward";
    public static final String TRANSFER = "transfer";
    public static final String STAKE = "stake";
    public static final String UNSTAKE = "unstake";

    public final String id;
    public final String type;
    public final List<TransactionInput> inputs;
    public final List<TransactionOutput> outputs;
    public final String note;
    public final long timestamp;

    public Transaction(String type,
                       List<TransactionInput> inputs,
                       List<TransactionOutput> outputs,
                       String note, long timestamp) {

        this(type, inputs, outputs, note, timestamp, null);
    }

    private Transaction(String type,
                        List<TransactionInput> inputs,
                        List<TransactionOutput> outputs,
                        String note, long timestamp, String id) {

        this.type = type;
        this.inputs = new ArrayList<>(inputs);
        this.outputs = new ArrayList<>(outputs);
        this.note = note;
        this.timestamp = timestamp;

        this.id = id == null ? calculateId() : id;
    }

    public String getData() {

        String encodedNote = Base64.getEncoder().encodeToString(
                note.getBytes(StandardCharsets.UTF_8)
        );

        StringBuilder data = new StringBuilder();

        data.append(type).append("|");
        data.append(timestamp).append("|");
        data.append(encodedNote).append("|");
        data.append(inputs.size());

        for (TransactionInput input : inputs) {

            data.append("|").append(input.transactionId);
            data.append("|").append(input.outputIndex);
        }

        data.append("|").append(outputs.size());

        for (TransactionOutput output : outputs) {

            data.append("|").append(output.address);
            data.append("|").append(output.amount);
            data.append("|").append(output.locked);
        }

        return data.toString();
    }

    public String calculateId() {

        return SHA256.hash(getData());
    }

    public void sign(RSA.Key privateKey) {

        BigInteger signature = DigitalSignature.sign(
                getData(), privateKey
        );

        for (TransactionInput input : inputs) {
            input.signature = signature;
        }
    }

    public String serialize() {

        StringBuilder result = new StringBuilder();

        result.append(id).append("|").append(getData());

        for (TransactionInput input : inputs) {

            result.append("|");

            if (input.signature == null) {
                result.append("-");
            } else {
                result.append(input.signature.toString(16));
            }
        }

        return result.toString();
    }

    public static Transaction deserialize(String text) {

        String[] parts = text.split("\\|", -1);

        int index = 0;

        String id = parts[index++];
        String type = parts[index++];
        long timestamp = Long.parseLong(parts[index++]);

        String note = new String(
                Base64.getDecoder().decode(parts[index++]),
                StandardCharsets.UTF_8
        );

        int inputCount = Integer.parseInt(parts[index++]);

        if (inputCount < 0) {
            throw new IllegalArgumentException("Invalid input count");
        }

        List<TransactionInput> inputs = new ArrayList<>();

        for (int i = 0; i < inputCount; i++) {

            String transactionId = parts[index++];
            int outputIndex = Integer.parseInt(parts[index++]);

            inputs.add(
                    new TransactionInput(transactionId, outputIndex)
            );
        }

        int outputCount = Integer.parseInt(parts[index++]);

        if (outputCount < 0) {
            throw new IllegalArgumentException("Invalid output count");
        }

        List<TransactionOutput> outputs = new ArrayList<>();

        for (int i = 0; i < outputCount; i++) {

            String address = parts[index++];
            long amount = Long.parseLong(parts[index++]);
            String lockedValue = parts[index++];

            if (!lockedValue.equals("true")
                    && !lockedValue.equals("false")) {

                throw new IllegalArgumentException("Invalid lock value");
            }

            boolean locked = Boolean.parseBoolean(lockedValue);

            outputs.add(
                    new TransactionOutput(address, amount, locked)
            );
        }

        for (TransactionInput input : inputs) {

            String signature = parts[index++];

            if (!signature.equals("-")) {
                input.signature = new BigInteger(signature, 16);
            }
        }

        if (index != parts.length) {
            throw new IllegalArgumentException("Invalid transaction data");
        }

        return new Transaction(
                type, inputs, outputs, note, timestamp, id
        );
    }
}