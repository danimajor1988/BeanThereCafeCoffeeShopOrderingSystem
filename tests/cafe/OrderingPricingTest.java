package cafe;

public class OrderingPricingTest {
    public static void main(String[] args) {
        checkMilkPrice("None", 3.00);
        checkMilkPrice("Whole", 3.00);
        checkMilkPrice("Oat", 3.75);
        checkMilkPrice("Almond", 3.75);
        checkMilkPrice("Soy", 3.75);
        System.out.println("Ordering pricing checks passed.");
    }

    private static void checkMilkPrice(String milk, double expected) {
        Drink drink = new Drink("Coffee", "Espresso", "Small", "Hot", milk, 0,
                "None", "None", false, false, 1);
        if (Math.abs(drink.calculatePrice() - expected) > 0.0001) {
            throw new AssertionError("Incorrect price for " + milk + " milk");
        }

        String receipt = drink.toString();
        boolean shouldShowUpcharge = !"None".equals(milk) && !"Whole".equals(milk);
        if (receipt.contains("milk: +$0.75") != shouldShowUpcharge) {
            throw new AssertionError("Incorrect milk surcharge on receipt for " + milk);
        }
    }
}
