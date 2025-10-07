import java.io.*;
import java.net.*;
import javax.swing.*;
import java.awt.*;
import java.util.Date;
import javax.crypto.Cipher;
import javax.crypto.CipherOutputStream;

public class FileReceiver extends JFrame {
    // --- Configuration Constants ---
    private static final int SERVER_PORT = 5000;
    private static final String RECEIVE_DIR = "received_files/";
    private static final String SECRET_KEY = "YourSuperSecretKey"; // Must match the client key!

    private JTextArea logArea;

    public FileReceiver() {
        // --- GUI Setup ---
        setTitle("SecureShare: Encrypted Receiver Server");
        setSize(600, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);

        JLabel titleLabel = new JLabel("SecureShare Server Log (Encrypted Files)", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        add(titleLabel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        setVisible(true);

        // Create the receiving directory if it doesn't exist
        File directory = new File(RECEIVE_DIR);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    // --- Logging Method ---
    public void log(String message) {
        // Ensure log updates happen on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            String timeStamp = new Date().toString();
            logArea.append("[" + timeStamp + "] " + message + "\n");
            // Auto-scroll to the bottom
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // --- Server Initialization ---
    public void startServer() {
        log("🚀 Server starting. Decryption Key: " + SECRET_KEY.substring(0, 4) + "...");
        try (ServerSocket serverSocket = new ServerSocket(SERVER_PORT)) {
            log("✅ Server successfully started on port " + SERVER_PORT + ". Waiting for encrypted clients...");

            // The main server loop to accept clients continuously
            while (true) {
                Socket clientSocket = serverSocket.accept();
                // Hand off the client connection to a new thread (Concurrency)
                new ClientHandler(clientSocket, this).start();
            }
        } catch (BindException e) {
            log("❌ Error: Port " + SERVER_PORT + " is already in use. Cannot start server.");
        } catch (IOException e) {
            log("❌ Server I/O Error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // Set System L&F for the server GUI as well
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ex) {}

        FileReceiver receiver = new FileReceiver();
        // Start server logic on a separate thread
        new Thread(receiver::startServer).start();
    }

    // --- Inner Class: Thread to handle a single client connection ---
    private static class ClientHandler extends Thread {
        private final Socket clientSocket;
        private final FileReceiver server;
        private final String clientInfo;

        public ClientHandler(Socket socket, FileReceiver server) {
            this.clientSocket = socket;
            this.server = server;
            this.clientInfo = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        }

        @Override
        public void run() {
            server.log("➡️ New client connection from: " + clientInfo);

            try (DataInputStream dis = new DataInputStream(clientSocket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream())) {

                // 1. Read metadata
                String fileName = dis.readUTF();
                long originalFileSize = dis.readLong(); // Read original file size

                server.log("   - Receiving encrypted file: " + fileName + " (Original size: " + String.format("%.2f KB", originalFileSize / 1024.0) + ")");

                // 2. Prepare output file and Cipher
                File outputFile = getUniqueOutputFile(fileName);
                Cipher cipher = CryptoUtils.prepareCipher(SECRET_KEY, Cipher.DECRYPT_MODE);

                try (FileOutputStream fos = new FileOutputStream(outputFile);
                     // The CipherOutputStream decrypts data as it's written to the file
                     CipherOutputStream cos = new CipherOutputStream(fos, cipher)) {

                    // 3. Read raw (encrypted) data from socket and write to CipherOutputStream
                    byte[] buffer = new byte[4096];
                    int read;

                    // Read until the client closes the stream or EOF
                    while ((read = dis.read(buffer)) != -1) {
                        cos.write(buffer, 0, read);
                    }

                    cos.close(); // Crucial: close to flush and finalize the decryption block

                    // 4. Send confirmation message
                    if (outputFile.length() > 0) {
                        String successMsg = "Transfer OK. File DECRYPTED and saved as: " + outputFile.getName();
                        dos.writeUTF(successMsg);
                        server.log("   - SUCCESS: Decrypted file saved as: " + outputFile.getName() + " (Actual size: " + String.format("%.2f KB", outputFile.length() / 1024.0) + ")");
                    } else {
                        String errorMsg = "Decryption FAILED or file empty. Check key/transfer.";
                        dos.writeUTF("Error: " + errorMsg);
                        server.log("   - FAILURE: " + errorMsg);
                    }

                } catch (Exception e) {
                    server.log("   - ERROR during Decryption/Save: " + e.getMessage());
                    dos.writeUTF("Error: Server failed to decrypt or save file.");
                }

            } catch (EOFException e) {
                server.log("   - Client " + clientInfo + " disconnected gracefully/prematurely.");
            } catch (SocketException e) {
                server.log("   - Connection lost with client " + clientInfo + ": " + e.getMessage());
            } catch (Exception e) {
                server.log("   - General I/O Error on client " + clientInfo + ": " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                    server.log("⬅️ Client " + clientInfo + " connection closed.");
                } catch (IOException e) {
                    server.log("Error closing socket: " + e.getMessage());
                }
            }
        }

        private File getUniqueOutputFile(String fileName) {
            File outputFile = new File(RECEIVE_DIR + fileName);
            int counter = 1;
            String baseName = fileName;
            String extension = "";
            int dotIndex = fileName.lastIndexOf('.');
            if (dotIndex > 0) {
                baseName = fileName.substring(0, dotIndex);
                extension = fileName.substring(dotIndex);
            }

            while(outputFile.exists()) {
                outputFile = new File(RECEIVE_DIR + baseName + "_" + counter + extension);
                counter++;
            }
            return outputFile;
        }
    }
}