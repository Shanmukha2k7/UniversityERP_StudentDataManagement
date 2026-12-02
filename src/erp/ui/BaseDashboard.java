package erp.ui;

import erp.data.DataStore;
import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.Map;

/** Common window frame for the three dashboards: header, tabs, logout, status bar. */
public abstract class BaseDashboard extends JFrame {

    protected final User user;
    protected final JTabbedPane tabs = new JTabbedPane();
    private final Map<Component, Runnable> refreshers = new HashMap<>();

    protected BaseDashboard(User user, String roleTitle, Color color) {
        super("University ERP - " + roleTitle + " Portal");
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(color);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        JLabel title = new JLabel("University ERP  |  " + roleTitle + " Portal");
        title.setFont(UIUtil.TITLE);
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        JLabel welcome = new JLabel("Welcome, " + user.getDisplayName());
        welcome.setForeground(Color.WHITE);
        welcome.setFont(UIUtil.BOLD);
        JButton pwd = UIUtil.button("Change Password", new Color(69, 90, 100));
        pwd.addActionListener(e -> changePassword());
        JButton logout = UIUtil.button("Logout", UIUtil.DANGER);
        logout.addActionListener(e -> {
            if (UIUtil.confirm(this, "Do you want to logout?")) {
                dispose();
                new RoleSelectFrame().setVisible(true);
            }
        });
        right.add(welcome);
        right.add(pwd);
        right.add(logout);
        header.add(right, BorderLayout.EAST);

        tabs.setFont(UIUtil.H2);
        tabs.addChangeListener(e -> {
            Runnable r = refreshers.get(tabs.getSelectedComponent());
            if (r != null) r.run();
        });

        JLabel status = new JLabel("  Data folder: " + DataStore.DIR.toAbsolutePath());
        status.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        status.setForeground(Color.GRAY);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(tabs, BorderLayout.CENTER);
        getContentPane().add(status, BorderLayout.SOUTH);
    }

    /** Adds a tab; the optional refresher runs every time the tab is selected. */
    protected void addTab(String title, JComponent comp, Runnable refresher) {
        if (refresher != null) refreshers.put(comp, refresher);
        tabs.addTab(title, comp);
    }

    private void changePassword() {
        JPasswordField cur = new JPasswordField();
        JPasswordField np = new JPasswordField();
        JPasswordField cp = new JPasswordField();
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.add(new JLabel("Current password"));
        p.add(cur);
        p.add(new JLabel("New password"));
        p.add(np);
        p.add(new JLabel("Confirm new password"));
        p.add(cp);
        if (JOptionPane.showConfirmDialog(this, p, "Change Password", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        if (!new String(cur.getPassword()).equals(user.getPassword())) {
            UIUtil.error(this, "Current password is incorrect.");
            return;
        }
        String n = new String(np.getPassword());
        if (!n.equals(new String(cp.getPassword()))) {
            UIUtil.error(this, "New passwords do not match.");
            return;
        }
        try {
            DataStore.changePassword(user.getUsername(), n);
            UIUtil.info(this, "Password changed successfully.");
        } catch (IllegalArgumentException ex) {
            UIUtil.error(this, ex.getMessage());
        }
    }
}
