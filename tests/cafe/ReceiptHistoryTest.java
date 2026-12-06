package cafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public class ReceiptHistoryTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("cafe-receipt-test-");
        Path file = directory.resolve("receipts").resolve("history.txt");
        try {
            ReceiptHistory history = new ReceiptHistory(file);
            if (!history.readReceipts().isEmpty()) {
                throw new AssertionError("New history should be empty");
            }
            for (int i = 1; i <= 6; i++) {
                history.saveReceipt("Receipt " + i + "\nTotal: $3.75\nPayment Method: Cash");
            }
            List<String> receipts = new ReceiptHistory(file).readReceipts();
            List<String> expected = Arrays.asList(
                    "Receipt 6\nTotal: $3.75\nPayment Method: Cash",
                    "Receipt 5\nTotal: $3.75\nPayment Method: Cash",
                    "Receipt 4\nTotal: $3.75\nPayment Method: Cash",
                    "Receipt 3\nTotal: $3.75\nPayment Method: Cash",
                    "Receipt 2\nTotal: $3.75\nPayment Method: Cash");
            if (!receipts.equals(expected)) {
                throw new AssertionError("History did not retain the last five in order: " + receipts);
            }
            Files.writeString(file, "incomplete receipt", StandardCharsets.UTF_8);
            try {
                history.saveReceipt("new receipt");
                throw new AssertionError("Corrupt history must not be overwritten");
            } catch (IOException expectedError) {
                if (!Files.readString(file, StandardCharsets.UTF_8).equals("incomplete receipt")) {
                    throw new AssertionError("Corrupt history was overwritten");
                }
            }
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.getParent());
            Files.deleteIfExists(directory);
        }
        System.out.println("Receipt history checks passed.");
    }
}
