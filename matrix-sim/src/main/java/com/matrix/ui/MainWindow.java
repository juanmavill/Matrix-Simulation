package com.matrix.ui;

import com.matrix.engine.BoardFactory;
import com.matrix.engine.GameEngine;
import com.matrix.model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class MainWindow extends JFrame {

    private static final int ROWS   = 12;
    private static final int COLS   = 16;
    private static final double WALLS = 0.15;

    private static final Color BG_DARK  = new Color(0x02, 0x06, 0x02);
    private static final Color BG_HEAD  = new Color(0x00, 0x0D, 0x00);
    private static final Color GREEN    = new Color(0x00, 0xFF, 0x41);
    private static final Color GREEN_DIM= new Color(0x00, 0xAA, 0x33);
    private static final Color BORDER   = new Color(0x00, 0x55, 0x00);

    private GameEngine engine;
    private BlockingQueue<GameEvent> eventQueue;
    private Timer uiPollTimer;

    private GridPanel gridPanel;
    private MatrixRainPanel rainPanel;
    private JLabel statusLabel;
    private JButton startBtn;
    private JSlider speedSlider;
    private JSpinner agentSpinner;
    private JSpinner phoneSpinner;
    private JLayeredPane layeredPane;

    public MainWindow() {
        super("MATRIX SIM");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setBackground(BG_DARK);
        buildUI();
        pack();
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(760, 580));
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_DARK);
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);

        layeredPane = new JLayeredPane();
        layeredPane.setBackground(BG_DARK);
        layeredPane.setOpaque(true);

        rainPanel = new MatrixRainPanel();
        gridPanel = new GridPanel(ROWS, COLS);
        gridPanel.setOpaque(false);

        layeredPane.add(rainPanel, JLayeredPane.DEFAULT_LAYER);
        layeredPane.add(gridPanel, JLayeredPane.PALETTE_LAYER);

        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                Dimension size = layeredPane.getSize();
                rainPanel.setBounds(0, 0, size.width, size.height);
                rainPanel.init(size.width, size.height);
                Dimension gp = gridPanel.getPreferredSize();
                gridPanel.setBounds(
                    (size.width  - gp.width)  / 2,
                    (size.height - gp.height) / 2,
                    gp.width, gp.height
                );
            }
        });

        root.add(layeredPane, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setBackground(BG_HEAD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(8, 14, 8, 14)
        ));

        // Title
        JLabel title = new JLabel("THE MATRIX");
        title.setFont(new Font("Monospaced", Font.BOLD, 20));
        title.setForeground(GREEN);
        header.add(title, BorderLayout.WEST);

        // Right side: controls
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);

        agentSpinner = makeSpinner(3, 1, 6);
        phoneSpinner = makeSpinner(2, 1, 5);

        speedSlider = new JSlider(80, 800, 350);
        speedSlider.setInverted(true);
        speedSlider.setOpaque(false);
        speedSlider.setForeground(GREEN_DIM);
        speedSlider.setPreferredSize(new Dimension(90, 22));
        speedSlider.addChangeListener(e -> { if (engine != null) engine.setTickMs(speedSlider.getValue()); });

        statusLabel = new JLabel("READY");
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
        statusLabel.setForeground(GREEN_DIM);
        statusLabel.setPreferredSize(new Dimension(90, 20));

        startBtn = makeButton("[ START ]");
        startBtn.addActionListener(this::onStartReset);

        controls.add(label("Agentes:"));  controls.add(agentSpinner);
        controls.add(label("Teléfonos:")); controls.add(phoneSpinner);
        controls.add(label("Velocidad:")); controls.add(speedSlider);
        controls.add(Box.createHorizontalStrut(6));
        controls.add(statusLabel);
        controls.add(startBtn);

        header.add(controls, BorderLayout.EAST);

        // Mini legend in center
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        legend.setOpaque(false);
        legend.add(legendDot(GridPanel.NEO_COLOR,   "N  Neo"));
        legend.add(legendDot(GridPanel.AGENT_COLOR, "A  Agente"));
        legend.add(legendDot(GridPanel.PHONE_COLOR, "#  Teléfono"));
        legend.add(legendDot(GridPanel.WALL,        "▪  Muro"));
        header.add(legend, BorderLayout.CENTER);

        return header;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Monospaced", Font.PLAIN, 11));
        l.setForeground(GREEN_DIM);
        return l;
    }

    private JLabel legendDot(Color color, String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Monospaced", Font.BOLD, 11));
        l.setForeground(color);
        return l;
    }

    private JSpinner makeSpinner(int val, int min, int max) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(val, min, max, 1));
        s.setPreferredSize(new Dimension(48, 24));
        s.setBackground(new Color(0x00, 0x14, 0x00));
        if (s.getEditor() instanceof JSpinner.DefaultEditor de) {
            JTextField tf = de.getTextField();
            tf.setBackground(new Color(0x00, 0x14, 0x00));
            tf.setForeground(GREEN);
            tf.setFont(new Font("Monospaced", Font.BOLD, 11));
            tf.setCaretColor(GREEN);
            tf.setBorder(BorderFactory.createLineBorder(BORDER));
        }
        return s;
    }

    private JButton makeButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(getModel().isPressed() ? new Color(0x00,0x44,0x00)
                           : getModel().isRollover() ? new Color(0x00,0x28,0x00)
                           : new Color(0x00,0x14,0x00));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.setColor(GREEN);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 4, 4);
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Monospaced", Font.BOLD, 12));
        btn.setForeground(GREEN);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(100, 28));
        return btn;
    }

    // ── Game lifecycle ──────────────────────────────────────────────────────

    private void onStartReset(ActionEvent e) {
        if (engine != null && engine.getState() == GameState.RUNNING) {
            stopGame();
            startBtn.setText("[ START ]");
            setStatus("PARADO", new Color(0xAA, 0x55, 0x00));
            return;
        }
        startGame();
        startBtn.setText("[  STOP  ]");
    }

    private void startGame() {
        stopGame();

        int numAgents = (int) agentSpinner.getValue();
        int numPhones = (int) phoneSpinner.getValue();

        GameBoard board = new BoardFactory().createBoard(ROWS, COLS, numAgents, numPhones, WALLS);

        eventQueue = new LinkedBlockingQueue<>();
        engine = new GameEngine(board, eventQueue);
        engine.setTickMs(speedSlider.getValue());

        gridPanel.updateBoard(new GameEvent(
                GameEvent.EventType.BOARD_UPDATE,
                board.getGridSnapshot(),
                board.getNeoPosition(),
                board.getAgentPositions(),
                "Simulación iniciada"
        ));

        setStatus("CORRIENDO", GREEN);

        uiPollTimer = new Timer(30, tick -> drainQueue());
        uiPollTimer.start();

        engine.start(numAgents);
    }

    private void drainQueue() {
        GameEvent event;
        while ((event = eventQueue.poll()) != null) {
            gridPanel.updateBoard(event);
            switch (event.type()) {
                case GAME_OVER_NEO_WINS -> {
                    setStatus("NEO GANA", GridPanel.NEO_COLOR);
                    showOverlay("NEO ESCAPÓ", GridPanel.NEO_COLOR);
                    stopPolling();
                    startBtn.setText("[ START ]");
                }
                case GAME_OVER_AGENTS_WIN -> {
                    setStatus("CAPTURADO", GridPanel.AGENT_COLOR);
                    showOverlay("NEO CAPTURADO", GridPanel.AGENT_COLOR);
                    stopPolling();
                    startBtn.setText("[ START ]");
                }
                default -> {}
            }
        }
    }

    private void showOverlay(String message, Color color) {
        JDialog dlg = new JDialog(this, false);
        dlg.setUndecorated(true);
        JLabel lbl = new JLabel(message, SwingConstants.CENTER);
        lbl.setFont(new Font("Monospaced", Font.BOLD, 30));
        lbl.setForeground(color);
        lbl.setOpaque(true);
        lbl.setBackground(new Color(0x00, 0x00, 0x00, 210));
        lbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                new EmptyBorder(18, 36, 18, 36)
        ));
        dlg.add(lbl);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        new Timer(2800, e -> { dlg.dispose(); ((Timer)e.getSource()).stop(); }).start();
    }

    private void stopGame() {
        stopPolling();
        if (engine != null) engine.stop();
    }

    private void stopPolling() {
        if (uiPollTimer != null) uiPollTimer.stop();
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }
}
