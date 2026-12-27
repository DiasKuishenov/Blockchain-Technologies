package transaction;

public class TransactionOutput {

    public final String address;
    public final long amount;
    public final boolean locked;

    public TransactionOutput(String address, long amount,
                             boolean locked) {

        this.address = address;
        this.amount = amount;
        this.locked = locked;
    }
}