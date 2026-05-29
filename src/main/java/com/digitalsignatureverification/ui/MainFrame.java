package com.digitalsignatureverification.ui;

import com.digitalsignatureverification.crypto.CryptoService;
import com.digitalsignatureverification.model.KeyPairRecord;
import com.digitalsignatureverification.model.SignatureRecord;
import com.digitalsignatureverification.model.VerificationResult;
import com.digitalsignatureverification.persistence.JsonStore;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;

public class MainFrame extends JFrame {
    private static final String SIGNER_ROLE = "Teacher/User";
    private static final String VERIFIER_ROLE = "Student/Admin";

    private final CryptoService cryptoService = new CryptoService();
    private final JsonStore jsonStore = new JsonStore();

    private final JTextArea logArea = new JTextArea(7, 80);

    private final JTextField keyAliasField = new JTextField("teacher", 24);
    private final JTextField keySizeField = new JTextField("2048", 10);
    private final JTextField generatedKeyPathField = new JTextField(34);

    private final JTextField signDocumentField = new JTextField(34);
    private final JTextField signKeyField = new JTextField(34);
    private final JTextField signOutputField = new JTextField(34);

    private final JTextField verifySignatureField = new JTextField(34);
    private final JTextField verifyDocumentField = new JTextField(34);
    private final JTextField verifyKeyField = new JTextField(34);

    private final JLabel verifyResultLabel = new JLabel("Waiting for verification...", SwingConstants.CENTER);
    private final JTextArea verifyDetailsArea = new JTextArea(5, 40);
    private final JProgressBar workflowProgress = new JProgressBar(0, 3);

    public MainFrame() {
        setTitle("Digital Sign Checker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1220, 820));
        setSize(1220, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(14, 14));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        appendLog("Application ready. Follow the 3 steps shown on the left.");
        updateProgress(0);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 8));
        header.setBorder(new EmptyBorder(16, 18, 0, 18));
        header.setBackground(new Color(245, 248, 252));

