package cafe;

import java.awt.Component;
import java.awt.Container;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class ReceiptHistoryGuiTest {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Receipt GUI checks skipped: no display available.");
            return;
        }
        Path directory = Files.createTempDirectory("cafe-receipt-gui-test-");
        Path file = directory.resolve("history.txt");
        try {
            ReceiptHistory store = new ReceiptHistory(file);
            store.saveReceipt("Previous receipt: Cookie");
            List<String> printed = new ArrayList<>();
            boolean[] failPrint = {false};
            SwingUtilities.invokeAndWait(() -> {
                MainFrame frame = new MainFrame(store, receipt -> {
                    if (failPrint[0]) throw new PrinterException("Printer unavailable");
                    printed.add(receipt.getText());
                    return true;
                });
                try {
                    Order order = order(frame);
                    order.addPastry(new Pastry("Bagel", 1, 1.00));
                    DialogCloser checkout = new DialogCloser("Payment", "Cash", "Order Complete", null);
                    frame.checkout();
                    checkout.verify();
                    if (order(frame).getPastryCount() != 0) {
                        throw new AssertionError("Successful checkout did not clear the order");
                    }
                    if (!printed.isEmpty()) {
                        throw new AssertionError("Checkout must not invoke printing");
                    }

                    JButton historyButton = find(frame, JButton.class, "View last 5 receipts");
                    JButton checkoutButton = find(frame, JButton.class, "Checkout");
                    Container footer = historyButton.getParent();
                    if (!historyButton.getBackground().equals(checkoutButton.getBackground())
                            || !(footer.getLayout() instanceof BorderLayout)
                            || ((BorderLayout) footer.getLayout()).getLayoutComponent(BorderLayout.SOUTH)
                                    != historyButton
                            || !contains(footer, field(frame, "lblTotal", javax.swing.JLabel.class))) {
                        throw new AssertionError("Receipt button must be olive and below the totals");
                    }

                    DialogCloser viewOnly = new DialogCloser(
                            "Recent receipts (newest first)", null, null, "Bagel");
                    historyButton.doClick();
                    viewOnly.verify();
                    if (!printed.isEmpty()) {
                        throw new AssertionError("Viewing a receipt must not invoke printing");
                    }

                    HistoryCloser history = new HistoryCloser(false);
                    historyButton.doClick();
                    history.verify();
                    if (checkout.rows != history.rows || checkout.columns != history.columns
                            || !checkout.font.equals(history.font)
                            || checkout.editable || history.editable) {
                        throw new AssertionError("Receipt history does not match the checkout popup");
                    }
                    if (!printed.equals(List.of("Previous receipt: Cookie"))) {
                        throw new AssertionError("Selected receipt was not sent to the printer: " + printed);
                    }

                    failPrint[0] = true;
                    HistoryCloser printError = new HistoryCloser(true);
                    historyButton.doClick();
                    printError.verify();
                    failPrint[0] = false;

                    try {
                        Files.writeString(file, "corrupt", StandardCharsets.UTF_8);
                    } catch (java.io.IOException e) {
                        throw new AssertionError(e);
                    }
                    order(frame).addPastry(new Pastry("Bagel", 1, 1.00));
                    DialogCloser failedSave = new DialogCloser("Payment", "Cash", "Receipt save failed", null);
                    frame.checkout();
                    failedSave.verify();
                    if (order(frame).getPastryCount() != 1) {
                        throw new AssertionError("Failed save cleared the order");
                    }
                } finally {
                    frame.dispose();
                }
            });
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
        System.out.println("Receipt GUI checks passed.");
    }

    private static class DialogCloser {
        private boolean firstSeen;
        private boolean secondSeen;
        private String error;
        private int ticks;
        private final boolean expectsSecond;
        private int rows;
        private int columns;
        private Font font;
        private boolean editable;

        DialogCloser(String firstTitle, String buttonText, String secondTitle, String expectedText) {
            expectsSecond = secondTitle != null;
            Timer timer = new Timer(50, null);
            timer.addActionListener(event -> {
                if (++ticks > 200) {
                    error = "Timed out waiting for dialogs";
                    timer.stop();
                    for (Window window : Window.getWindows()) {
                        if (window instanceof JDialog && window.isShowing()) window.dispose();
                    }
                    return;
                }
                for (Window window : Window.getWindows()) {
                    if (!(window instanceof JDialog) || !window.isShowing()) continue;
                    JDialog dialog = (JDialog) window;
                    if (firstTitle.equals(dialog.getTitle()) && !firstSeen) {
                        firstSeen = true;
                        if (buttonText != null) {
                            JButton button = find(dialog, JButton.class, buttonText);
                            if (button == null) {
                                error = "Missing button: " + buttonText;
                                dialog.dispose();
                                timer.stop();
                            } else {
                                button.doClick();
                            }
                        } else {
                            if (expectedText != null) {
                                JTextArea text = find(dialog, JTextArea.class, null);
                                if (text == null || !text.getText().contains(expectedText)) {
                                    error = "Saved receipt missing from history";
                                } else {
                                    captureReceiptStyle(text);
                                }
                            }
                            dialog.dispose();
                            timer.stop();
                        }
                    } else if (secondTitle != null && secondTitle.equals(dialog.getTitle())) {
                        secondSeen = true;
                        if ("Order Complete".equals(secondTitle)) {
                            JTextArea text = find(dialog, JTextArea.class, null);
                            if (text == null) {
                                error = "Checkout receipt was not displayed";
                            } else {
                                captureReceiptStyle(text);
                            }
                        }
                        dialog.dispose();
                        timer.stop();
                    }
                }
            });
            timer.start();
        }

        void verify() {
            if (error != null || !firstSeen || (expectsSecond && !secondSeen)) {
                throw new AssertionError(error == null ? "Expected dialogs were not shown" : error);
            }
        }

        private void captureReceiptStyle(JTextArea text) {
            rows = text.getRows();
            columns = text.getColumns();
            font = text.getFont();
            editable = text.isEditable();
        }
    }

    private static class HistoryCloser {
        private boolean printClicked;
        private boolean closeClicked;
        private String error;
        private int ticks;
        private int rows;
        private int columns;
        private Font font;
        private boolean editable;
        private boolean errorSeen;
        private final boolean expectPrintError;

        HistoryCloser(boolean expectPrintError) {
            this.expectPrintError = expectPrintError;
            Timer timer = new Timer(50, null);
            timer.addActionListener(event -> {
                if (++ticks > 200) {
                    error = "Timed out waiting for receipt history";
                    timer.stop();
                    for (Window window : Window.getWindows()) {
                        if (window instanceof JDialog && window.isShowing()) window.dispose();
                    }
                    return;
                }
                for (Window window : Window.getWindows()) {
                    if (!(window instanceof JDialog) || !window.isShowing()) continue;
                    JDialog dialog = (JDialog) window;
                    if ("Print failed".equals(dialog.getTitle())) {
                        errorSeen = true;
                        dialog.dispose();
                        continue;
                    }
                    if (!"Recent receipts (newest first)".equals(dialog.getTitle())) continue;
                    if (!printClicked) {
                        JList<?> list = find(dialog, JList.class, null);
                        JTextArea text = find(dialog, JTextArea.class, null);
                        JButton print = find(dialog, JButton.class, "Print");
                        if (list == null || list.getModel().getSize() != 2 || text == null
                                || !text.getText().contains("Bagel") || print == null) {
                            error = "Receipt selection or preview is missing";
                            dialog.dispose();
                            timer.stop();
                            return;
                        }
                        rows = text.getRows();
                        columns = text.getColumns();
                        font = text.getFont();
                        editable = text.isEditable();
                        list.setSelectedIndex(1);
                        if (!"Previous receipt: Cookie".equals(text.getText())) {
                            error = "Receipt selection did not update the preview";
                            dialog.dispose();
                            timer.stop();
                            return;
                        }
                        printClicked = true;
                        print.doClick();
                    } else {
                        JButton close = find(dialog, JButton.class, "Close");
                        if (close == null) {
                            error = "Close button missing";
                            dialog.dispose();
                        } else {
                            closeClicked = true;
                            close.doClick();
                        }
                        timer.stop();
                    }
                }
            });
            timer.start();
        }

        void verify() {
            if (error != null || !printClicked || !closeClicked || (expectPrintError && !errorSeen)) {
                throw new AssertionError(error == null ? "Receipt history was not completed" : error);
            }
        }
    }

    private static Order order(MainFrame frame) {
        return field(frame, "currentOrder", Order.class);
    }

    private static <T> T field(MainFrame frame, String name, Class<T> type) {
        try {
            Field field = MainFrame.class.getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(frame));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean contains(Container parent, Component child) {
        return SwingUtilities.isDescendingFrom(child, parent);
    }

    private static <T extends Component> T find(Container container, Class<T> type, String text) {
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)
                    && (text == null || component instanceof JButton
                    && text.equals(((JButton) component).getText()))) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                T result = find((Container) component, type, text);
                if (result != null) return result;
            }
        }
        return null;
    }
}
