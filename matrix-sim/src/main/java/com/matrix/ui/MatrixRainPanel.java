package com.matrix.ui;

import javax.swing.*;
import java.awt.*;
import java.util.Random;

/**
 * Decorative background panel that renders falling Matrix-style characters.
 * Runs its own animation timer on the EDT.
 */
public class MatrixRainPanel extends JPanel {

    private static final char[] CHARS = "アイウエオカキクケコサシスセソタチツテトナニヌネノ0123456789ABCDEF".toCharArray();
    private static final int COL_W = 14;
    private static final int FONT_SIZE = 12;
    private static final Color DIM  = new Color(0x00, 0x40, 0x00, 60);
    private static final Color BRIGHT = new Color(0x00, 0xFF, 0x41, 120);

    private int[] drops;
    private char[][] chars;
    private final Random rng = new Random();
    private Timer timer;

    public MatrixRainPanel() {
        setBackground(new Color(0x02, 0x06, 0x02));
        setOpaque(true);
    }

    public void init(int width, int height) {
        int numCols = Math.max(1, width / COL_W);
        int numRows = Math.max(1, height / FONT_SIZE + 2);
        drops = new int[numCols];
        chars = new char[numCols][numRows];
        for (int c = 0; c < numCols; c++) {
            drops[c] = rng.nextInt(numRows);
            for (int r = 0; r < numRows; r++) {
                chars[c][r] = CHARS[rng.nextInt(CHARS.length)];
            }
        }
        if (timer != null) timer.stop();
        timer = new Timer(80, e -> {
            for (int c = 0; c < drops.length; c++) {
                if (rng.nextFloat() < 0.02f) {
                    chars[c][drops[c]] = CHARS[rng.nextInt(CHARS.length)];
                }
                drops[c] = (drops[c] + 1) % numRows;
            }
            repaint();
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (drops == null) return;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font("Monospaced", Font.PLAIN, FONT_SIZE));
        int numRows = getHeight() / FONT_SIZE + 2;
        for (int c = 0; c < drops.length && c < chars.length; c++) {
            for (int r = 0; r < numRows && r < chars[c].length; r++) {
                boolean isHead = r == drops[c];
                g2.setColor(isHead ? BRIGHT : DIM);
                g2.drawString(String.valueOf(chars[c][r]), c * COL_W + 2, r * FONT_SIZE + FONT_SIZE);
            }
        }
    }

    public void stopRain() {
        if (timer != null) timer.stop();
    }
}
