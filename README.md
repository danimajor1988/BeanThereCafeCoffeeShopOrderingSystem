# Bean There Cafe

Coffee, tea, and pastry ordering system for CS1410 SLCC Fall 2026.

## Run from Eclipse

1. Choose **File > Import > Existing Projects into Workspace** and select the cloned repository.
2. Confirm Eclipse has a JDK/JRE configured for the project.
3. Run `src/cafe/MainFrame.java` as a Java application.

## Run from VS Code

Open the repository folder and choose **Run Bean There Cafe** from the Run and
Debug view. The workspace includes a Java launch configuration and uses
Command Prompt for its integrated terminal so the app can be launched without
changing PowerShell's script execution policy. The Java extensions and a JDK
must be installed. The project targets Java 25 for compatibility with the
Java runtime bundled by the VS Code Java extension.

## Run from a terminal

From the repository root, compile and run with a JDK:

```sh
mkdir -p out
javac -d out src/cafe/*.java
java -cp "out:src" cafe.MainFrame
```

On Windows, use `;` instead of `:` in the Java classpath:

```bat
java -cp "out;src" cafe.MainFrame
```

The interface uses the bundled Open Sauce Sans font by Alfredo Marco Pradil,
distributed under the SIL Open Font License. See `src/fonts/OpenSauceSans-OFL.txt`.

## Recent receipts

Checkout saves the completed receipt, including the selected payment method,
to `receipts/last-five-receipts.txt` in the program's working directory. The
file keeps the five most recent receipts, newest first, across app restarts.
Use **View last 5 receipts** to select and preview a receipt, then choose
**Print** to open the system printer dialog. Checkout does not automatically
open the printer dialog. If a receipt cannot be saved,
checkout shows an error and keeps the current order so you can retry.
If printing fails or is cancelled, the saved receipt remains available to reprint.
Receipt data is excluded from Git.

## Pricing

Coffee and matcha start at $3.00; tea starts at $2.00. Medium and large sizes add
$0.50 and $1.00. Iced and frozen drinks add $0.50 and $1.00. Oat, almond, and
soy milk add $0.75; whole milk and no milk have no milk upcharge. Extra shots
add $1.00 each, syrup adds $0.70, cold foam adds $1.00,
and whipped cream adds $0.50. Sprinkles are free with all drinks.
Croissants and cinnamon rolls are $2.50; chocolate chip cookies and bagels are
$1.00.

The bagel image is not included yet; the receipt displays a text placeholder for
that item.

## Coffee menu

- Espresso: Concentrated coffee shot.
- Americano: Espresso diluted with hot water.
- Latte: Espresso with steamed milk and light foam.
- Cappuccino: Espresso with equal parts steamed milk and foam.
- Flat White: Espresso with velvety microfoam.
- Macchiato: Espresso “stained” with a small amount of foamed milk.
