package erp.ui;

import erp.data.Analytics;
import erp.data.DataStore;
import erp.model.FeeRecord;
import erp.model.MarkRecord;
import erp.model.Student;
import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Management portal: institution overview, student progress tracking, fee dues and student administration. */
public class ManagementDashboard extends BaseDashboard {

    public ManagementDashboard(User user) {
        super(user, "Management", UIUtil.MGMT_COLOR);
        Runnable[] r = new Runnable[4];
        JPanel overview = buildOverview(r, 0);
        JPanel progress = buildProgress(r, 1);
        JPanel fees = buildFees(r, 2);
        JPanel manage = buildManage(r, 3);
        addTab("Dashboard", overview, r[0]);
        addTab("Student Progress", progress, r[1]);
        addTab("Fee Dues", fees, r[2]);
        addTab("Manage Students", manage, r[3]);
    }

    // ------------------------------------------------------------------ overview

    private JPanel buildOverview(Runnable[] out, int idx) {
        JPanel p = UIUtil.page();
        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
        cards.setOpaque(false);
        UIUtil.StatCard cStudents = new UIUtil.StatCard("Total Students", UIUtil.PRIMARY);
        UIUtil.StatCard cCgpa = new UIUtil.StatCard("Average CGPA", UIUtil.ACCENT);
        UIUtil.StatCard cRisk = new UIUtil.StatCard("Students At Risk", UIUtil.DANGER);
        UIUtil.StatCard cCollected = new UIUtil.StatCard("Fees Collected", UIUtil.SUCCESS);
        UIUtil.StatCard cDue = new UIUtil.StatCard("Outstanding Dues", UIUtil.DANGER);
        UIUtil.StatCard cDefaulters = new UIUtil.StatCard("Students With Dues", UIUtil.WARN);
        cards.add(cStudents);
        cards.add(cCgpa);
        cards.add(cRisk);
        cards.add(cCollected);
        cards.add(cDue);
        cards.add(cDefaulters);
        p.add(cards, BorderLayout.NORTH);

        DefaultTableModel dm = UIUtil.model("Department", "Students", "Avg CGPA", "Avg Attendance %",
                "Fees Collected (Rs.)", "Outstanding (Rs.)", "At Risk");
        DefaultTableModel am = UIUtil.model("ID", "Name", "Dept", "Sem", "Concerns");
        JTable dt = UIUtil.table(dm);
        JTable at = UIUtil.table(am);
        at.getColumnModel().getColumn(4).setPreferredWidth(450);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                UIUtil.scroll(dt, "Department-wise Overview"), UIUtil.scroll(at, "Students Needing Attention"));
        split.setResizeWeight(0.45);
        split.setBorder(BorderFactory.createEmptyBorder());
        p.add(split, BorderLayout.CENTER);

