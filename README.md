# Digital Signature Verification

A Java desktop application for generating and verifying digital signatures using RSA and SHA-256 with Swing GUI and JSON-based storage.

## Features
- RSA key pair generation
- SHA-256 document hashing
- Digital signature creation with private key
- Signature verification with public key
- Tampering detection when the document changes
- Swing-based GUI
- JSON-only storage for keys and signature packages
- Base64 encoding for binary data inside JSON

## Workflow
### 1. Key Generation
- Enter a key alias
- Generate an RSA key pair
- Save the key pair as JSON

### 2. Signing
- Select a document
- Select the key pair JSON file
- Create a signed JSON package
- The signed package stores:
  - original document content in Base64
  - SHA-256 hash
  - digital signature
  - public key
  - metadata

### 3. Verification
- Select the signature JSON file
- Optionally select the original document file
- Optionally select the key pair JSON file
- Verify the signature
- The app shows `VALID SIGNATURE` or `INVALID SIGNATURE`

## JSON Files
The app stores data in JSON files instead of a database.

### Key Pair JSON
Contains:
- alias
- algorithm
- key size
- public key in Base64
- private key in Base64
- created time

### Signature JSON
Contains:
- alias
- file name
- file extension
- document bytes in Base64
- SHA-256 hash in Base64
- signature in Base64
- public key in Base64
- algorithms used
- created time

## Tech Stack
- Java 17+
- Swing GUI
- RSA 2048-bit recommended
- SHA-256
- JSON file storage

