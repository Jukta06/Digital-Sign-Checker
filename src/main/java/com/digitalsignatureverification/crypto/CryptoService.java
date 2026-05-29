package com.digitalsignatureverification.crypto;

import com.digitalsignatureverification.model.KeyPairRecord;
import com.digitalsignatureverification.model.SignatureRecord;
import com.digitalsignatureverification.model.VerificationResult;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.OffsetDateTime;
import java.util.Base64;

public class CryptoService {
    public static final String KEY_ALGORITHM = "RSA";
    public static final String SIGNATURE_ALGORITHM = "SHA256withRSA";
    public static final String HASH_ALGORITHM = "SHA-256";

    public KeyPair generateRsaKeyPair(int keySize) {
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(KEY_ALGORITHM);
            keyPairGenerator.initialize(keySize);
            return keyPairGenerator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA algorithm is not available", e);
        }
    }

    public KeyPairRecord toRecord(String alias, KeyPair keyPair, int keySize) {
        KeyPairRecord record = new KeyPairRecord();
        record.alias = alias;
        record.algorithm = KEY_ALGORITHM;
        record.keySize = keySize;
        record.publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        record.privateKeyBase64 = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
        record.createdAt = OffsetDateTime.now().toString();
        return record;
    }

    public PrivateKey privateKeyFromBase64(String base64) {
        try {
            KeyFactory keyFactory = KeyFactory.getInstance(KEY_ALGORITHM);
            return keyFactory.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalArgumentException("Invalid private key data", e);
        }
    }

    public PublicKey publicKeyFromBase64(String base64) {
        try {
            KeyFactory keyFactory = KeyFactory.getInstance(KEY_ALGORITHM);
            return keyFactory.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalArgumentException("Invalid public key data", e);
        }
    }

    public byte[] sha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            return digest.digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is not available", e);
        }
    }

    public String sha256Base64(byte[] data) {
        return Base64.getEncoder().encodeToString(sha256(data));
    }

    public byte[] sign(byte[] data, PrivateKey privateKey) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initSign(privateKey);
            signature.update(data);
            return signature.sign();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Signature algorithm is not available", e);
        } catch (InvalidKeyException | SignatureException e) {
            throw new IllegalArgumentException("Unable to sign document", e);
        }
    }

    public boolean verify(byte[] data, byte[] signatureBytes, PublicKey publicKey) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(data);
            return signature.verify(signatureBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Signature algorithm is not available", e);
        } catch (InvalidKeyException | SignatureException e) {
            throw new IllegalArgumentException("Unable to verify signature", e);
        }
    }

    public SignatureRecord createSignatureRecord(String signerRole, String verifierRole, String alias, String fileName,
            String fileExtension, byte[] fileBytes, PublicKey publicKey, byte[] signatureBytes) {
        SignatureRecord record = new SignatureRecord();
        record.signerRole = signerRole;
        record.verifierRole = verifierRole;
        record.alias = alias;
        record.fileName = fileName;
        record.fileExtension = fileExtension;
        record.documentBase64 = Base64.getEncoder().encodeToString(fileBytes);
        record.documentSha256Base64 = sha256Base64(fileBytes);
        record.signatureBase64 = Base64.getEncoder().encodeToString(signatureBytes);
        record.publicKeyBase64 = Base64.getEncoder().encodeToString(publicKey.getEncoded());
        record.signatureAlgorithm = SIGNATURE_ALGORITHM;
        record.hashAlgorithm = HASH_ALGORITHM;
        record.createdAt = OffsetDateTime.now().toString();
        return record;
    }

    public VerificationResult verifyRecord(SignatureRecord record, byte[] overrideDocumentBytes,
            PublicKey overridePublicKey) {
        byte[] documentBytes = overrideDocumentBytes;
        if (documentBytes == null) {
            if (record.documentBase64 == null || record.documentBase64.isBlank()) {
                return VerificationResult.invalid(
                        "INVALID SIGNATURE",
                        "The signature file does not contain embedded document data. Please select the original document file and verify again.",
                        null,
                        record.documentSha256Base64,
                        record.signatureAlgorithm,
                        record.hashAlgorithm);
            }
            documentBytes = Base64.getDecoder().decode(record.documentBase64);
        }

        PublicKey publicKey = overridePublicKey;
        if (publicKey == null) {
            if (record.publicKeyBase64 == null || record.publicKeyBase64.isBlank()) {
                return VerificationResult.invalid(
                        "INVALID SIGNATURE",
                        "The signature file does not contain a public key, and no key JSON was selected.",
                        null,
                        record.documentSha256Base64,
                        record.signatureAlgorithm,
                        record.hashAlgorithm);
            }
            publicKey = publicKeyFromBase64(record.publicKeyBase64);
        }

        if (record.signatureBase64 == null || record.signatureBase64.isBlank()) {
            return VerificationResult.invalid(
                    "INVALID SIGNATURE",
                    "The signature file does not contain a digital signature.",
                    null,
                    record.documentSha256Base64,
                    record.signatureAlgorithm,
                    record.hashAlgorithm);
        }

        byte[] signatureBytes = Base64.getDecoder().decode(record.signatureBase64);
        boolean valid = verify(documentBytes, signatureBytes, publicKey);
        String computedHash = sha256Base64(documentBytes);
        String storedHash = record.documentSha256Base64;
        String details = valid
                ? "The document signature is valid. The file matches the signed content."
                : "The document signature is invalid. The file may have been changed or the key is wrong.";

        if (valid && storedHash != null && !storedHash.equals(computedHash)) {
            valid = false;
            details = "The signature cryptographically matched, but the stored hash does not match the document hash.";
        }

        if (valid) {
            return VerificationResult.valid("VALID SIGNATURE", details, computedHash, storedHash,
                    record.signatureAlgorithm, record.hashAlgorithm);
        }
        return VerificationResult.invalid("INVALID SIGNATURE", details, computedHash, storedHash,
                record.signatureAlgorithm, record.hashAlgorithm);
    }

    public byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
