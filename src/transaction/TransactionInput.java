package transaction;

import java.math.BigInteger;

public class TransactionInput {

    public final String transactionId;
    public final int outputIndex;
    public BigInteger signature;

    public TransactionInput(String transactionId, int outputIndex) {

        this.transactionId = transactionId;
        this.outputIndex = outputIndex;
    }

    public String getReference() {

        return transactionId + ":" + outputIndex;
    }
}