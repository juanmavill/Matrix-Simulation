package com.matrix.ui;

import com.matrix.model.CellType;
import com.matrix.model.GameEvent;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Renders the grid. Receives a GameEvent snapshot and repaints.
 * Runs entirely on the EDT — no locking needed here.
 */
public class GridPanel extends JPanel {

    // Matrix palette
    static final Color BG         = new Color(0x05, 0x0A, 0x05);
    static final Color WALL       = new Color(0x1A, 0x2A, 0x1A);
    static final Color EMPTY      = new Color(0x08, 0x12, 0x08);
    static final Color NEO_COLOR  = new Color(0x00, 0xFF, 0x41);
    static final Color AGENT_COLOR= new Color(0xCC, 0x00, 0x00);
    static final Color PHONE_COLOR= new Color(0xFF, 0xD7, 0x00);
    static final Color GRID_LINE  = new Color(0x0F, 0x22, 0x0F);

    private static final int CELL = 44;
    private static final int PAD  = 2;

    private int[][] grid;
    private int rows;
    private int cols;

    public GridPanel(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.grid = new int[rows][cols];
        setBackground(BG);
        setPreferredSize(new Dimension(cols * CELL + 2, rows * CELL + 2));
        setOpaque(true);
    }

    public void updateBoard(GameEvent event) {
        this.grid = event.grid();
        this.rows = grid.length;
        this.cols = grid[0].length;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int offsetX = (getWidth()  - cols * CELL) / 2;
        int offsetY = (getHeight() - rows * CELL) / 2;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = offsetX + c * CELL;
                int y = offsetY + r * CELL;
                CellType type = CellType.values()[grid[r][c]];
                drawCell(g2, x, y, type);
            }
        }
    }

    private void drawCell(Graphics2D g2, int x, int y, CellType type) {
        int inner = CELL - PAD * 2;

        // Background
        g2.setColor(type == CellType.WALL ? WALL : EMPTY);
        g2.fillRect(x, y, CELL, CELL);

        // Grid line
        g2.setColor(GRID_LINE);
        g2.drawRect(x, y, CELL, CELL);

        switch (type) {
            case WALL -> {
                g2.setColor(new Color(0x10, 0x28, 0x10));
                g2.fillRect(x + PAD, y + PAD, inner, inner);
                // Hatching
                g2.setColor(new Color(0x1F, 0x3F, 0x1F));
                g2.setStroke(new BasicStroke(1f));
                for (int i = 0; i < inner; i += 6) {
                    g2.drawLine(x + PAD + i, y + PAD, x + PAD, y + PAD + i);
                    g2.drawLine(x + PAD + inner, y + PAD + i, x + PAD + i, y + PAD + inner);
                }
            }
            case NEO -> drawEntity(g2, x, y, NEO_COLOR, "N");
            case AGENT -> drawEntity(g2, x, y, AGENT_COLOR, "A");
            case PHONE -> drawPhone(g2, x, y);
            default -> { /* empty */ }
        }
    }

    private void drawEntity(Graphics2D g2, int x, int y, Color color, String label) {
        int cx = x + CELL / 2;
        int cy = y + CELL / 2;
        int r  = CELL / 2 - 5;

        // Glow
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
        g2.fillOval(cx - r - 4, cy - r - 4, (r + 4) * 2, (r + 4) * 2);

        // Circle
        g2.setColor(color.darker());
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);

        // Label
        g2.setFont(new Font("Monospaced", Font.BOLD, 15));
        FontMetrics fm = g2.getFontMetrics();
        int lx = cx - fm.stringWidth(label) / 2;
        int ly = cy + fm.getAscent() / 2 - 1;
        g2.setColor(Color.BLACK);
        g2.drawString(label, lx + 1, ly + 1);
        g2.setColor(color.brighter());
        g2.drawString(label, lx, ly);
    }

    private void drawPhone(Graphics2D g2, int x, int y) {
        int cx = x + CELL / 2;
        int cy = y + CELL / 2;
        int pw = 10, ph = 16;

        // Glow
        g2.setColor(new Color(PHONE_COLOR.getRed(), PHONE_COLOR.getGreen(), PHONE_COLOR.getBlue(), 50));
        g2.fillRoundRect(cx - pw - 3, cy - ph - 3, (pw + 3) * 2, (ph + 3) * 2, 8, 8);

        // Phone body
        g2.setColor(PHONE_COLOR.darker());
        g2.fill(new RoundRectangle2D.Float(cx - pw, cy - ph, pw * 2, ph * 2, 4, 4));
        g2.setColor(PHONE_COLOR);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new RoundRectangle2D.Float(cx - pw, cy - ph, pw * 2, ph * 2, 4, 4));

        // Screen
        g2.setColor(new Color(0x00, 0xCC, 0xFF, 180));
        g2.fillRect(cx - pw + 3, cy - ph + 3, pw * 2 - 6, ph * 2 - 9);

        // # symbol
        g2.setFont(new Font("Monospaced", Font.BOLD, 9));
        g2.setColor(PHONE_COLOR.brighter());
        g2.drawString("#", cx - 4, cy + ph - 3);
    }
}
