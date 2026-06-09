package com.matrix;

import com.matrix.ui.MainWindow;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Use system look and feel, then override with our own dark theme
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Dark defaults for any components we missed
        UIManager.put("Panel.background", new java.awt.Color(0x02, 0x06, 0x02));
        UIManager.put("ScrollBar.background", new java.awt.Color(0x05, 0x10, 0x05));
        UIManager.put("ScrollBar.thumb", new java.awt.Color(0x00, 0x55, 0x00));
        UIManager.put("ScrollBar.track", new java.awt.Color(0x02, 0x08, 0x02));

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            window.setVisible(true);
        });
    }
}
