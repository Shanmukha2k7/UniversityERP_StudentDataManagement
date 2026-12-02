package erp.ui;

import erp.data.DataStore;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Shared look-and-feel helpers for all screens. */
public final class UIUtil {

    public static final Color PRIMARY = new Color(25, 55, 109);
    public static final Color ACCENT = new Color(0, 137, 123);
    public static final Color BG = new Color(242, 245, 250);
    public static final Color DANGER = new Color(198, 40, 40);
    public static final Color SUCCESS = new Color(46, 125, 50);
    public static final Color WARN = new Color(239, 108, 0);
    public static final Color STUDENT_COLOR = new Color(21, 101, 192);
    public static final Color TEACHER_COLOR = new Color(0, 121, 107);
    public static final Color MGMT_COLOR = new Color(106, 27, 154);

    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 22);
    public static final Font H2 = new Font("SansSerif", Font.BOLD, 15);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = new Font("SansSerif", Font.BOLD, 13);

    private static final Set<String> BAD = new HashSet<>(Arrays.asList("At Risk", "Shortage", "Pending", "Fail", "F", "Due"));
    private static final Set<String> GOOD = new HashSet<>(Arrays.asList("Excellent", "Good", "Paid", "Pass", "Eligible", "O", "A+"));
    private static final Set<String> WARNING = new HashSet<>(Arrays.asList("Average", "Condonation", "Partial", "No Data"));

    private UIUtil() {}

    /** Read-only table model whose numeric columns sort numerically. */
    public static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }

            @Override
            public Class<?> getColumnClass(int c) {
                Class<?> type = null;
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, c);
                    if (v == null) continue;
                    Class<?> k = v.getClass();
                    if (k != Integer.class && k != Double.class) return Object.class;
                    if (type == null) type = k;
                    else if (type != k) return Object.class;
                }
                return type == null ? Object.class : type;
            }
        };
    }

    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(26);
        t.setFont(BODY);
        t.getTableHeader().setFont(BOLD);
        t.getTableHeader().setReorderingAllowed(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        return t;
    }

    public static void statusColumn(JTable t, int... cols) {
        for (int c : cols) t.getColumnModel().getColumn(c).setCellRenderer(new StatusRenderer());
    }

    public static JScrollPane scroll(JComponent c, String title) {
        JScrollPane sp = new JScrollPane(c);
        if (title != null) sp.setBorder(titled(title));
        return sp;
    }

    public static TitledBorder titled(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(200, 205, 215)), title);
        b.setTitleFont(H2);
        b.setTitleColor(PRIMARY);
        return b;
    }

    public static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(BOLD);
        return b;
    }

    public static JPanel page() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        return p;
    }

    public static JPanel formPanel(String title) {
        JPanel p = new JPanel(new java.awt.GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(titled(title), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        return p;
    }

    public static void addRow(JPanel p, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 4, 6, 10);
        JLabel l = new JLabel(label);
        l.setFont(BOLD);
        p.add(l, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        p.add(field, c);
    }

    public static void addFull(JPanel p, int row, JComponent comp) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 4, 6, 4);
        p.add(comp, c);
    }

    public static void addFiller(JPanel p, int row) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.weighty = 1;
        p.add(Box.createGlue(), c);
    }

    public static String money(double v) { return String.format("Rs. %,.2f", v); }

    public static String pct(double v) { return v < 0 ? "-" : String.format("%.1f%%", v); }

    public static String num(double v) { return v < 0 ? "-" : String.format("%.2f", v); }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "University ERP", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "University ERP", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Please confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Writes one or more tables as a plain text report into data/reports. */
    public static void exportReport(Component parent, String prefix, String title, String extra,
                                    String[] sections, DefaultTableModel[] models) {
        List<String> lines = new ArrayList<>();
        lines.add("UNIVERSITY ERP - " + title.toUpperCase());
        lines.add("Generated on: " + new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date()));
        if (extra != null) lines.add(extra);
        for (int i = 0; i < models.length; i++) {
            lines.add("");
            lines.add("== " + sections[i] + " ==");
            lines.addAll(formatTable(models[i]));
        }
        try {
            Files.createDirectories(DataStore.REPORTS);
            Path f = DataStore.REPORTS.resolve(prefix + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".txt");
            Files.write(f, lines, StandardCharsets.UTF_8);
            info(parent, "Report exported to:\n" + f.toAbsolutePath());
        } catch (IOException ex) {
            error(parent, "Export failed: " + ex.getMessage());
        }
    }

    private static List<String> formatTable(DefaultTableModel m) {
        int cols = m.getColumnCount();
        int[] w = new int[cols];
        for (int c = 0; c < cols; c++) {
            w[c] = m.getColumnName(c).length();
            for (int r = 0; r < m.getRowCount(); r++) w[c] = Math.max(w[c], String.valueOf(m.getValueAt(r, c)).length());
        }
        List<String> out = new ArrayList<>();
        StringBuilder sep = new StringBuilder("+");
        for (int c = 0; c < cols; c++) sep.append(repeat('-', w[c] + 2)).append('+');
        out.add(sep.toString());
        StringBuilder h = new StringBuilder("|");
        for (int c = 0; c < cols; c++) h.append(' ').append(pad(m.getColumnName(c), w[c])).append(" |");
        out.add(h.toString());
        out.add(sep.toString());
        for (int r = 0; r < m.getRowCount(); r++) {
            StringBuilder row = new StringBuilder("|");
            for (int c = 0; c < cols; c++) row.append(' ').append(pad(String.valueOf(m.getValueAt(r, c)), w[c])).append(" |");
            out.add(row.toString());
        }
        out.add(sep.toString());
        return out;
    }

    private static String repeat(char ch, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(ch);
        return sb.toString();
    }

    private static String pad(String s, int w) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < w) sb.append(' ');
        return sb.toString();
    }

    /** Coloured dashboard tile showing a title and a value. */
    public static class StatCard extends JPanel {
        private final JLabel value = new JLabel("-");

        public StatCard(String title, Color color) {
            super(new BorderLayout(4, 4));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 6, 0, 0, color),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)));
            JLabel t = new JLabel(title);
            t.setFont(BOLD);
            t.setForeground(Color.DARK_GRAY);
            value.setFont(new Font("SansSerif", Font.BOLD, 22));
            value.setForeground(color);
            add(t, BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);
        }

        public StatCard(String title, String val, Color color) {
            this(title, color);
            setValue(val);
        }

        public void setValue(String v) { value.setText(v); }

        public void setValueColor(Color c) { value.setForeground(c); }
    }

    /** Colours status words (Pass/Fail, Paid/Pending, ...) in tables. */
    public static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            Component comp = super.getTableCellRendererComponent(t, v, sel, focus, r, c);
            String s = String.valueOf(v);
            setFont(BOLD);
            if (!sel) {
                if (BAD.contains(s)) setForeground(DANGER);
                else if (GOOD.contains(s)) setForeground(SUCCESS);
                else if (WARNING.contains(s)) setForeground(WARN);
                else setForeground(t.getForeground());
            }
            return comp;
        }
    }
}
