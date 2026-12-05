package cafe;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

public class SprinklesTest {
    public static void main(String[] args) throws Exception {
        checkDrink("Coffee", "Latte");
        checkDrink("Tea", "Matcha");
        checkDrink("Tea", "Green Tea");

        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("GUI check skipped: no display available.");
        } else {
            SwingUtilities.invokeAndWait(SprinklesTest::checkGui);
        }
        System.out.println("Sprinkles checks passed.");
    }

    private static void checkDrink(String category, String name) {
        Drink withSprinkles = drink(category, name, true);
        Drink withoutSprinkles = drink(category, name, false);
        Order order = new Order();
        order.addDrink(withSprinkles);
        if (!order.generateReceipt().contains("Sprinkles: Free")) {
            throw new AssertionError("Sprinkles missing from " + name + " receipt");
        }
        if (withoutSprinkles.toString().contains("Sprinkles:")
                || withSprinkles.getItemTotal() != withoutSprinkles.getItemTotal()) {
            throw new AssertionError("Incorrect sprinkles selection or price for " + name);
        }
    }

    private static Drink drink(String category, String name, boolean sprinkles) {
        return new Drink(category, name, "Small", "Hot", "None", 0,
                "None", "None", false, sprinkles, 1);
    }

    private static void checkGui() {
        MainFrame frame = new MainFrame();
        try {
            JComboBox<?> category = field(frame, "cmbCategory", JComboBox.class);
            JComboBox<?> name = field(frame, "cmbDrinkName", JComboBox.class);
            JCheckBox sprinkles = field(frame, "chkSprinkles", JCheckBox.class);
            String[] coffeeMenu = {
                "Espresso", "Americano", "Latte", "Cappuccino", "Flat White", "Macchiato"
            };
            if (name.getItemCount() != coffeeMenu.length) {
                throw new AssertionError("Unexpected number of coffee options");
            }
            for (int i = 0; i < coffeeMenu.length; i++) {
                if (!coffeeMenu[i].equals(name.getItemAt(i))) {
                    throw new AssertionError("Unexpected coffee option at index " + i);
                }
            }
            sprinkles.setSelected(true);
            category.setSelectedItem("Tea");
            name.setSelectedItem("Matcha");
            if (!sprinkles.isEnabled() || !sprinkles.isSelected()) {
                throw new AssertionError("Sprinkles unavailable or cleared for matcha");
            }
            name.setSelectedItem("Green Tea");
            if (!sprinkles.isEnabled() || !sprinkles.isSelected()) {
                throw new AssertionError("Sprinkles unavailable or cleared for tea");
            }
        } finally {
            frame.dispose();
        }
    }

    private static <T> T field(MainFrame frame, String name, Class<T> type) {
        try {
            Field field = MainFrame.class.getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(frame));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not inspect " + name, e);
        }
    }
}
