import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.Random;

public class JodRoyaleMultiplayer extends JFrame {

    // ================== UI ==================
    private CardLayout cardLayout = new CardLayout();
    private JPanel cards = new JPanel(cardLayout);

    private JTextArea logArea = new JTextArea();
    private JTextArea chatArea = new JTextArea();
    private JTextField chatInput = new JTextField();

    private JLabel p1Label = new JLabel();
    private JLabel p2Label = new JLabel();
    private JLabel enemyLabel = new JLabel();

    private JButton attackBtn = new JButton("Attack");
    private JButton healBtn = new JButton("Heal");

    // ================== GAME STATE ==================
    private int playerHP = 150;   // YOU
    private int enemyHP = 200;    // OPPONENT
    private boolean isHost;

    // ================== NETWORK ==================
    private ServerSocket serverSocket;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    private static final int TCP_PORT = 5000;
    private static final String MULTICAST_GROUP = "230.0.0.1";
    private static final int MULTICAST_PORT = 4446;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JodRoyaleMultiplayer().setVisible(true));
    }

    public JodRoyaleMultiplayer() {
        setTitle("JodRoyale Multiplayer");
        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        cards.add(createSelectScreen(), "SELECT");
        cards.add(createBattleScreen(), "BATTLE");

        add(cards);
        cardLayout.show(cards, "SELECT");
    }

    // ================== SCREENS ==================

    private JPanel createSelectScreen() {
        JPanel p = themedPanel();
        p.setLayout(new GridBagLayout());

        JButton host = themedButton("Host Game");
        JButton join = themedButton("Join Game");

        host.addActionListener(e -> {
            isHost = true;
            startServer();
            startMulticast();
            cardLayout.show(cards, "BATTLE");
        });

        join.addActionListener(e -> {
            isHost = false;
            connectClient();
            cardLayout.show(cards, "BATTLE");
        });

        JPanel box = new JPanel(new GridLayout(2,1,10,10));
        box.setOpaque(false);
        box.add(host);
        box.add(join);

        p.add(box);
        return p;
    }

    private JPanel createBattleScreen() {
        JPanel root = themedPanel();
        root.setLayout(new BorderLayout(15,15));
        root.setBorder(new EmptyBorder(15,15,15,15));

        p1Label.setForeground(Color.WHITE);
        p2Label.setForeground(Color.WHITE);
        enemyLabel.setForeground(Color.PINK);

        JPanel top = new JPanel(new GridLayout(1,3));
        top.setOpaque(false);
        top.add(p1Label);
        top.add(enemyLabel);
        top.add(p2Label);

        logArea.setEditable(false);
        chatArea.setEditable(false);

        JPanel center = new JPanel(new GridLayout(1,2,10,10));
        center.setOpaque(false);
        center.add(new JScrollPane(logArea));
        center.add(new JScrollPane(chatArea));

        chatInput.addActionListener(e -> sendChat());

        attackBtn.addActionListener(e -> attack());
        healBtn.addActionListener(e -> heal());

        JPanel bottom = new JPanel(new BorderLayout(10,10));
        bottom.setOpaque(false);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.add(attackBtn);
        actions.add(healBtn);

        bottom.add(chatInput, BorderLayout.CENTER);
        bottom.add(actions, BorderLayout.EAST);

        root.add(top, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        refreshUI();
        return root;
    }

    // ================== GAME LOGIC ==================

    private void attack() {
        if (isHost) {
            applyServerLogic("ATTACK_P1");
        } else {
            send("ATTACK_P2");
        }
    }

    private void heal() {
        if (isHost) {
            applyServerLogic("HEAL_P1");
        } else {
            send("HEAL_P2");
        }
    }

    private void applyServerLogic(String action) {
        int dmg = new Random().nextInt(20) + 10;

        switch (action) {

            case "ATTACK_P1":
                enemyHP -= dmg;
                log("You attacked enemy for " + dmg);
                break;

            case "ATTACK_P2":
                playerHP -= dmg;
                log("Enemy attacked you for " + dmg);
                break;

            case "HEAL_P1":
                playerHP = Math.min(150, playerHP + 20);
                log("You healed 20 HP");
                break;

            case "HEAL_P2":
                enemyHP = Math.min(200, enemyHP + 20);
                log("Enemy healed 20 HP");
                break;
        }

        broadcastState();
    }

    private void refreshUI() {
        p1Label.setText("Your HP: " + enemyHP);
        p2Label.setText("Ally HP: " + playerHP);
        enemyLabel.setText("Enemy HP: " + enemyHP);
    }

    private void log(String s) {
        logArea.append(s + "\n");
    }

    // ================== CHAT ==================

    private void sendChat() {
        String msg = chatInput.getText();
        if (!msg.isEmpty()) {
            chatArea.append("You: " + msg + "\n");
            send("CHAT:" + msg);
            chatInput.setText("");
        }
    }

    // ================== NETWORK ==================

    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(TCP_PORT);
                socket = serverSocket.accept();
                setupStreams();
                listen();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void connectClient() {
        new Thread(() -> {
            try {
                socket = new Socket("localhost", TCP_PORT);
                setupStreams();
                listen();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void setupStreams() throws Exception {
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
    }

    private void listen() {
        try {
            while (true) {
                String msg = (String) in.readObject();

                if (isHost) {
                    applyServerLogic(msg);
                } else {
                    handleClient(msg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleClient(String msg) {

        if (msg.startsWith("STATE")) {
            String[] p = msg.split(":");
            playerHP = Integer.parseInt(p[1]);
            enemyHP = Integer.parseInt(p[2]);
            refreshUI();
        }

        if (msg.startsWith("CHAT:")) {
            chatArea.append("Ally: " + msg.substring(5) + "\n");
        }
    }

    private void broadcastState() {
        send("STATE:" + playerHP + ":" + enemyHP);
    }

    private void send(String msg) {
        try {
            out.writeObject(msg);
            out.flush();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startMulticast() {
        new Thread(() -> {
            try {
                MulticastSocket ms = new MulticastSocket();
                InetAddress g = InetAddress.getByName(MULTICAST_GROUP);
                byte[] d = "JODROYALE_HOST".getBytes();
                ms.send(new DatagramPacket(d, d.length, g, MULTICAST_PORT));
                ms.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // ================== THEME ==================

    private JPanel themedPanel() {
        return new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(18, 0, 24),
                        0, getHeight(), new Color(59, 10, 69)
                ));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
    }

    private JButton themedButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(199,125,255));
        b.setForeground(Color.BLACK);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        return b;
    }
}