        JLabel title = new JLabel("Digital Sign Checker", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(new Color(26, 60, 112));

        JLabel subtitle = new JLabel(
                "Two roles: Teacher/User signs, Student/Admin verifies.",
                SwingConstants.CENTER);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 15));
        subtitle.setForeground(new Color(70, 70, 70));

        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.CENTER);
        // Removed noteBar as per the patch request
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(12, 12));
        body.setBorder(new EmptyBorder(0, 18, 0, 18));
        body.add(buildGuidePanel(), BorderLayout.WEST);
        body.add(buildTabsPanel(), BorderLayout.CENTER);
        return body;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(10, 8));
        footer.setBorder(new EmptyBorder(0, 18, 16, 18));

        workflowProgress.setStringPainted(true);
        workflowProgress.setPreferredSize(new Dimension(10, 18));
        workflowProgress.setString("Step 0 of 3");

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Messages"));
        logScroll.setPreferredSize(new Dimension(10, 150));

        footer.add(workflowProgress, BorderLayout.NORTH);
        footer.add(logScroll, BorderLayout.CENTER);
        return footer;
    }

    private JPanel buildGuidePanel() {
        JPanel guide = new JPanel();
        guide.setPreferredSize(new Dimension(420, 1));
        guide.setLayout(new BoxLayout(guide, BoxLayout.Y_AXIS));
        guide.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(214, 224, 238)),
                new EmptyBorder(16, 16, 16, 16)));
        guide.setBackground(Color.WHITE);

        JLabel heading = new JLabel("How to use", SwingConstants.LEFT);
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        guide.add(heading);
        guide.add(Box.createVerticalStrut(10));

        guide.add(stepCard("1", "Generate Keys",
                new String[] {
                        "Role: " + SIGNER_ROLE,
                        "Type a key name",
                        "Choose RSA size",
                        "Save the key pair JSON"
                }));
        guide.add(Box.createVerticalStrut(10));
        guide.add(stepCard("2", "Sign Document",
                new String[] {
                        "Role: " + SIGNER_ROLE,
                        "Choose the original document",
                        "Select the key JSON from Step 1",
                        "Save the signature JSON"
                }));
        guide.add(Box.createVerticalStrut(10));
        guide.add(stepCard("3", "Verify Signature",
                new String[] {
                        "Role: " + VERIFIER_ROLE,
                        "Choose the signature JSON from Step 2",
                        "Click Verify Signature",
                        "If needed, also choose the original document and key JSON"
                }));
        guide.add(Box.createVerticalStrut(16));

        JLabel tips = new JLabel(tipsHtml(
                "Quick tips",
                new String[] {
                        "Teacher/User creates key + signature JSON.",
                        "Student/Admin verifies that signature JSON.",
                        "Any tampering makes the result INVALID.",
                        "Do not select key JSON as Signature JSON."
                },
                360));
        tips.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tips.setAlignmentX(Component.LEFT_ALIGNMENT);
        guide.add(tips);

        guide.add(Box.createVerticalGlue());
        return guide;
    }

    private JPanel stepCard(String number, String title, String[] bulletPoints) {
        JPanel card = new JPanel(new BorderLayout(8, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(224, 232, 245)),
                new EmptyBorder(12, 12, 12, 12)));
        card.setBackground(new Color(250, 252, 255));

        JLabel badge = new JLabel(number, SwingConstants.CENTER);
        badge.setOpaque(true);
        badge.setBackground(new Color(38, 120, 235));
        badge.setForeground(Color.WHITE);
        badge.setFont(new Font("SansSerif", Font.BOLD, 16));
        badge.setPreferredSize(new Dimension(30, 30));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        JLabel desc = new JLabel(bulletsHtml(bulletPoints, 330));
        desc.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(badge);
        top.add(titleLabel);

        card.add(top, BorderLayout.NORTH);
        card.add(desc, BorderLayout.CENTER);
        return card;
    }

    private String bulletsHtml(String[] items, int width) {
        StringBuilder html = new StringBuilder("<html><div style='width:")
                .append(width)
                .append("px; line-height:1.35;'>");
        html.append("<ul style='margin:6px 0 0 18px; padding:0;'>");
        for (String item : items) {
            html.append("<li style='margin:0 0 4px 0;'>").append(escapeHtml(item)).append("</li>");
        }
        html.append("</ul></div></html>");
        return html.toString();
    }

    private String tipsHtml(String heading, String[] items, int width) {
        StringBuilder html = new StringBuilder("<html><div style='width:")
                .append(width)
                .append("px; line-height:1.35;'><b>")
                .append(escapeHtml(heading))
                .append("</b><ul style='margin:6px 0 0 18px; padding:0;'>");
        for (String item : items) {
            html.append("<li style='margin:0 0 4px 0;'>").append(escapeHtml(item)).append("</li>");
        }
        html.append("</ul></div></html>");
        return html.toString();
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private JTabbedPane buildTabsPanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Teacher/User - Generate Keys", buildKeyPanel());
        tabs.addTab("2. Teacher/User - Sign", buildSignPanel());
        tabs.addTab("3. Student/Admin - Verify", buildVerifyPanel());
        return tabs;
    }

    private JPanel buildKeyPanel() {
        JPanel panel = createSectionPanel(
                "Teacher/User: Generate key pair",
                "Create one key JSON file that contains both private and public key.");

        panel.add(formRow("Key alias", keyAliasField, "Type a friendly name like teacher, admin, or user1."));
        panel.add(formRow("RSA key size", keySizeField, "Use 2048 or higher for standard security."));

        generatedKeyPathField.setEditable(false);
        panel.add(fileRow("Save key JSON to", generatedKeyPathField,
                "Where the app will save the key pair JSON file.",
                "Choose Save Location", e -> chooseSaveFile(generatedKeyPathField, "JSON files", "json")));

        panel.add(actionRow(
                button("Generate and Save Keys", new Color(38, 120, 235), Color.WHITE, e -> generateAndSaveKeys())));
        panel.add(infoBox(
                "Teacher/User input: key alias + key size. System output: key pair JSON file."));
        return panel;
    }

    private JPanel buildSignPanel() {
        JPanel panel = createSectionPanel(
                "Teacher/User: Sign document",
                "Use your private key to sign a file and create a signature JSON package.");

        signDocumentField.setEditable(false);
        signKeyField.setEditable(false);
        signOutputField.setEditable(false);

        panel.add(fileRow("Document to sign", signDocumentField,
                "Choose the original file you want to sign. You can select PDF, TXT, DOCX, or image files.",
                "Browse Document", e -> chooseOpenFile(signDocumentField, true)));

        panel.add(fileRow("Key pair JSON", signKeyField,
                "Choose the JSON file that contains the private key for signing.",
                "Browse Key File", e -> chooseOpenFile(signKeyField, false)));

        panel.add(fileRow("Signature output JSON", signOutputField,
                "Choose where the signed JSON package should be saved.",
                "Choose Save Location", e -> chooseSaveFile(signOutputField, "JSON files", "json")));

        panel.add(actionRow(button("Sign Document Now", new Color(32, 166, 90), Color.WHITE, e -> signDocument())));
        panel.add(infoBox(
                "Teacher/User provides: document + key JSON. System creates: signed JSON package (.signed.json)."));
        return panel;
    }

    private JPanel buildVerifyPanel() {
        JPanel panel = createSectionPanel(
                "Student/Admin: Verify signature",
                "Check whether the received signed JSON is authentic and unchanged.");

        verifySignatureField.setEditable(false);
        verifyDocumentField.setEditable(false);
        verifyKeyField.setEditable(false);

        panel.add(fileRow("Signature JSON", verifySignatureField,
                "Choose the signature package created during signing.",
                "Browse Signature", e -> chooseOpenFile(verifySignatureField, false)));

        panel.add(fileRow("Original document (optional)", verifyDocumentField,
                "Choose the original document if you want to compare the file directly.",
                "Browse Document", e -> chooseOpenFile(verifyDocumentField, true)));

        // Removed the Public key JSON input per UI update request
        panel.add(infoBox(
                "Student/Admin provides: signature JSON. Optional: original document. Result: VALID or INVALID."));

        panel.add(actionRow(button("Verify Signature", new Color(220, 120, 35), Color.WHITE, e -> verifyDocument())));

        verifyResultLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        verifyResultLabel.setOpaque(true);
        verifyResultLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 228, 240)),
                new EmptyBorder(14, 14, 14, 14)));
        verifyResultLabel.setBackground(new Color(245, 247, 250));
        panel.add(verifyResultLabel);

        verifyDetailsArea.setEditable(false);
        verifyDetailsArea.setLineWrap(true);
        verifyDetailsArea.setWrapStyleWord(true);
        verifyDetailsArea.setOpaque(false);
        verifyDetailsArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        panel.add(infoBoxComponent(verifyDetailsArea,
                "Verification details will appear here after you click Verify Signature."));

        return panel;
    }

    private JPanel createSectionPanel(String headingText, String subText) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        panel.setBackground(Color.WHITE);

        JLabel heading = new JLabel(headingText);
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea sub = new JTextArea(subText);
        sub.setEditable(false);
        sub.setOpaque(false);
        sub.setLineWrap(true);
        sub.setWrapStyleWord(true);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(6));
        panel.add(sub);
        panel.add(Box.createVerticalStrut(14));
        return panel;
    }

    private JPanel formRow(String label, JTextField field, String helpText) {
        JPanel container = new JPanel(new BorderLayout(8, 4));
        container.setOpaque(false);
        container.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel jLabel = new JLabel(label);
        jLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        field.setPreferredSize(new Dimension(350, 30));

        JTextArea help = helpTextArea(helpText);

        container.add(jLabel, BorderLayout.NORTH);
        container.add(field, BorderLayout.CENTER);
        container.add(help, BorderLayout.SOUTH);
        container.add(Box.createVerticalStrut(8), BorderLayout.EAST);
        return container;
    }

    private JPanel fileRow(String label, JTextField field, String helpText, String buttonText,
            java.awt.event.ActionListener listener) {
        JPanel container = new JPanel(new BorderLayout(8, 4));
        container.setOpaque(false);
        container.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel jLabel = new JLabel(label);
        jLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        field.setPreferredSize(new Dimension(350, 30));
        inputRow.add(field, BorderLayout.CENTER);
        inputRow.add(button(buttonText, new Color(240, 243, 247), new Color(30, 30, 30), listener), BorderLayout.EAST);

        JTextArea help = helpTextArea(helpText);

        container.add(jLabel, BorderLayout.NORTH);
        container.add(inputRow, BorderLayout.CENTER);
        container.add(help, BorderLayout.SOUTH);
        return container;
    }

    private JPanel actionRow(JButton button) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(button);
        return row;
    }

    private JButton button(String text, Color background, Color foreground, java.awt.event.ActionListener listener) {
        JButton button = new JButton(text);
        button.addActionListener(listener);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return button;
    }

    private JTextArea helpTextArea(String text) {
        JTextArea help = new JTextArea(text);
        help.setEditable(false);
        help.setOpaque(false);
        help.setLineWrap(true);
        help.setWrapStyleWord(true);
        help.setFont(new Font("SansSerif", Font.PLAIN, 12));
        help.setForeground(new Color(102, 102, 102));
        return help;
    }

    private JPanel infoBox(String text) {
        JTextArea area = new JTextArea(text);
        return infoBoxComponent(area, null);
    }

    private JPanel infoBoxComponent(JTextArea area, String title) {
        JPanel box = new JPanel(new BorderLayout());
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 228, 240)),
                new EmptyBorder(10, 12, 10, 12)));
        box.setBackground(new Color(249, 251, 255));

        if (title != null) {
            JLabel label = new JLabel(title);
            label.setFont(new Font("SansSerif", Font.BOLD, 13));
            box.add(label, BorderLayout.NORTH);
        }

        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("SansSerif", Font.PLAIN, 13));
        box.add(area, BorderLayout.CENTER);
        return box;
    }

    private void chooseOpenFile(JTextField target, boolean anyFile) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose file");
        if (!anyFile) {
            chooser.setFileFilter(new FileNameExtensionFilter("JSON files", "json"));
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseSaveFile(JTextField target, String description, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save file");
        chooser.setFileFilter(new FileNameExtensionFilter(description, extension));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            String path = file.getAbsolutePath();
            if (!path.toLowerCase().endsWith("." + extension)) {
                path = path + "." + extension;
            }
            target.setText(path);
        }
    }

    private void generateAndSaveKeys() {
        try {
            String alias = keyAliasField.getText().trim();
            if (alias.isEmpty()) {
                throw new IllegalArgumentException("Please type a key alias first.");
            }
            int keySize = Integer.parseInt(keySizeField.getText().trim());
            if (keySize < 2048) {
                throw new IllegalArgumentException("Use at least 2048 for RSA.");
            }

            String outputPath = generatedKeyPathField.getText().trim();
            if (outputPath.isEmpty()) {
                outputPath = defaultOutputPath("keys", alias + "-keypair.json");
                generatedKeyPathField.setText(outputPath);
            }

            KeyPair keyPair = cryptoService.generateRsaKeyPair(keySize);
            KeyPairRecord record = cryptoService.toRecord(alias, keyPair, keySize);
            jsonStore.write(new File(outputPath), record);

            updateProgress(1);
            appendLog("Keys saved to: " + outputPath);
            JOptionPane.showMessageDialog(this,
                    "Keys generated successfully.\n\nNext, go to Step 2: Sign Document.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void signDocument() {
        try {
            String documentPath = signDocumentField.getText().trim();
            String keyPath = signKeyField.getText().trim();
            String outputPath = signOutputField.getText().trim();

            if (documentPath.isEmpty()) {
                throw new IllegalArgumentException("Please choose the document you want to sign.");
            }
            if (keyPath.isEmpty()) {
                throw new IllegalArgumentException("Please choose the JSON file that contains the private key.");
            }
            if (outputPath.isEmpty()) {
                outputPath = defaultOutputPath("signatures",
                        removeExtension(new File(documentPath).getName()) + ".signed.json");
                signOutputField.setText(outputPath);
            }

            byte[] documentBytes = Files.readAllBytes(Path.of(documentPath));
            KeyPairRecord keyPairRecord = jsonStore.read(new File(keyPath), KeyPairRecord.class);
            if (keyPairRecord.privateKeyBase64 == null || keyPairRecord.privateKeyBase64.isBlank()) {
                throw new IllegalStateException("The selected key JSON does not contain a private key.");
            }

            byte[] signatureBytes = cryptoService.sign(documentBytes,
                    cryptoService.privateKeyFromBase64(keyPairRecord.privateKeyBase64));
            SignatureRecord signatureRecord = cryptoService.createSignatureRecord(
                    SIGNER_ROLE,
                    VERIFIER_ROLE,
                    keyPairRecord.alias,
                    new File(documentPath).getName(),
                    getExtension(new File(documentPath).getName()),
                    documentBytes,
                    cryptoService.publicKeyFromBase64(keyPairRecord.publicKeyBase64),
                    signatureBytes);
            jsonStore.write(new File(outputPath), signatureRecord);

            updateProgress(2);
            appendLog("Signature saved to: " + outputPath);
            JOptionPane.showMessageDialog(this,
                    "Document signed successfully by " + SIGNER_ROLE + ".\n\nNow " + VERIFIER_ROLE
                            + " can verify this file in Step 3.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void verifyDocument() {
        try {
            String signaturePath = verifySignatureField.getText().trim();
            if (signaturePath.isEmpty()) {
                throw new IllegalArgumentException("Please choose the signature JSON file.");
            }

            SignatureRecord record = jsonStore.read(new File(signaturePath), SignatureRecord.class);

            byte[] documentBytes = null;
            String documentPath = verifyDocumentField.getText().trim();
            if (!documentPath.isEmpty()) {
                documentBytes = Files.readAllBytes(Path.of(documentPath));
            }

            java.security.PublicKey publicKey = null;
            String keyPath = verifyKeyField.getText().trim();
            if (!keyPath.isEmpty()) {
                KeyPairRecord keyPairRecord = jsonStore.read(new File(keyPath), KeyPairRecord.class);
                publicKey = cryptoService.publicKeyFromBase64(keyPairRecord.publicKeyBase64);
            }

            VerificationResult result = cryptoService.verifyRecord(record, documentBytes, publicKey);
            updateResultPanel(result);
            updateProgress(3);
            appendLog(VERIFIER_ROLE + " verification result: " + result.message + " - " + result.details);
            JOptionPane.showMessageDialog(this, result.message + "\n\n" + result.details);
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void updateResultPanel(VerificationResult result) {
        if (result.valid) {
            verifyResultLabel.setText("VALID SIGNATURE");
            verifyResultLabel.setBackground(new Color(214, 244, 219));
            verifyResultLabel.setForeground(new Color(18, 94, 36));
        } else {
            verifyResultLabel.setText("INVALID SIGNATURE");
            verifyResultLabel.setBackground(new Color(255, 227, 227));
            verifyResultLabel.setForeground(new Color(156, 29, 29));
        }

        verifyDetailsArea.setText(
                "Message: " + result.message + "\n" +
                        "Details: " + result.details + "\n" +
                        "Computed hash: " + nullToText(result.computedHashBase64) + "\n" +
                        "Stored hash: " + nullToText(result.storedHashBase64) + "\n" +
                        "Signature algorithm: " + nullToText(result.signatureAlgorithm) + "\n" +
                        "Hash algorithm: " + nullToText(result.hashAlgorithm));
    }

    private void updateProgress(int step) {
        workflowProgress.setValue(step);
        workflowProgress.setString("Step " + step + " of 3");
    }

    private void showError(Exception ex) {
        appendLog("ERROR: " + ex.getMessage());
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void appendLog(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private String defaultOutputPath(String folder, String fileName) {
        File base = new File(System.getProperty("user.dir"), "app-data" + File.separator + folder);
        return new File(base, fileName).getAbsolutePath();
    }

    private String removeExtension(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index > 0 ? fileName.substring(0, index) : fileName;
    }

    private String getExtension(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index > 0 ? fileName.substring(index + 1) : "";
    }

    private String nullToText(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }
}