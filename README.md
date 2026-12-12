# Blockchain Technologies — Assignment 1

## Project Description

This project is a simple Bitcoin-style blockchain implemented in Java. It demonstrates cryptographic hashing, Merkle trees, Proof of Work, mining, and blockchain verification.

## Features

- SHA-256 implementation without cryptographic libraries.
- Merkle tree and Merkle proof.
- Genesis block creation.
- Mining with Proof of Work.
- Mining reward of 50 units.
- Blockchain verification.
- Shared file storage for multiple clients.
- Console interface.

## Project Structure

| File | Description |
|---|---|
| SHA256.java | SHA-256 hash function |
| MerkleTree.java | Merkle root and Merkle proof |
| Block.java | Block structure and header |
| BlockchainStorage.java | Saving and loading blockchain data |
| Blockchain.java | Mining and blockchain verification |
| Main.java | Console interface |
| BlockchainTest.java | Automated tests |

## Requirements

- Java 25
- IntelliJ IDEA

## How to Run

1. Open the project in IntelliJ IDEA.
2. Run `Main.java`.
3. Enter a miner name.
4. Select an operation from the console menu.

To run two clients, enable **Allow multiple instances** in the run configuration.

Both clients use the same `chain.txt` file.

## Testing

Run `BlockchainTest.java` in a working directory without an existing `chain.txt` file.

All 17 automated checks passed successfully. The avalanche effect test showed that 122 out of 256 bits changed.

## Limitations

- The mining difficulty is fixed at two hexadecimal zeros.
- Transactions are stored as simple text records.
- Digital signatures and account balances are not implemented.
- Simultaneous mining is not supported.
- There is no real blockchain network.

## Development Contribution

The source code was generated with assistance from ChatGPT. The student configured the project, ran the program, tested its functionality, and performed the demonstration.

## Warning

This project is for educational purposes only. It has not been audited and must not be used for real data or money.