        Runnable load = () -> {
            dm.setRowCount(0);
            am.setRowCount(0);
            List<Student> all = DataStore.students();
            double cgSum = 0, collected = 0, due = 0;
            int cgN = 0, risk = 0, defaulters = 0;
            Map<String, double[]> dept = new TreeMap<>(); // n, cgSum, cgN, attSum, attN, collected, due, risk
            for (Student s : all) {
                String id = s.getId();
                double cg = Analytics.cgpa(id), att = Analytics.attendancePercent(id);
                double paid = Analytics.totalPaid(id), d = Analytics.totalDue(id);
                boolean atRisk = "At Risk".equals(Analytics.status(id));
                if (cg >= 0) { cgSum += cg; cgN++; }
                collected += paid;
                due += d;
                if (d > 0) defaulters++;
                if (atRisk) risk++;
                double[] v = dept.computeIfAbsent(s.getDepartment(), k -> new double[8]);
                v[0]++;
                if (cg >= 0) { v[1] += cg; v[2]++; }
                if (att >= 0) { v[3] += att; v[4]++; }
                v[5] += paid;
                v[6] += d;
                if (atRisk) v[7]++;
                List<String> concerns = Analytics.concerns(id);
                if (!concerns.isEmpty())
                    am.addRow(new Object[]{id, s.getName(), s.getDepartment(), s.getSemester(), String.join(";  ", concerns)});
            }
            for (Map.Entry<String, double[]> e : dept.entrySet()) {
                double[] v = e.getValue();
                dm.addRow(new Object[]{e.getKey(), (int) v[0], Analytics.r2(v[2] == 0 ? -1 : v[1] / v[2]),
                        Analytics.r2(v[4] == 0 ? -1 : v[3] / v[4]), v[5], v[6], (int) v[7]});
            }
            cStudents.setValue(String.valueOf(all.size()));
            cCgpa.setValue(cgN == 0 ? "-" : UIUtil.num(cgSum / cgN));
            cRisk.setValue(String.valueOf(risk));
            cCollected.setValue(UIUtil.money(collected));
            cDue.setValue(UIUtil.money(due));
            cDefaulters.setValue(String.valueOf(defaulters));
        };
        load.run();
        out[idx] = load;
        return p;
    }

    // ------------------------------------------------------------------ progress

    private JPanel buildProgress(Runnable[] out, int idx) {
        JPanel p = UIUtil.page();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        JTextField search = new JTextField(20);
        JButton details = UIUtil.button("View Detailed Progress", UIUtil.MGMT_COLOR);
        JButton export = UIUtil.button("Export Progress Report", UIUtil.PRIMARY);
        top.add(new JLabel("Search (ID / Name / Dept):"));
        top.add(search);
        top.add(details);
        top.add(export);
        p.add(top, BorderLayout.NORTH);

        DefaultTableModel m = UIUtil.model("ID", "Name", "Dept", "Sem", "CGPA", "Overall %", "Attendance %",
                "Backlogs", "Fee Due (Rs.)", "Status");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 9);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(m);
        t.setRowSorter(sorter);
        p.add(UIUtil.scroll(t, "Student Progress Tracker (double-click a row for details)"), BorderLayout.CENTER);

        search.getDocument().addDocumentListener(new DocumentListener() {
            private void apply() {
                String q = search.getText().trim();
                RowFilter<DefaultTableModel, Integer> rf = q.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + Pattern.quote(q), 0, 1, 2);
                sorter.setRowFilter(rf);
            }
            public void insertUpdate(DocumentEvent e) { apply(); }
            public void removeUpdate(DocumentEvent e) { apply(); }
            public void changedUpdate(DocumentEvent e) { apply(); }
        });

        Runnable load = () -> {
            m.setRowCount(0);
            for (Student s : DataStore.students()) {
                String id = s.getId();
                m.addRow(new Object[]{id, s.getName(), s.getDepartment(), s.getSemester(),
                        Analytics.r2(Analytics.cgpa(id)), Analytics.r2(Analytics.overallPercent(id)),
                        Analytics.r2(Analytics.attendancePercent(id)), Analytics.backlogs(id),
                        Analytics.totalDue(id), Analytics.status(id)});
            }
        };
        Runnable showDetails = () -> {
            if (t.getSelectedRow() < 0) { UIUtil.error(this, "Select a student first."); return; }
            String id = (String) m.getValueAt(t.convertRowIndexToModel(t.getSelectedRow()), 0);
            showStudentDetails(DataStore.student(id));
        };
        details.addActionListener(e -> showDetails.run());
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) showDetails.run();
            }
        });
        export.addActionListener(e -> UIUtil.exportReport(this, "progress_report", "Student Progress Report",
                "Prepared by: " + user.getDisplayName(), new String[]{"All Students"}, new DefaultTableModel[]{m}));
        load.run();
        out[idx] = load;
        return p;
    }

    private void showStudentDetails(Student s) {
        if (s == null) return;
        String id = s.getId();
        JDialog d = new JDialog(this, "Progress - " + s.getId() + " " + s.getName(), true);
        d.setSize(900, 600);
        d.setLocationRelativeTo(this);
        JPanel p = UIUtil.page();

        JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
        cards.setOpaque(false);
        cards.add(new UIUtil.StatCard("CGPA", UIUtil.num(Analytics.cgpa(id)), UIUtil.ACCENT));
        cards.add(new UIUtil.StatCard("Attendance", UIUtil.pct(Analytics.attendancePercent(id)), UIUtil.PRIMARY));
        cards.add(new UIUtil.StatCard("Fee Due", UIUtil.money(Analytics.totalDue(id)), UIUtil.DANGER));
        cards.add(new UIUtil.StatCard("Status", Analytics.status(id), UIUtil.MGMT_COLOR));
        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        JLabel info = new JLabel(s.getName() + "  |  " + s.getDepartment() + "  |  Semester " + s.getSemester()
                + "  |  " + s.getEmail() + "  |  " + s.getPhone());
        info.setFont(UIUtil.H2);
        north.add(info, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        DefaultTableModel sem = UIUtil.model("Semester", "Subjects", "Semester %", "SGPA", "Backlogs",
                "Attendance %", "Fee (Rs.)", "Paid (Rs.)", "Due (Rs.)");
        for (int i = 1; i <= s.getSemester(); i++) {
            FeeRecord f = DataStore.fee(id, i);
            sem.addRow(new Object[]{i, DataStore.marks(id, i).size(), Analytics.r2(Analytics.semPercent(id, i)),
                    Analytics.r2(Analytics.sgpa(id, i)), Analytics.backlogs(id, i),
                    Analytics.r2(Analytics.attendancePercent(id, i)),
                    f == null ? 0.0 : f.getTotalFee(), f == null ? 0.0 : f.getPaid(), f == null ? 0.0 : f.getDue()});
        }
        DefaultTableModel mk = UIUtil.model("Semester", "Subject", "Mid (/30)", "End Sem (/70)", "Total", "Grade");
        for (MarkRecord r : DataStore.marks(id)) {
            mk.addRow(new Object[]{r.getSemester(), r.getSubject(), r.getMid(), r.getEndSem(), r.getTotal(), r.getGrade()});
        }
        JTable mt = UIUtil.table(mk);
        UIUtil.statusColumn(mt, 5);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                UIUtil.scroll(UIUtil.table(sem), "Semester-wise Progress"), UIUtil.scroll(mt, "All Marks"));
        split.setResizeWeight(0.4);
        p.add(split, BorderLayout.CENTER);
        d.setContentPane(p);
        d.setVisible(true);
    }

    // ------------------------------------------------------------------ fees

    private JPanel buildFees(Runnable[] out, int idx) {
        JPanel p = UIUtil.page();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        JComboBox<String> filter = new JComboBox<>(new String[]{"All Records", "With Dues Only", "Fully Paid"});
        JTextField amount = new JTextField(10);
        JButton pay = UIUtil.button("Record Payment", UIUtil.SUCCESS);
        JButton setFee = UIUtil.button("Update Fee Amount", UIUtil.PRIMARY);
        JButton export = UIUtil.button("Export Dues Report", UIUtil.MGMT_COLOR);
        top.add(new JLabel("Show:"));
        top.add(filter);
        top.add(new JLabel("   Amount (Rs.):"));
        top.add(amount);
        top.add(pay);
        top.add(setFee);
        top.add(export);

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        UIUtil.StatCard cBilled = new UIUtil.StatCard("Total Billed", UIUtil.PRIMARY);
        UIUtil.StatCard cPaid = new UIUtil.StatCard("Collected", UIUtil.SUCCESS);
        UIUtil.StatCard cDue = new UIUtil.StatCard("Outstanding", UIUtil.DANGER);
        UIUtil.StatCard cRate = new UIUtil.StatCard("Collection Rate", UIUtil.ACCENT);
        cards.add(cBilled);
        cards.add(cPaid);
        cards.add(cDue);
        cards.add(cRate);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(cards, BorderLayout.NORTH);
        north.add(top, BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        DefaultTableModel m = UIUtil.model("ID", "Name", "Dept", "Semester", "Total Fee (Rs.)", "Paid (Rs.)", "Due (Rs.)", "Status");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 7);
        p.add(UIUtil.scroll(t, "Semester-wise Fee Ledger (select a row, enter amount, then act)"), BorderLayout.CENTER);

        Runnable load = () -> {
            m.setRowCount(0);
            double billed = 0, paid = 0, due = 0;
            int mode = filter.getSelectedIndex();
            for (FeeRecord f : DataStore.allFees()) {
                billed += f.getTotalFee();
                paid += f.getPaid();
                due += f.getDue();
                if (mode == 1 && f.getDue() <= 0) continue;
                if (mode == 2 && f.getDue() > 0) continue;
                Student s = DataStore.student(f.getStudentId());
                m.addRow(new Object[]{f.getStudentId(), s == null ? "?" : s.getName(), s == null ? "?" : s.getDepartment(),
                        f.getSemester(), f.getTotalFee(), f.getPaid(), f.getDue(), f.getStatus()});
            }
            cBilled.setValue(UIUtil.money(billed));
            cPaid.setValue(UIUtil.money(paid));
            cDue.setValue(UIUtil.money(due));
            cRate.setValue(billed == 0 ? "-" : UIUtil.pct(paid * 100 / billed));
        };
        filter.addActionListener(e -> load.run());

        pay.addActionListener(e -> {
            int row = t.getSelectedRow();
            if (row < 0) { UIUtil.error(this, "Select a fee record first."); return; }
            int r = t.convertRowIndexToModel(row);
            String id = (String) m.getValueAt(r, 0);
            int sem = (Integer) m.getValueAt(r, 3);
            try {
                double amt = Double.parseDouble(amount.getText().trim());
                DataStore.recordPayment(id, sem, amt);
                amount.setText("");
                load.run();
                UIUtil.info(this, "Payment of " + UIUtil.money(amt) + " recorded for " + id + " (semester " + sem + ").");
            } catch (NumberFormatException ex) {
                UIUtil.error(this, "Enter a valid amount.");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });

        setFee.addActionListener(e -> {
            int row = t.getSelectedRow();
            if (row < 0) { UIUtil.error(this, "Select a fee record first."); return; }
            int r = t.convertRowIndexToModel(row);
            String id = (String) m.getValueAt(r, 0);
            int sem = (Integer) m.getValueAt(r, 3);
            try {
                double amt = Double.parseDouble(amount.getText().trim());
                DataStore.setFee(id, sem, amt);
                amount.setText("");
                load.run();
                UIUtil.info(this, "Total fee for " + id + " semester " + sem + " set to " + UIUtil.money(amt) + ".");
            } catch (NumberFormatException ex) {
                UIUtil.error(this, "Enter a valid amount.");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });

        export.addActionListener(e -> {
            DefaultTableModel dues = UIUtil.model("ID", "Name", "Dept", "Semester", "Total Fee", "Paid", "Due", "Status");
            double total = 0;
            for (FeeRecord f : DataStore.allFees()) {
                if (f.getDue() <= 0) continue;
                Student s = DataStore.student(f.getStudentId());
                dues.addRow(new Object[]{f.getStudentId(), s == null ? "?" : s.getName(), s == null ? "?" : s.getDepartment(),
                        f.getSemester(), f.getTotalFee(), f.getPaid(), f.getDue(), f.getStatus()});
                total += f.getDue();
            }
            UIUtil.exportReport(this, "fee_dues", "Fee Dues Report", "Total outstanding: " + UIUtil.money(total),
                    new String[]{"Pending Fee Records"}, new DefaultTableModel[]{dues});
        });

        load.run();
        out[idx] = load;
        return p;
    }

    // ------------------------------------------------------------------ manage students

    private JPanel buildManage(Runnable[] out, int idx) {
        JPanel p = UIUtil.page();
        JTextField idF = new JTextField();
        JTextField nameF = new JTextField();
        JComboBox<String> deptBox = new JComboBox<>(new String[]{"CSE", "ECE", "EEE", "MECH", "CIVIL", "IT"});
        deptBox.setEditable(true);
        JComboBox<Integer> semBox = new JComboBox<>();
        for (int i = 1; i <= DataStore.MAX_SEM; i++) semBox.addItem(i);
        JTextField emailF = new JTextField();
        JTextField phoneF = new JTextField();
        JTextField passF = new JTextField();
        JTextField feeF = new JTextField("60000");

        JPanel form = UIUtil.formPanel("Register New Student");
        form.setPreferredSize(new Dimension(380, 0));
        UIUtil.addRow(form, 0, "Student ID", idF);
        UIUtil.addRow(form, 1, "Full Name", nameF);
        UIUtil.addRow(form, 2, "Department", deptBox);
        UIUtil.addRow(form, 3, "Current Semester", semBox);
        UIUtil.addRow(form, 4, "Email", emailF);
        UIUtil.addRow(form, 5, "Phone", phoneF);
        UIUtil.addRow(form, 6, "Login Password", passF);
        UIUtil.addRow(form, 7, "Fee per Semester", feeF);
        JButton add = UIUtil.button("Add Student", UIUtil.MGMT_COLOR);
        UIUtil.addFull(form, 8, add);
        JLabel note = new JLabel("<html><i>The Student ID becomes the login username.</i></html>");
        UIUtil.addFull(form, 9, note);
        UIUtil.addFiller(form, 10);
        p.add(form, BorderLayout.WEST);

        DefaultTableModel m = UIUtil.model("ID", "Name", "Dept", "Sem", "Email", "Phone");
        JTable t = UIUtil.table(m);
        JPanel right = new JPanel(new BorderLayout(6, 6));
        right.setOpaque(false);
        right.add(UIUtil.scroll(t, "Registered Students"), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        JButton promote = UIUtil.button("Promote to Next Semester", UIUtil.ACCENT);
        JButton reset = UIUtil.button("Reset Password", UIUtil.PRIMARY);
        JButton delete = UIUtil.button("Delete Student", UIUtil.DANGER);
        actions.add(promote);
        actions.add(reset);
        actions.add(delete);
        right.add(actions, BorderLayout.SOUTH);
        p.add(right, BorderLayout.CENTER);

        Runnable load = () -> {
            m.setRowCount(0);
            for (Student s : DataStore.students())
                m.addRow(new Object[]{s.getId(), s.getName(), s.getDepartment(), s.getSemester(), s.getEmail(), s.getPhone()});
        };

        add.addActionListener(e -> {
            try {
                Object dept = deptBox.getEditor().getItem();
                Student s = new Student(DataStore.clean(idF.getText()).toUpperCase(), DataStore.clean(nameF.getText()),
                        DataStore.clean(dept == null ? "" : dept.toString()).toUpperCase(), (Integer) semBox.getSelectedItem(),
                        DataStore.clean(emailF.getText()), DataStore.clean(phoneF.getText()));
                double fee = Double.parseDouble(feeF.getText().trim());
                DataStore.addStudent(s, passF.getText(), fee);
                load.run();
                UIUtil.info(this, "Student " + s.getName() + " registered.\nLogin: " + s.getId() + " / " + passF.getText().trim());
                idF.setText("");
                nameF.setText("");
                emailF.setText("");
                phoneF.setText("");
                passF.setText("");
            } catch (NumberFormatException ex) {
                UIUtil.error(this, "Enter a valid fee amount.");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });

        promote.addActionListener(e -> {
            String id = selectedId(t, m);
            if (id == null) return;
            try {
                DataStore.promote(id);
                load.run();
                UIUtil.info(this, id + " promoted. A fee record for the new semester has been created.");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });

        reset.addActionListener(e -> {
            String id = selectedId(t, m);
            if (id == null) return;
            String np = JOptionPane.showInputDialog(this, "New password for " + id + ":");
            if (np == null) return;
            try {
                DataStore.changePassword(id, np);
                UIUtil.info(this, "Password reset for " + id + ".");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });

        delete.addActionListener(e -> {
            String id = selectedId(t, m);
            if (id == null) return;
            if (UIUtil.confirm(this, "Delete " + id + " and ALL their marks, attendance and fee records?")) {
                DataStore.deleteStudent(id);
                load.run();
            }
        });

        load.run();
        out[idx] = load;
        return p;
    }

    private String selectedId(JTable t, DefaultTableModel m) {
        if (t.getSelectedRow() < 0) {
            UIUtil.error(this, "Select a student first.");
            return null;
        }
        return (String) m.getValueAt(t.convertRowIndexToModel(t.getSelectedRow()), 0);
    }
}
