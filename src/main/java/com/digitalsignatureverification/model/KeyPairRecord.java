package com.digitalsignatureverification.model;

public class KeyPairRecord {
    public String alias;
    public String algorithm;
    public int keySize;
    public String publicKeyBase64;
    public String privateKeyBase64;
    public String createdAt;

    public KeyPairRecord() {
    }
}
