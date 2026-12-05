package cafe;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

public class ThemeTest {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Theme check skipped: no display available.");
            return;
        }
        MainFrame[] frames = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            frames[0] = new MainFrame();
            frames[0].setVisible(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = frames[0];
            try {
                JLabel receipt = find(frame, JLabel.class, "RECEIPT");
                JLabel toppings = find(frame, JLabel.class, "Toppings");
                JButton checkout = find(frame, JButton.class, "Checkout");
                if (!receipt.getFont().getFamily().equals("Open Sauce Sans")
                        || !checkout.getFont().getFamily().equals("Open Sauce Sans")) {
                    throw new AssertionError("Open Sauce Sans is not applied to the interface");
                }
                if (contrast(checkout.getForeground(), checkout.getBackground()) < 4.5) {
                    throw new AssertionError("Checkout button text contrast is too low");
                }
                if (toppings.getWidth() < toppings.getPreferredSize().width) {
                    throw new AssertionError("Toppings label is clipped");
                }
                if (args.length > 0) {
                    BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(),
                            BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics graphics = image.getGraphics();
                    frame.paint(graphics);
                    graphics.dispose();
                    try {
                        ImageIO.write(image, "png", new File(args[0]));
                    } catch (java.io.IOException e) {
                        throw new AssertionError("Could not save theme preview", e);
                    }
                }
            } finally {
                frame.dispose();
            }
        });
        System.out.println("Theme checks passed.");
    }

    private static <T extends Component> T find(Container container, Class<T> type, String text) {
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                String label = component instanceof JLabel ? ((JLabel) component).getText()
                        : component instanceof JButton ? ((JButton) component).getText() : null;
                if (text.equals(label)) return type.cast(component);
            }
            if (component instanceof Container) {
                T result = find((Container) component, type, text);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static double contrast(Color first, Color second) {
        double a = luminance(first);
        double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(Color color) {
        return 0.2126 * channel(color.getRed()) + 0.7152 * channel(color.getGreen())
                + 0.0722 * channel(color.getBlue());
    }

    private static double channel(int value) {
        double v = value / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
