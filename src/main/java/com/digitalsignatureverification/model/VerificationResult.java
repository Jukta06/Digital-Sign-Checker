package com.digitalsignatureverification.model;

public class VerificationResult {
    public boolean valid;
    public String message;
    public String details;
    public String computedHashBase64;
    public String storedHashBase64;
    public String signatureAlgorithm;
    public String hashAlgorithm;

    public VerificationResult() {
    }

    public static VerificationResult valid(String message, String details, String computedHashBase64,
            String storedHashBase64,
            String signatureAlgorithm, String hashAlgorithm) {
        VerificationResult result = new VerificationResult();
        result.valid = true;
        result.message = message;
        result.details = details;
        result.computedHashBase64 = computedHashBase64;
        result.storedHashBase64 = storedHashBase64;
        result.signatureAlgorithm = signatureAlgorithm;
        result.hashAlgorithm = hashAlgorithm;
        return result;
    }

    public static VerificationResult invalid(String message, String details, String computedHashBase64,
            String storedHashBase64,
            String signatureAlgorithm, String hashAlgorithm) {
        VerificationResult result = new VerificationResult();
        result.valid = false;
        result.message = message;
        result.details = details;
        result.computedHashBase64 = computedHashBase64;
        result.storedHashBase64 = storedHashBase64;
        result.signatureAlgorithm = signatureAlgorithm;
        result.hashAlgorithm = hashAlgorithm;
        return result;
    }
}
