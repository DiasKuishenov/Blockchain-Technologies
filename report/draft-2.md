# Assignment 2 — Report Draft

**Student:** Dias Kuishenov  
**Group:** SE-2520

## Task 1. Asymmetric Encryption

The RSA class generates public and private keys. It uses modular exponentiation to encrypt and decrypt messages. Long messages are divided into smaller blocks.

## Task 2. Digital Signature

The DigitalSignature class uses SHA-256 and RSA to sign and verify messages. The signature is created using the private key and verified using the public key. Verification fails if the message is changed or the wrong public key is used.

## Task 3. Accounts and Wallets

Each account has a public and private key. Private keys are stored in a separate wallet file. New regular accounts receive 100 coins after confirmation.

## Task 4. Transactions and UTXO

The program uses UTXO to manage transactions and balances. It checks transaction inputs, signatures and available coins. Invalid transactions and double spending are rejected.

## Task 5. Proof of Stake

The program selects validators based on their locked coins. The selected validator creates a block and receives a reward of 10 coins. The experiment with 100 blocks showed results close to the expected stake distribution.

## Task 6. Verification

The program checks block hashes, Merkle roots, transaction signatures, validator selection and the total number of coins. All four tested attacks were successfully detected.

## Task 7. Console Client

The Main class provides a simple console menu. Users can create accounts, transfer coins, stake and unstake coins, create blocks, verify the blockchain and search transactions. Two clients can use the same blockchain file.

## Contribution

I configured the project, created the GitHub branch, integrated the code, tested the program and demonstrated its functionality.

## AI Disclosure

I used a code assistant to generate the implementation, tests and technical explanations. Details are provided in PROMPTS.md.

This draft was prepared after the initial PDF report.