package com.digitalsignatureverification.persistence;

import com.digitalsignatureverification.model.KeyPairRecord;
import com.digitalsignatureverification.model.SignatureRecord;
import com.digitalsignatureverification.model.VerificationResult;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

public class JsonStore {
    public <T> T read(File file, Class<T> type) {
        try {
            String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            if (type.equals(KeyPairRecord.class)) {
                return type.cast(readKeyPairRecord(json));
            }
            if (type.equals(SignatureRecord.class)) {
                return type.cast(readSignatureRecord(json));
            }
            if (type.equals(VerificationResult.class)) {
                return type.cast(readVerificationResult(json));
            }
            throw new IllegalArgumentException("Unsupported JSON type: " + type.getName());
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read JSON file: " + file.getAbsolutePath(), e);
        }
    }

    public void write(File file, Object value) {
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                if (!parent.mkdirs() && !parent.exists()) {
                    throw new IllegalStateException("Unable to create folder: " + parent.getAbsolutePath());
                }
            }
            Files.writeString(file.toPath(), toJson(value), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write JSON file: " + file.getAbsolutePath(), e);
        }
    }

    private String toJson(Object value) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (value instanceof KeyPairRecord record) {
            fields.put("alias", record.alias);
            fields.put("algorithm", record.algorithm);
            fields.put("keySize", String.valueOf(record.keySize));
            fields.put("publicKeyBase64", record.publicKeyBase64);
            fields.put("privateKeyBase64", record.privateKeyBase64);
            fields.put("createdAt", record.createdAt);
            return buildJson(fields, true);
        }
        if (value instanceof SignatureRecord record) {
            fields.put("signerRole", record.signerRole);
            fields.put("verifierRole", record.verifierRole);
            fields.put("alias", record.alias);
            fields.put("fileName", record.fileName);
            fields.put("fileExtension", record.fileExtension);
            fields.put("documentBase64", record.documentBase64);
            fields.put("documentSha256Base64", record.documentSha256Base64);
            fields.put("signatureBase64", record.signatureBase64);
            fields.put("publicKeyBase64", record.publicKeyBase64);
            fields.put("signatureAlgorithm", record.signatureAlgorithm);
            fields.put("hashAlgorithm", record.hashAlgorithm);
            fields.put("createdAt", record.createdAt);
            return buildJson(fields, true);
        }
        if (value instanceof VerificationResult record) {
            fields.put("valid", String.valueOf(record.valid));
            fields.put("message", record.message);
            fields.put("details", record.details);
            fields.put("computedHashBase64", record.computedHashBase64);
            fields.put("storedHashBase64", record.storedHashBase64);
            fields.put("signatureAlgorithm", record.signatureAlgorithm);
            fields.put("hashAlgorithm", record.hashAlgorithm);
            return buildJson(fields, false);
        }
        throw new IllegalArgumentException("Unsupported object type: " + value.getClass().getName());
    }

    private String buildJson(Map<String, String> fields, boolean includeNumbersAsStrings) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\n");
        int index = 0;
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            builder.append("  ").append(quote(entry.getKey())).append(": ");
            String value = entry.getValue();
            if (value == null) {
                builder.append("null");
            } else if (!includeNumbersAsStrings && ("valid".equals(entry.getKey()))) {
                builder.append(value);
            } else if (!includeNumbersAsStrings && "keySize".equals(entry.getKey())) {
                builder.append(value);
            } else {
                builder.append(quote(value));
            }
            if (index < fields.size() - 1) {
                builder.append(',');
            }
            builder.append('\n');
            index++;
        }
        builder.append('}');
        return builder.toString();
    }

    private String quote(String value) {
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
        return '"' + escaped + '"';
    }

    private Map<String, String> parse(String json) {
        Map<String, String> values = new LinkedHashMap<>();
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("}")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        int index = 0;
        while (index < trimmed.length()) {
            while (index < trimmed.length() && Character.isWhitespace(trimmed.charAt(index))) {
                index++;
            }
            if (index >= trimmed.length()) {
                break;
            }
            if (trimmed.charAt(index) != '"') {
                throw new IllegalStateException("Invalid JSON format");
            }
            int keyEnd = findStringEnd(trimmed, index + 1);
            String key = unescape(trimmed.substring(index + 1, keyEnd));
            index = keyEnd + 1;
            while (index < trimmed.length()
                    && (Character.isWhitespace(trimmed.charAt(index)) || trimmed.charAt(index) == ':')) {
                index++;
            }
            if (index >= trimmed.length()) {
                break;
            }
            String value;
            if (trimmed.charAt(index) == '"') {
                int valueEnd = findStringEnd(trimmed, index + 1);
                value = unescape(trimmed.substring(index + 1, valueEnd));
                index = valueEnd + 1;
            } else {
                int valueEnd = index;
                while (valueEnd < trimmed.length() && trimmed.charAt(valueEnd) != ',') {
                    valueEnd++;
                }
                value = trimmed.substring(index, valueEnd).trim();
                if ("null".equals(value)) {
                    value = null;
                }
                index = valueEnd;
            }
            values.put(key, value);
            while (index < trimmed.length()
                    && (Character.isWhitespace(trimmed.charAt(index)) || trimmed.charAt(index) == ',')) {
                index++;
            }
        }
        return values;
    }

    private int findStringEnd(String text, int startIndex) {
        boolean escaped = false;
        for (int i = startIndex; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (ch == '\\') {
                escaped = true;
                continue;
            }
            if (ch == '"') {
                return i;
            }
        }
        throw new IllegalStateException("Unterminated JSON string");
    }

    private String unescape(String value) {
        StringBuilder builder = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (escaped) {
                switch (ch) {
                    case 'n' -> builder.append('\n');
                    case 'r' -> builder.append('\r');
                    case 't' -> builder.append('\t');
                    case '"' -> builder.append('"');
                    case '\\' -> builder.append('\\');
                    default -> builder.append(ch);
                }
                escaped = false;
            } else if (ch == '\\') {
                escaped = true;
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private KeyPairRecord readKeyPairRecord(String json) {
        Map<String, String> values = parse(json);
        KeyPairRecord record = new KeyPairRecord();
        record.alias = values.get("alias");
        record.algorithm = values.get("algorithm");
        record.keySize = Integer.parseInt(values.getOrDefault("keySize", "0"));
        record.publicKeyBase64 = values.get("publicKeyBase64");
        record.privateKeyBase64 = values.get("privateKeyBase64");
        record.createdAt = values.get("createdAt");
        return record;
    }

    private SignatureRecord readSignatureRecord(String json) {
        Map<String, String> values = parse(json);
        SignatureRecord record = new SignatureRecord();
        record.signerRole = values.get("signerRole");
        record.verifierRole = values.get("verifierRole");
        record.alias = values.get("alias");
        record.fileName = values.get("fileName");
        record.fileExtension = values.get("fileExtension");
        record.documentBase64 = values.get("documentBase64");
        record.documentSha256Base64 = values.get("documentSha256Base64");
        record.signatureBase64 = values.get("signatureBase64");
        record.publicKeyBase64 = values.get("publicKeyBase64");
        record.signatureAlgorithm = values.get("signatureAlgorithm");
        record.hashAlgorithm = values.get("hashAlgorithm");
        record.createdAt = values.get("createdAt");
        return record;
    }

    private VerificationResult readVerificationResult(String json) {
        Map<String, String> values = parse(json);
        VerificationResult result = new VerificationResult();
        result.valid = Boolean.parseBoolean(values.getOrDefault("valid", "false"));
        result.message = values.get("message");
        result.details = values.get("details");
        result.computedHashBase64 = values.get("computedHashBase64");
        result.storedHashBase64 = values.get("storedHashBase64");
        result.signatureAlgorithm = values.get("signatureAlgorithm");
        result.hashAlgorithm = values.get("hashAlgorithm");
        return result;
    }
}
