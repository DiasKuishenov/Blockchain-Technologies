# Assignment 1 — Report Draft

**Student:** Dias Kuishenov  
**Group:** SE-2520

## Task 1. Hash Function

The SHA256 class converts input data into a hash. It uses arrays, loops and bitwise operations without cryptographic libraries. The result contains 64 hexadecimal characters. The avalanche effect test showed that changing one character changed 122 out of 256 bits.

## Task 2. Merkle Tree

The MerkleTree class calculates the hash of each record. It combines hashes in pairs until only one hash remains. If the number of hashes is odd, the last hash is duplicated. The Merkle proof checks whether a record belongs to a block.

## Task 3. Blocks and Shared File

Each block contains a number, timestamp, previous hash, Merkle root, miner name, nonce and records. The first block is called the Genesis Block. The BlockchainStorage class saves and loads data using the chain.txt file. Both clients use the same file.

## Task 4. Mining and Proof of Work

The mining process starts with a nonce of zero. The program increases the nonce until the block hash starts with two zeros. After successful mining, the block is added to the blockchain. The miner receives a reward of 50 units.

## Task 5. Verification

The program checks block numbers, previous hashes, Merkle roots and block hashes. It also checks the Proof of Work. If someone changes a record, the program detects the problem and displays the block number and error.

## Task 6. Console Client

The Main class provides a simple console menu. Users can add records, mine blocks, verify the blockchain and check Merkle proofs. Two clients can run at the same time and use the same blockchain file.

## Contribution

I configured the project, created the GitHub repository, tested the program and demonstrated its functionality.

## AI Disclosure

I used ChatGPT as a coding assistant during the project. Details are provided in PROMPTS.md.