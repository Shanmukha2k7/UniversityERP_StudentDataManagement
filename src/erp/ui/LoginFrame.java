package erp.ui;

import erp.data.DataStore;
import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

/** Role specific login screen (one each for Student, Teacher and Management). */
public class LoginFrame extends JFrame {

    private final String role;
    private final JTextField userField = new JTextField(18);
    private final JPasswordField passField = new JPasswordField(18);

    public LoginFrame(String role, String roleTitle, Color color) {
        super("University ERP - " + roleTitle + " Login");
        this.role = role;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(440, 470);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(color);
        header.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        JLabel t = new JLabel(roleTitle + " Login", SwingConstants.CENTER);
        t.setFont(new Font("SansSerif", Font.BOLD, 24));
        t.setForeground(Color.WHITE);
        JLabel s = new JLabel("University ERP System", SwingConstants.CENTER);
        s.setForeground(new Color(230, 230, 240));
        header.add(t);
        header.add(s);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));
        String idLabel = User.STUDENT.equals(role) ? "Student ID" : "Username";
        UIUtil.addRow(form, 0, idLabel, userField);
        UIUtil.addRow(form, 1, "Password", passField);

        JButton login = UIUtil.button("Login", color);
        login.addActionListener(e -> doLogin());
        UIUtil.addFull(form, 2, login);

        JButton back = new JButton("< Back to portals");
        back.addActionListener(e -> {
            dispose();
            new RoleSelectFrame().setVisible(true);
        });
        UIUtil.addFull(form, 3, back);

        JLabel hint = new JLabel(demoHint(), SwingConstants.CENTER);
        hint.setForeground(Color.GRAY);
        hint.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        UIUtil.addFull(form, 4, hint);
        UIUtil.addFiller(form, 5);
        root.add(form, BorderLayout.CENTER);

        setContentPane(root);
        getRootPane().setDefaultButton(login);
    }

    private String demoHint() {
        if (User.STUDENT.equals(role)) return "<html><center>Demo: S101 / pass101 &nbsp; S104 / pass104<br>(S101 - S106, password passXXX)</center></html>";
        if (User.TEACHER.equals(role)) return "<html><center>Demo: teacher / teach123<br>teacher2 / teach456</center></html>";
        return "<html><center>Demo: admin / admin123</center></html>";
    }

    private void doLogin() {
        String u = userField.getText().trim();
        String p = new String(passField.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            UIUtil.error(this, "Please enter username and password.");
            return;
        }
        User user = DataStore.authenticate(u, p, role);
        if (user == null) {
            UIUtil.error(this, "Invalid credentials for this portal.");
            passField.setText("");
            return;
        }
        JFrame next;
        if (User.STUDENT.equals(role)) {
            if (DataStore.student(user.getRefId()) == null) {
                UIUtil.error(this, "Student profile not found for " + user.getRefId());
                return;
            }
            next = new StudentDashboard(user);
        } else if (User.TEACHER.equals(role)) {
            next = new TeacherDashboard(user);
        } else {
            next = new ManagementDashboard(user);
        }
        dispose();
        next.setVisible(true);
    }
}
