# SecureShare Pro: AES Encrypted File Transfer

This project presents a **secure, cross-platform client-server solution for file transfer** that uses **AES-128 encryption** to protect data during transmission over a network.

SecureShare Pro ensures that confidential files can be shared between two parties (Sender/Client and Receiver/Server) while maintaining **confidentiality and integrity** throughout the entire process.

## ✨ Features

### 🔒 Core Security

* **AES-128 Encryption:** Files are encrypted using the industry-standard **Advanced Encryption Standard (AES)** algorithm with a 128-bit key derived from a shared secret, ensuring strong, reliable cryptographic protection.
* **Secure Channel:** The entire file transfer is encapsulated within a secure socket connection, guaranteeing end-to-end security.
* **Key Derivation:** The encryption key is derived from a configurable string using SHA-1 hashing, providing flexibility and security.

### 💻 Application Structure

* **Java-based:** Built entirely in Java, ensuring **cross-platform compatibility** (Windows, macOS, Linux).
* **Multi-threaded Server (`FileReceiver`):** The server is designed to handle **multiple concurrent client connections** without blocking, allowing for simultaneous file transfers.
* **Separate Components:** Clear separation of concerns into three files: `FileSenderGUI`, `FileReceiver`, and `CryptoUtils`.

### 🖥️ Enhanced User Experience (Client GUI)

* **Native Look and Feel:** Uses the host operating system's native UI controls (System Look and Feel) for a **clean, familiar, and modern appearance** without external libraries.
* **Dynamic Progress Tracking:** Features a `JProgressBar` and status label that update in **real-time**, displaying:
    * Transfer Percentage (%)
    * Transfer Speed (KB/s)
    * Estimated Time of Arrival (ETA)
* **Visual Status Feedback:** The status message changes color (e.g., **Orange** for connecting, **Blue** for transferring, **Green** for success, **Red** for error) for instant feedback.

***

## 🎯 Objectives

* Build a foundational client-server architecture using standard Java `Socket` programming.
* Implement robust **AES-128 file encryption/decryption** that works seamlessly on both the client and server sides.
* Develop a responsive, user-friendly graphical interface using **Java Swing** for file selection and transfer monitoring.
* Ensure the server is **multi-threaded** to handle a high volume of file transfer requests concurrently.
* Provide detailed, non-blocking feedback to the user on the transfer progress, speed, and status.

***

## 🛠️ Technologies Used

| Category | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Python 3.x | Core programming language |
| **Networking** | Java `Socket` & `ServerSocket` | Establishing and managing TCP connections. |
| **Cryptography** | JavaX Crypto API (AES) | Performing the core symmetric encryption/decryption. |
| **Concurrency** | Java `Thread` & `SwingWorker` | Multi-threaded server operation and non-blocking client UI. |
| **GUI** | Java Swing (Jframe, JProgressBar) | Building the user interface for client and server monitoring. |
| **Data Handling** | `DataInputStream`, `DataOutputStream` | Managing metadata (file name, size) exchange between client and server. |

***

## 🚀 Overview

SecureShare Pro is a robust, end-to-end demonstration of integrating **network programming, cryptography, and modern UI/UX principles** in a single Java desktop application.

It serves as an excellent reference for anyone looking to build **secure data-handling features** into their applications, proving that security doesn't have to compromise user experience.

Whether for **educational purposes** in network security courses or as a **proof-of-concept** for internal utility tools, this project provides a clear and functional framework for encrypted data transfer.
