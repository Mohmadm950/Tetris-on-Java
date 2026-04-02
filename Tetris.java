import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class Tetris extends JFrame {

    private GamePanel gamePanel = new GamePanel();
    private JPanel nextBlockPanel = new JPanel();

    // Spiel-Variablen
    private int[][] board = new int[20][10];
    private int currentX = 3;
    private int currentY = 0;
    private int currentType = 0;
    private int currentRotation = 0;
    private int nextType = 0;           // Für die Vorschau

    private int score = 0;
    private int linesCleared = 0;
    private int level = 1;

    // Labels für Werte
    private JLabel scoreValueLabel;
    private JLabel linesValueLabel;
    private JLabel levelValueLabel;

    // Die 7 Tetrominos
    private final int[][][] shapes = {
            {{0,0,0,0}, {1,1,1,1}, {0,0,0,0}, {0,0,0,0}},   // I - 0
            {{0,0,0,0}, {0,1,1,0}, {0,1,1,0}, {0,0,0,0}},   // O - 1
            {{0,1,0,0}, {1,1,1,0}, {0,0,0,0}, {0,0,0,0}},   // T - 2
            {{0,1,1,0}, {1,1,0,0}, {0,0,0,0}, {0,0,0,0}},   // S - 3
            {{1,1,0,0}, {0,1,1,0}, {0,0,0,0}, {0,0,0,0}},   // Z - 4
            {{1,0,0,0}, {1,1,1,0}, {0,0,0,0}, {0,0,0,0}},   // J - 5
            {{0,0,1,0}, {1,1,1,0}, {0,0,0,0}, {0,0,0,0}}    // L - 6
    };

    private final Color[] colors = {
            Color.CYAN, Color.YELLOW, new Color(128, 0, 128),
            Color.GREEN, Color.RED, Color.BLUE, Color.ORANGE
    };

    private Timer fallTimer;
    private Random rand = new Random();

    public Tetris() {
        setSize(700, 900);
        setTitle("Tetris");
        getContentPane().setBackground(new Color(30, 30, 40));
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(null);

        gamePanel.setBounds(40, 40, 400, 800);
        add(gamePanel);

        nextBlockPanel.setBackground(new Color(50, 0, 50));
        nextBlockPanel.setBounds(465, 550, 200, 200);
        add(nextBlockPanel);

        createSidebarLabels();

        // Erste Blöcke vorbereiten
        nextType = rand.nextInt(shapes.length);
        spawnNewBlock();

        // Timer (Geschwindigkeit wird mit Level etwas schneller)
        fallTimer = new Timer(800, e -> moveDown());
        fallTimer.start();

        addKeyControls();

        setVisible(true);
        gamePanel.requestFocusInWindow();
    }

    // =============== Sidebar Labels ===============
    private void createSidebarLabels() {
        Font titleFont = new Font("Courier New", Font.BOLD, 26);
        Font valueFont = new Font("Courier New", Font.BOLD, 32);

        // SCORE
        addLabel("SCORE", titleFont, new Color(200, 255, 200), 475, 80);
        scoreValueLabel = addValueLabel("0", valueFont, 475, 130);

        // LEVEL
        addLabel("LEVEL", titleFont, new Color(200, 255, 200), 475, 240);
        levelValueLabel = addValueLabel("1", valueFont, 475, 290);

        // LINES
        addLabel("LINES", titleFont, new Color(200, 255, 200), 475, 380);
        linesValueLabel = addValueLabel("0", valueFont, 475, 430);

        // NEXT
        JLabel nextTitle = new JLabel("NEXT BLOCK", JLabel.CENTER);
        nextTitle.setFont(titleFont);
        nextTitle.setForeground(new Color(200, 255, 200));
        nextTitle.setBounds(465, 500, 200, 40);
        add(nextTitle);
    }

    private JLabel addLabel(String text, Font font, Color color, int x, int y) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(font);
        label.setForeground(color);
        label.setBounds(x, y, 180, 50);
        add(label);
        return label;
    }

    private JLabel addValueLabel(String text, Font font, int x, int y) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(font);
        label.setForeground(Color.WHITE);
        label.setBounds(x, y, 180, 50);
        add(label);
        return label;
    }

    // =============== Tastatur Steuerung ===============
    private void addKeyControls() {
        KeyAdapter keyHandler = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                        if (canMove(currentX - 1, currentY, currentRotation)) currentX--;
                        break;
                    case KeyEvent.VK_RIGHT:
                        if (canMove(currentX + 1, currentY, currentRotation)) currentX++;
                        break;
                    case KeyEvent.VK_DOWN:          // Soft Drop
                        if (canMove(currentX, currentY + 1, currentRotation)) {
                            currentY++;
                            score += 1;             // 1 Punkt pro Soft Drop
                        }
                        break;
                    case KeyEvent.VK_UP:
                        int newRot = (currentRotation + 1) % getMaxRotations(currentType);
                        if (canMove(currentX, currentY, newRot)) currentRotation = newRot;
                        break;
                }
                updateUI();
                gamePanel.repaint();
            }
        };

        gamePanel.addKeyListener(keyHandler);
        gamePanel.setFocusable(true);
    }

    private int getMaxRotations(int type) {
        return (type == 1) ? 1 : 4;
    }

    // =============== Neuen Block spawnen ===============
    private void spawnNewBlock() {
        currentType = nextType;
        nextType = rand.nextInt(shapes.length);   // Neuen Next-Block vorbereiten

        currentX = 3;
        currentY = 0;
        currentRotation = 0;

        if (!canMove(currentX, currentY, currentRotation)) {
            fallTimer.stop();
            JOptionPane.showMessageDialog(this, "Game Over!\nScore: " + score, "Tetris", JOptionPane.INFORMATION_MESSAGE);
        }

        updateUI();
        nextBlockPanel.repaint();
    }

    // =============== Automatisches Fallen ===============
    private void moveDown() {
        if (canMove(currentX, currentY + 1, currentRotation)) {
            currentY++;
        } else {
            lockBlock();
            clearLines();
            spawnNewBlock();
        }
        gamePanel.repaint();
    }

    // =============== Kollisionsprüfung ===============
    private boolean canMove(int newX, int newY, int rotation) {
        int[][] shape = getCurrentShape(currentType, rotation);

        for (int i = 0; i < shape.length; i++) {
            for (int j = 0; j < shape[i].length; j++) {
                if (shape[i][j] == 1) {
                    int boardX = newX + j;
                    int boardY = newY + i;

                    if (boardX < 0 || boardX >= 10 || boardY >= 20) return false;
                    if (boardY >= 0 && board[boardY][boardX] != 0) return false;
                }
            }
        }
        return true;
    }

    // =============== Block festsetzen ===============
    private void lockBlock() {
        int[][] shape = getCurrentShape(currentType, currentRotation);

        for (int i = 0; i < shape.length; i++) {
            for (int j = 0; j < shape[i].length; j++) {
                if (shape[i][j] == 1) {
                    int boardX = currentX + j;
                    int boardY = currentY + i;
                    if (boardY >= 0) board[boardY][boardX] = currentType + 1;
                }
            }
        }
    }

    // =============== Linien löschen + Punkte ===============
    private void clearLines() {
        int linesThisTurn = 0;

        for (int row = 19; row >= 0; row--) {
            boolean full = true;
            for (int col = 0; col < 10; col++) {
                if (board[row][col] == 0) {
                    full = false;
                    break;
                }
            }

            if (full) {
                linesThisTurn++;
                // Alle Reihen darüber nach unten verschieben
                for (int r = row; r > 0; r--) {
                    System.arraycopy(board[r - 1], 0, board[r], 0, 10);
                }
                // Oberste Reihe leeren
                for (int col = 0; col < 10; col++) board[0][col] = 0;
                row++; // Nochmal dieselbe Reihe prüfen
            }
        }

        if (linesThisTurn > 0) {
            // Punkte berechnen
            int[] points = {0, 100, 300, 500, 800};
            score += points[linesThisTurn] * level;
            linesCleared += linesThisTurn;

            // Level erhöhen alle 10 Linien
            level = 1 + (linesCleared / 10);

            // Timer etwas schneller machen
            fallTimer.setDelay(Math.max(100, 800 - (level - 1) * 70));

            updateUI();
        }
    }

    private void updateUI() {
        scoreValueLabel.setText(String.valueOf(score));
        linesValueLabel.setText(String.valueOf(linesCleared));
        levelValueLabel.setText(String.valueOf(level));
    }

    // =============== Form mit Rotation holen ===============
    private int[][] getCurrentShape(int type, int rotation) {
        int[][] shape = shapes[type];
        for (int r = 0; r < rotation; r++) {
            shape = rotate90(shape);
        }
        return shape;
    }

    private int[][] rotate90(int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int[][] newMatrix = new int[cols][rows];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                newMatrix[j][rows - 1 - i] = matrix[i][j];
            }
        }
        return newMatrix;
    }

    // =============== GamePanel (Zeichnen) ===============
    private class GamePanel extends JPanel {
        public GamePanel() {
            setBackground(new Color(15, 15, 25));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            int bs = 40;   // Block Size

            // Feststehende Blöcke
            for (int row = 0; row < 20; row++) {
                for (int col = 0; col < 10; col++) {
                    if (board[row][col] != 0) {
                        g2d.setColor(colors[board[row][col] - 1]);
                        g2d.fillRect(col * bs, row * bs, bs, bs);
                        g2d.setColor(Color.DARK_GRAY);
                        g2d.drawRect(col * bs, row * bs, bs, bs);
                    }
                }
            }

            // Fallender Block
            int[][] shape = getCurrentShape(currentType, currentRotation);
            g2d.setColor(colors[currentType]);

            for (int i = 0; i < shape.length; i++) {
                for (int j = 0; j < shape[i].length; j++) {
                    if (shape[i][j] == 1) {
                        int x = (currentX + j) * bs;
                        int y = (currentY + i) * bs;
                        g2d.fillRect(x, y, bs, bs);
                        g2d.setColor(Color.DARK_GRAY);
                        g2d.drawRect(x, y, bs, bs);
                        g2d.setColor(colors[currentType]);
                    }
                }
            }
        }
    }

    // =============== Next Block Vorschau ===============
    {
        nextBlockPanel.setLayout(null);
        nextBlockPanel.add(new NextPanel());
    }

    private class NextPanel extends JPanel {
        public NextPanel() {
            setBounds(20, 30, 160, 160);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            int bs = 35;

            int[][] shape = shapes[nextType];
            g2d.setColor(colors[nextType]);

            // Zentrieren der Vorschau
            int offsetX = (nextType == 0) ? 0 : 20;   // I-Block etwas anpassen

            for (int i = 0; i < shape.length; i++) {
                for (int j = 0; j < shape[i].length; j++) {
                    if (shape[i][j] == 1) {
                        g2d.fillRect(offsetX + j * bs, i * bs, bs, bs);
                        g2d.setColor(Color.DARK_GRAY);
                        g2d.drawRect(offsetX + j * bs, i * bs, bs, bs);
                        g2d.setColor(colors[nextType]);
                    }
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Tetris());
    }
}