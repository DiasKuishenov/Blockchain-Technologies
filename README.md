
# Blockchain Technologies — Assignment 2

## Project Description

This project extends the blockchain from Assignment 1 by adding RSA encryption, digital signatures, wallets, UTXO transactions and Proof of Stake consensus.

## Features

- SHA-256 and Merkle tree.
- RSA encryption and decryption.
- Digital signatures.
- Accounts and wallet storage.
- UTXO transactions.
- Coin transfers, staking and unstaking.
- Proof of Stake consensus.
- Blockchain verification.
- Block and transaction explorer.
- Shared blockchain file for multiple clients.

## Project Structure

| Folder | Description |
|---|---|
| hashing | SHA-256 hash function |
| crypto | RSA and digital signatures |
| wallet | Accounts and wallet storage |
| transaction | Transactions and UTXO verification |
| blockchain | Blocks, storage, Merkle tree and Proof of Stake |
| client | Console interface |
| tests | Automated tests |

## Requirements

- Java 25
- IntelliJ IDEA

## How to Run

1. Open the project in IntelliJ IDEA.
2. Run Main.java.
3. Enter a wallet name or use the default name.
4. Select an operation from the console menu.

To run two clients, enable Allow multiple instances in the run configuration.

Both clients use the same chain-pos.txt file and separate wallet files.

## Testing

- RSATest.java
- DigitalSignatureTest.java
- WalletTest.java
- TransactionTest.java
- BlockchainTest.java
- ProofOfStakeTest.java
- AttackTest.java

All automated tests passed successfully. The Proof of Stake experiment was performed with 100 blocks.

## Limitations

- Wallet files are not encrypted.
- RSA is implemented for educational purposes.
- Simultaneous block creation is not supported.
- There is no real blockchain network.

## AI Disclosure

I used ChatGPT as a coding assistant during the project. Details are provided in PROMPTS.md. I tested the program and verified its functionality.

## Warning

This project is for educational purposes only. It has not been audited and must not be used for real data or money.
