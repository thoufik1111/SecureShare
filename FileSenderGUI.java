import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.util.Arrays;

public class FileSenderGUI {
    // --- Configuration Constants ---
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 5000;
    private static final String SECRET_KEY = "YourSuperSecretKey";

    // UI Components
    private JFrame frame;
    private JLabel fileLabel;
    private JLabel statusLabel;
    private JProgressBar progressBar;
    private JButton sendButton;
    private JButton chooseButton;

    public static void main(String[] args) {
        // 1. Set the System's Native Look and Feel (No external JAR needed)
        try {
            String systemLookAndFeel = UIManager.getSystemLookAndFeelClassName();
            UIManager.setLookAndFeel(systemLookAndFeel);
        } catch (Exception ex) {
            System.err.println("Could not set System Look and Feel. Using default Swing look.");
        }

        SwingUtilities.invokeLater(() -> new FileSenderGUI().createAndShowGUI());
    }

    private void createAndShowGUI() {
        // Frame setup
        frame = new JFrame("SecureShare: Encrypted File Client");
        frame.setSize(600, 350);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout()); // Use BorderLayout for the frame

        // --- 1. Top Panel (Title) ---
        JLabel titleLabel = new JLabel("SecureShare Client", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(new Color(0, 102, 204)); // Blue for branding
        titleLabel.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));
        frame.add(titleLabel, BorderLayout.NORTH);

        // --- 2. Center Content Panel (Using GridBagLayout for flexible control) ---
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);

        // A. File Selection Components
        chooseButton = new JButton("Select File...");
        chooseButton.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        fileLabel = new JLabel("Status: No file selected.", SwingConstants.CENTER);
        fileLabel.setFont(new Font("Segoe UI", Font.ITALIC, 14));

        // B. Action Button
        sendButton = new JButton("Encrypt & Send File to Server");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        sendButton.setBackground(new Color(40, 167, 69));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setEnabled(false); // Disabled until a file is chosen

        // C. Progress Bar
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);

        // D. Status Label
        statusLabel = new JLabel("Ready. Encrypted AES-128 transfer.", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        statusLabel.setForeground(Color.GRAY);

        // --- Layout Positioning using GBC ---

        // File Selection Button (Row 0)
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        contentPanel.add(chooseButton, gbc);

        // File Name Label (Row 1)
        gbc.gridy = 1;
        contentPanel.add(fileLabel, gbc);

        // Separator (Row 2)
        gbc.gridy = 2;
        contentPanel.add(Box.createRigidArea(new Dimension(0, 5)), gbc);

        // Send Button (Row 3)
        gbc.gridy = 3;
        gbc.ipady = 10; // Make the button taller
        contentPanel.add(sendButton, gbc);
        gbc.ipady = 0; // Reset padding

        // Progress Bar (Row 4)
        gbc.gridy = 4;
        gbc.insets = new Insets(15, 0, 8, 0); // Add top padding for spacing
        contentPanel.add(progressBar, gbc);
        gbc.insets = new Insets(8, 0, 8, 0); // Reset padding

        // Status Label (Row 5)
        gbc.gridy = 5;
        contentPanel.add(statusLabel, gbc);

        frame.add(contentPanel, BorderLayout.CENTER);
        frame.setVisible(true);

        // --- Action Listeners ---
        chooseButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            int result = fileChooser.showOpenDialog(frame);
            if (result == JFileChooser.APPROVE_OPTION) {
                File file = fileChooser.getSelectedFile();
                fileLabel.setText("Selected: " + file.getAbsolutePath() + " (" + String.format("%.2f KB", file.length() / 1024.0) + ")");
                sendButton.setEnabled(true);
                statusLabel.setText("File ready. Click SEND to begin transfer.");
                statusLabel.setForeground(Color.BLUE);
            }
        });

        sendButton.addActionListener(e -> {
            // Extract the file path from the fileLabel text
            String fullLabelText = fileLabel.getText();
            String pathPart = fullLabelText.substring(fullLabelText.indexOf(':') + 2); // Start after "Selected: "
            String filePath = pathPart.substring(0, pathPart.lastIndexOf('(') - 1); // Stop before file size (

            File file = new File(filePath);

            progressBar.setVisible(true);
            progressBar.setValue(0);
            sendButton.setEnabled(false);
            chooseButton.setEnabled(false);

            new FileTransferWorker(file).execute();
        });
    }

    // --- SwingWorker for non-blocking file transfer ---
    private class FileTransferWorker extends SwingWorker<String, Long> {
        private final File file;
        private final long originalFileSize;
        private long startTime;

        public FileTransferWorker(File file) {
            this.file = file;
            this.originalFileSize = file.length();
            statusLabel.setText("Status: Encrypting and Connecting...");
            statusLabel.setForeground(Color.ORANGE);
        }

        @Override
        protected String doInBackground() {
            startTime = System.currentTimeMillis();
            try {
                Cipher cipher = CryptoUtils.prepareCipher(SECRET_KEY, Cipher.ENCRYPT_MODE);

                try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
                     DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                     FileInputStream fis = new FileInputStream(file);
                     CipherInputStream cis = new CipherInputStream(fis, cipher)) {

                    dos.writeUTF(file.getName());
                    dos.writeLong(originalFileSize);

                    byte[] buffer = new byte[4096];
                    int read;
                    long totalSent = 0;

                    while ((read = cis.read(buffer)) != -1) {
                        dos.write(buffer, 0, read);
                        totalSent += read;
                        publish(totalSent); // Publish total bytes sent
                    }
                    dos.flush();

                    DataInputStream dis = new DataInputStream(socket.getInputStream());
                    return dis.readUTF();

                }
            } catch (ConnectException e) {
                return "Error: Could not connect to server. Is the server running?";
            } catch (Exception e) {
                return "Error during transfer: " + e.getMessage();
            }
        }

        @Override
        protected void process(java.util.List<Long> chunks) {
            long totalSent = chunks.get(chunks.size() - 1);
            int progress = (int) ((totalSent * 100) / originalFileSize);

            // Calculate speed and ETA
            long elapsed = System.currentTimeMillis() - startTime;
            double speedKBpS = (elapsed > 0) ? (totalSent / 1024.0) / (elapsed / 1000.0) : 0;
            long remainingBytes = originalFileSize - totalSent;
            long etaSeconds = (speedKBpS > 0) ? (long) ((remainingBytes / 1024.0) / speedKBpS) : 0;

            // Update progress bar and status label
            progressBar.setValue(progress);
            String etaString = (etaSeconds > 0 && progress < 100) ? String.format(" (ETA: %d sec)", etaSeconds) : "";

            statusLabel.setText(String.format("Transferring: %d%% | %.2f KB/s%s",
                    progress, speedKBpS, etaString));
            statusLabel.setForeground(new Color(0, 102, 204));
        }

        @Override
        protected void done() {
            try {
                String serverMsg = get();
                if (serverMsg.startsWith("Error")) {
                    statusLabel.setText(serverMsg);
                    statusLabel.setForeground(Color.RED);
                    progressBar.setForeground(Color.RED);
                } else {
                    statusLabel.setText("Transfer Complete! " + serverMsg);
                    statusLabel.setForeground(new Color(0, 128, 0));
                    progressBar.setValue(100);
                    progressBar.setForeground(new Color(0, 128, 0));
                }
            } catch (Exception ex) {
                statusLabel.setText("Fatal Error: " + ex.getMessage());
                statusLabel.setForeground(Color.RED);
            } finally {
                sendButton.setEnabled(true);
                chooseButton.setEnabled(true);
            }
        }
    }
}