package erp.ui;

import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.io.File;

/** Landing screen: choose one of the three login portals. */
public class RoleSelectFrame extends JFrame {

    public RoleSelectFrame() {
        super("University ERP");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 560);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIUtil.BG);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(UIUtil.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(22, 10, 22, 10));
        JLabel title = new JLabel("University ERP System", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Select your portal to sign in", SwingConstants.CENTER);
        sub.setFont(UIUtil.H2);
        sub.setForeground(new Color(200, 215, 240));
        header.add(title);
        header.add(sub);
        root.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 25, 0));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(28, 35, 22, 35));
        cards.add(roleCard("Student", "View semester & mid marks, attendance and fee dues",
                User.STUDENT, UIUtil.STUDENT_COLOR, "images/student_portal.png"));
        cards.add(roleCard("Teacher", "Enter marks & attendance, generate class summaries",
                User.TEACHER, UIUtil.TEACHER_COLOR, "images/teacher_portal.png"));
        cards.add(roleCard("Management", "Track student progress, fee collection and dues",
                User.MANAGEMENT, UIUtil.MGMT_COLOR, "images/management_portal.png"));
        root.add(cards, BorderLayout.CENTER);

        JLabel footer = new JLabel("Pure Java  |  Swing UI  |  File based storage", SwingConstants.CENTER);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        footer.setForeground(Color.GRAY);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel roleCard(String title, String desc, String role, Color color, String imagePath) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(6, 1, 1, 1, color),
                BorderFactory.createEmptyBorder(18, 15, 18, 15)));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(title.substring(0, 1), SwingConstants.CENTER);
        icon.setFont(new Font("SansSerif", Font.BOLD, 34));
        icon.setForeground(color);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = new JLabel(title + " Portal", SwingConstants.CENTER);
        t.setFont(new Font("SansSerif", Font.BOLD, 18));
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        top.add(icon);
        top.add(Box.createVerticalStrut(4));
        top.add(t);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        JLabel imgLabel = new JLabel("", SwingConstants.CENTER);
        File imgFile = new File(imagePath);
        if (imgFile.exists()) {
            Image scaled = new ImageIcon(imgFile.getAbsolutePath()).getImage()
                    .getScaledInstance(210, 210, Image.SCALE_SMOOTH);
            imgLabel.setIcon(new ImageIcon(scaled));
        }
        JLabel d = new JLabel("<html><div style='text-align:center;'>" + desc + "</div></html>", SwingConstants.CENTER);
        d.setForeground(Color.DARK_GRAY);
        center.add(imgLabel, BorderLayout.CENTER);
        center.add(d, BorderLayout.SOUTH);

        JButton b = UIUtil.button(title + " Login", color);
        b.addActionListener(e -> {
            dispose();
            new LoginFrame(role, title, color).setVisible(true);
        });

        p.add(top, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }
}
