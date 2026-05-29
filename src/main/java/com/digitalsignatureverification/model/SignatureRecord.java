package com.digitalsignatureverification.model;

public class SignatureRecord {
    public String signerRole;
    public String verifierRole;
    public String alias;
    public String fileName;
    public String fileExtension;
    public String documentBase64;
    public String documentSha256Base64;
    public String signatureBase64;
    public String publicKeyBase64;
    public String signatureAlgorithm;
    public String hashAlgorithm;
    public String createdAt;

    public SignatureRecord() {
    }
}
