package com.matrix.ui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;

/**
 * Scrolling log of game events. Styled to look like a terminal.
 */
public class LogPanel extends JPanel {

    private final JTextPane pane;
    private final SimpleAttributeSet baseStyle;
    private final SimpleAttributeSet eventStyle;
    private int lineCount = 0;
    private static final int MAX_LINES = 120;

    public LogPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(0x03, 0x08, 0x03));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x00, 0x55, 0x00)));

        pane = new JTextPane();
        pane.setEditable(false);
        pane.setBackground(new Color(0x03, 0x08, 0x03));
        pane.setForeground(new Color(0x00, 0xCC, 0x33));
        pane.setFont(new Font("Monospaced", Font.PLAIN, 11));
        pane.setCaretColor(new Color(0x00, 0xFF, 0x41));

        baseStyle = new SimpleAttributeSet();
        StyleConstants.setForeground(baseStyle, new Color(0x00, 0xAA, 0x22));
        StyleConstants.setFontFamily(baseStyle, "Monospaced");
        StyleConstants.setFontSize(baseStyle, 11);

        eventStyle = new SimpleAttributeSet(baseStyle);
        StyleConstants.setForeground(eventStyle, new Color(0x00, 0xFF, 0x66));
        StyleConstants.setBold(eventStyle, true);

        JScrollPane scroll = new JScrollPane(pane,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(new Color(0x03, 0x08, 0x03));
        scroll.getVerticalScrollBar().setBackground(new Color(0x05, 0x10, 0x05));
        add(scroll, BorderLayout.CENTER);

        setPreferredSize(new Dimension(0, 110));
    }

    public void log(String message) {
        SwingUtilities.invokeLater(() -> {
            try {
                if (lineCount >= MAX_LINES) {
                    Document doc = pane.getDocument();
                    String text = doc.getText(0, doc.getLength());
                    int firstNewline = text.indexOf('\n');
                    if (firstNewline >= 0) {
                        doc.remove(0, firstNewline + 1);
                        lineCount--;
                    }
                }
                StyledDocument doc = pane.getStyledDocument();
                String line = "> " + message + "\n";
                doc.insertString(doc.getLength(), line, baseStyle);
                lineCount++;
                pane.setCaretPosition(doc.getLength());
            } catch (BadLocationException ignored) {}
        });
    }

    public void logEvent(String message) {
        SwingUtilities.invokeLater(() -> {
            try {
                StyledDocument doc = pane.getStyledDocument();
                String line = "★ " + message + "\n";
                doc.insertString(doc.getLength(), line, eventStyle);
                lineCount++;
                pane.setCaretPosition(doc.getLength());
            } catch (BadLocationException ignored) {}
        });
    }
}
