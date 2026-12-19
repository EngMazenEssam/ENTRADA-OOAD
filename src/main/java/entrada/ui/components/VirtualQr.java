package entrada.ui.components;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

/** Draws a deterministic QR-style pattern for a ticket reference. */
public class VirtualQr extends Canvas {
    private static final int MODULES = 29;
    private static final int QUIET = 2;

    public VirtualQr(double size, String value) {
        super(size, size);
        String code = value == null || value.isBlank() ? "ENTRADA" : value;
        setAccessibleText("Virtual QR code for ticket " + code);
        draw(code);
    }

    private void draw(String value) {
        double size = Math.min(getWidth(), getHeight());
        GraphicsContext graphics = getGraphicsContext2D();
        graphics.setFill(Color.WHITE);
        graphics.fillRect(0, 0, getWidth(), getHeight());

        int cells = MODULES + QUIET * 2;
        double cell = size / cells;
        Random random = new Random(seedFor(value));
        boolean[][] dark = new boolean[MODULES][MODULES];
        for (int row = 0; row < MODULES; row++) {
            for (int column = 0; column < MODULES; column++) {
                dark[row][column] = random.nextInt(100) < 46;
            }
        }
        markFinder(dark, 0, 0);
        markFinder(dark, MODULES - 7, 0);
        markFinder(dark, 0, MODULES - 7);

        graphics.setFill(Color.rgb(15, 23, 42));
        for (int row = 0; row < MODULES; row++) {
            for (int column = 0; column < MODULES; column++) {
                if (dark[row][column]) {
                    graphics.fillRect((column + QUIET) * cell, (row + QUIET) * cell, cell + 0.5, cell + 0.5);
                }
            }
        }
    }

    private void markFinder(boolean[][] dark, int startColumn, int startRow) {
        for (int row = 0; row < 7; row++) {
            for (int column = 0; column < 7; column++) {
                boolean border = row == 0 || row == 6 || column == 0 || column == 6;
                boolean center = row >= 2 && row <= 4 && column >= 2 && column <= 4;
                dark[startRow + row][startColumn + column] = border || center;
            }
        }
    }

    private long seedFor(String value) {
        long seed = 1125899906842597L;
        for (int index = 0; index < value.length(); index++) {
            seed = 31 * seed + value.charAt(index);
        }
        return seed;
    }
}
