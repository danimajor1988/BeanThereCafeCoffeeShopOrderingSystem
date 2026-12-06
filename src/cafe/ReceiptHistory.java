package cafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores up to five completed receipts in a text file, newest first.
 */
public class ReceiptHistory {
    private static final int MAX_RECEIPTS = 5;
    private static final String SEPARATOR = "\n\n----- END OF RECEIPT -----\n\n";
    private final Path file;

    public ReceiptHistory(Path file) {
        this.file = file.toAbsolutePath();
    }

    public List<String> readReceipts() throws IOException {
        String contents;
        try {
            contents = Files.readString(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            if (Files.notExists(file)) return new ArrayList<>();
            throw e;
        }

        List<String> receipts = new ArrayList<>();
        int start = 0;
        while (start < contents.length()) {
            int end = contents.indexOf(SEPARATOR, start);
            if (end <= start) {
                throw new IOException("Receipt history file has an invalid format: " + file);
            }
            receipts.add(contents.substring(start, end));
            start = end + SEPARATOR.length();
        }
        if (receipts.size() > MAX_RECEIPTS) {
            throw new IOException("Receipt history contains more than five receipts: " + file);
        }
        return receipts;
    }

    public void saveReceipt(String receipt) throws IOException {
        if (receipt == null || receipt.isEmpty() || receipt.contains(SEPARATOR)) {
            throw new IllegalArgumentException("Invalid receipt text");
        }
        List<String> receipts = readReceipts();
        receipts.add(0, receipt);
        if (receipts.size() > MAX_RECEIPTS) {
            receipts.remove(receipts.size() - 1);
        }

        StringBuilder contents = new StringBuilder();
        for (String savedReceipt : receipts) {
            contents.append(savedReceipt).append(SEPARATOR);
        }
        Path directory = file.getParent();
        Files.createDirectories(directory);
        Path temporaryFile = Files.createTempFile(directory, "receipt-history-", ".tmp");
        try {
            Files.writeString(temporaryFile, contents, StandardCharsets.UTF_8);
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
