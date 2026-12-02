package erp.ui;

import erp.data.Analytics;
import erp.data.DataStore;
import erp.model.Attendance;
import erp.model.MarkRecord;
import erp.model.Student;
import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Teacher portal: enter marks, update attendance and build a summary of all students. */
public class TeacherDashboard extends BaseDashboard {

    public TeacherDashboard(User user) {
        super(user, "Teacher", UIUtil.TEACHER_COLOR);
        addTab("Enter Marks", buildMarksTab(), null);
        addTab("Attendance", buildAttendanceTab(), null);
        Runnable[] summaryRefresh = new Runnable[1];
        JPanel summary = buildSummaryTab(summaryRefresh);
        addTab("Class Summary", summary, summaryRefresh[0]);
    }

    private static JComboBox<Student> studentBox() {
        JComboBox<Student> box = new JComboBox<>();
        for (Student s : DataStore.students()) box.addItem(s);
        return box;
    }

    private static void fillSemesters(JComboBox<Integer> semBox, Student s) {
        semBox.removeAllItems();
        if (s == null) return;
        for (int i = 1; i <= s.getSemester(); i++) semBox.addItem(i);
        semBox.setSelectedIndex(semBox.getItemCount() - 1);
    }

    // ------------------------------------------------------------------ marks entry

    private JPanel buildMarksTab() {
        JPanel p = UIUtil.page();
        JComboBox<Student> stuBox = studentBox();
        JComboBox<Integer> semBox = new JComboBox<>();
        JComboBox<String> subBox = new JComboBox<>();
        subBox.setEditable(true);
        JTextField midF = new JTextField(8);
        JTextField endF = new JTextField(8);

        JPanel form = UIUtil.formPanel("Add / Update Marks");
        form.setPreferredSize(new Dimension(390, 0));
        UIUtil.addRow(form, 0, "Student", stuBox);
        UIUtil.addRow(form, 1, "Semester", semBox);
        UIUtil.addRow(form, 2, "Subject", subBox);
        UIUtil.addRow(form, 3, "Mid Term (0-30)", midF);
        UIUtil.addRow(form, 4, "End Semester (0-70)", endF);
        JButton save = UIUtil.button("Save Marks", UIUtil.TEACHER_COLOR);
        JButton delete = UIUtil.button("Delete Selected", UIUtil.DANGER);
        JButton clear = new JButton("Clear");
        JPanel btns = new JPanel(new GridLayout(1, 3, 6, 0));
        btns.setOpaque(false);
        btns.add(save);
        btns.add(delete);
        btns.add(clear);
        UIUtil.addFull(form, 5, btns);
        JLabel tip = new JLabel("<html><i>Tip: pick a subject from the list or type a new one. "
                + "Click a row in the marks sheet to edit it. Saving an existing subject updates it.</i></html>");
        UIUtil.addFull(form, 6, tip);
        UIUtil.addFiller(form, 7);
        p.add(form, BorderLayout.WEST);

        DefaultTableModel m = UIUtil.model("Subject", "Mid (/30)", "End Sem (/70)", "Total (/100)", "Grade", "Result");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 4, 5);
        JPanel right = new JPanel(new BorderLayout(6, 6));
        right.setOpaque(false);
        right.add(UIUtil.scroll(t, "Marks Sheet"), BorderLayout.CENTER);
        JLabel info = new JLabel(" ");
        info.setFont(UIUtil.H2);
        right.add(info, BorderLayout.SOUTH);
        p.add(right, BorderLayout.CENTER);

        Runnable loadTable = () -> {
            m.setRowCount(0);
            Student s = (Student) stuBox.getSelectedItem();
            Integer sem = (Integer) semBox.getSelectedItem();
            if (s == null || sem == null) { info.setText(" "); return; }
            for (MarkRecord r : DataStore.marks(s.getId(), sem)) {
                m.addRow(new Object[]{r.getSubject(), r.getMid(), r.getEndSem(), r.getTotal(), r.getGrade(), r.isPass() ? "Pass" : "Fail"});
            }
            info.setText(s.getName() + "  |  Semester " + sem + "  |  Percentage: "
                    + UIUtil.pct(Analytics.semPercent(s.getId(), sem)) + "  |  SGPA: " + UIUtil.num(Analytics.sgpa(s.getId(), sem)));
        };
        Runnable loadSubjects = () -> {
            subBox.removeAllItems();
            Integer sem = (Integer) semBox.getSelectedItem();
            if (sem != null) for (String x : DataStore.subjectsFor(sem)) subBox.addItem(x);
        };
        semBox.addActionListener(e -> { loadSubjects.run(); loadTable.run(); });
        stuBox.addActionListener(e -> fillSemesters(semBox, (Student) stuBox.getSelectedItem()));
        fillSemesters(semBox, (Student) stuBox.getSelectedItem());

        t.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || t.getSelectedRow() < 0) return;
            int r = t.convertRowIndexToModel(t.getSelectedRow());
            subBox.setSelectedItem(m.getValueAt(r, 0));
            midF.setText(String.valueOf(m.getValueAt(r, 1)));
            endF.setText(String.valueOf(m.getValueAt(r, 2)));
        });

        save.addActionListener(e -> {
            Student s = (Student) stuBox.getSelectedItem();
            Integer sem = (Integer) semBox.getSelectedItem();
            Object subObj = subBox.getEditor().getItem();
            String sub = DataStore.clean(subObj == null ? "" : subObj.toString());
            if (s == null || sem == null || sub.isEmpty()) {
                UIUtil.error(this, "Select a student, semester and subject.");
                return;
            }
            int mid, end;
            try {
                mid = Integer.parseInt(midF.getText().trim());
                end = Integer.parseInt(endF.getText().trim());
            } catch (NumberFormatException ex) {
                UIUtil.error(this, "Marks must be whole numbers.");
                return;
            }
            try {
                DataStore.saveMark(s.getId(), sem, sub, mid, end);
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
                return;
            }
            loadTable.run();
            midF.setText("");
            endF.setText("");
            UIUtil.info(this, "Marks saved for " + s.getName() + " - " + sub + " (" + (mid + end) + "/100)");
        });

        delete.addActionListener(e -> {
            Student s = (Student) stuBox.getSelectedItem();
            Integer sem = (Integer) semBox.getSelectedItem();
            if (t.getSelectedRow() < 0 || s == null || sem == null) {
                UIUtil.error(this, "Select a row in the marks sheet to delete.");
                return;
            }
            String sub = (String) m.getValueAt(t.convertRowIndexToModel(t.getSelectedRow()), 0);
            if (UIUtil.confirm(this, "Delete marks of " + sub + " for " + s.getName() + "?")) {
                DataStore.deleteMark(s.getId(), sem, sub);
                loadTable.run();
            }
        });

        clear.addActionListener(e -> {
            midF.setText("");
            endF.setText("");
            t.clearSelection();
        });
        return p;
    }

    // ------------------------------------------------------------------ attendance

    private JPanel buildAttendanceTab() {
        JPanel p = UIUtil.page();
        JComboBox<Student> stuBox = studentBox();
        JComboBox<Integer> semBox = new JComboBox<>();
        JTextField heldF = new JTextField(8);
        JTextField attF = new JTextField(8);

        JPanel form = UIUtil.formPanel("Update Attendance");
        form.setPreferredSize(new Dimension(390, 0));
        UIUtil.addRow(form, 0, "Student", stuBox);
        UIUtil.addRow(form, 1, "Semester", semBox);
        UIUtil.addRow(form, 2, "Classes Held", heldF);
        UIUtil.addRow(form, 3, "Classes Attended", attF);
        JButton save = UIUtil.button("Save Attendance", UIUtil.TEACHER_COLOR);
        UIUtil.addFull(form, 4, save);
        UIUtil.addFiller(form, 5);
        p.add(form, BorderLayout.WEST);

        DefaultTableModel m = UIUtil.model("Semester", "Classes Held", "Attended", "Percentage", "Status");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 4);
        p.add(UIUtil.scroll(t, "Attendance Record"), BorderLayout.CENTER);

        Runnable load = () -> {
            m.setRowCount(0);
            Student s = (Student) stuBox.getSelectedItem();
            if (s == null) return;
            for (Attendance a : DataStore.attendance(s.getId())) {
                m.addRow(new Object[]{a.getSemester(), a.getTotal(), a.getAttended(), Analytics.r2(a.getPercent()),
                        Attendance.status(a.getPercent())});
            }
        };
        Runnable fillForm = () -> {
            Student s = (Student) stuBox.getSelectedItem();
            Integer sem = (Integer) semBox.getSelectedItem();
            Attendance a = (s == null || sem == null) ? null : DataStore.attendance(s.getId(), sem);
            heldF.setText(a == null ? "" : String.valueOf(a.getTotal()));
            attF.setText(a == null ? "" : String.valueOf(a.getAttended()));
        };
        stuBox.addActionListener(e -> { fillSemesters(semBox, (Student) stuBox.getSelectedItem()); load.run(); });
        semBox.addActionListener(e -> fillForm.run());
        fillSemesters(semBox, (Student) stuBox.getSelectedItem());
        load.run();

        t.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || t.getSelectedRow() < 0) return;
            int r = t.convertRowIndexToModel(t.getSelectedRow());
            semBox.setSelectedItem(m.getValueAt(r, 0));
        });

        save.addActionListener(e -> {
            Student s = (Student) stuBox.getSelectedItem();
            Integer sem = (Integer) semBox.getSelectedItem();
            if (s == null || sem == null) { UIUtil.error(this, "Select a student and semester."); return; }
            try {
                int held = Integer.parseInt(heldF.getText().trim());
                int att = Integer.parseInt(attF.getText().trim());
                DataStore.saveAttendance(s.getId(), sem, att, held);
                load.run();
                UIUtil.info(this, "Attendance saved for " + s.getName() + ", semester " + sem + ".");
            } catch (NumberFormatException ex) {
                UIUtil.error(this, "Enter whole numbers for classes held and attended.");
            } catch (IllegalArgumentException ex) {
                UIUtil.error(this, ex.getMessage());
            }
        });
        return p;
    }

    // ------------------------------------------------------------------ summary

    private JPanel buildSummaryTab(Runnable[] refreshOut) {
        JPanel p = UIUtil.page();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        JComboBox<String> deptBox = new JComboBox<>();
        deptBox.addItem("All Departments");
        for (String d : DataStore.departments()) deptBox.addItem(d);
        JComboBox<String> semBox = new JComboBox<>();
        semBox.addItem("All Semesters");
        for (int i = 1; i <= DataStore.MAX_SEM; i++) semBox.addItem("Semester " + i);
        JButton refresh = UIUtil.button("Refresh", UIUtil.PRIMARY);
        JButton export = UIUtil.button("Export Summary", UIUtil.TEACHER_COLOR);
        top.add(new JLabel("Department:"));
        top.add(deptBox);
        top.add(new JLabel("  Current Semester:"));
        top.add(semBox);
        top.add(refresh);
        top.add(export);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 12, 0));
        cardsRow.setOpaque(false);
        UIUtil.StatCard cCount = new UIUtil.StatCard("Students", UIUtil.PRIMARY);
        UIUtil.StatCard cAvg = new UIUtil.StatCard("Class Average", UIUtil.ACCENT);
        UIUtil.StatCard cTop = new UIUtil.StatCard("Top Performer", UIUtil.SUCCESS);
        UIUtil.StatCard cRisk = new UIUtil.StatCard("Students At Risk", UIUtil.DANGER);
        cardsRow.add(cCount);
        cardsRow.add(cAvg);
        cardsRow.add(cTop);
        cardsRow.add(cRisk);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(cardsRow, BorderLayout.CENTER);
        p.add(north, BorderLayout.NORTH);

        DefaultTableModel sm = UIUtil.model("ID", "Name", "Dept", "Sem", "Avg Mid (/30)", "Avg End (/70)",
                "Overall %", "CGPA", "Attendance %", "Backlogs", "Status");
        JTable st = UIUtil.table(sm);
        UIUtil.statusColumn(st, 10);
        DefaultTableModel subj = UIUtil.model("Semester", "Subject", "Students", "Average", "Highest", "Lowest", "Pass %");
        JTable sj = UIUtil.table(subj);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                UIUtil.scroll(st, "Student-wise Summary"), UIUtil.scroll(sj, "Subject-wise Analysis"));
        split.setResizeWeight(0.55);
        split.setBorder(BorderFactory.createEmptyBorder());
        p.add(split, BorderLayout.CENTER);

        String[] extra = new String[1];
        Runnable load = () -> {
            sm.setRowCount(0);
            subj.setRowCount(0);
            String dept = deptBox.getSelectedIndex() <= 0 ? null : (String) deptBox.getSelectedItem();
            int sem = semBox.getSelectedIndex();
            List<Student> list = new ArrayList<>();
            for (Student s : DataStore.students()) {
                if (dept != null && !dept.equals(s.getDepartment())) continue;
                if (sem > 0 && s.getSemester() != sem) continue;
                list.add(s);
            }
            double sumPct = 0;
            int withData = 0, risk = 0;
            double best = -1;
            String bestName = "-";
            Map<String, List<Integer>> subjectMarks = new TreeMap<>();
            for (Student s : list) {
                String id = s.getId();
                double overall = Analytics.overallPercent(id);
                double cg = Analytics.cgpa(id);
                String status = Analytics.status(id);
                sm.addRow(new Object[]{id, s.getName(), s.getDepartment(), s.getSemester(),
                        Analytics.r2(Analytics.avgMid(id)), Analytics.r2(Analytics.avgEnd(id)),
                        Analytics.r2(overall), Analytics.r2(cg), Analytics.r2(Analytics.attendancePercent(id)),
                        Analytics.backlogs(id), status});
                if (overall >= 0) { sumPct += overall; withData++; }
                if (cg > best) { best = cg; bestName = s.getName(); }
                if ("At Risk".equals(status)) risk++;
                List<MarkRecord> marks = sem > 0 ? DataStore.marks(id, sem) : DataStore.marks(id);
                for (MarkRecord r : marks) {
                    String key = r.getSemester() + "|" + r.getSubject();
                    subjectMarks.computeIfAbsent(key, k -> new ArrayList<>()).add(r.getTotal());
                }
            }
            for (Map.Entry<String, List<Integer>> e : subjectMarks.entrySet()) {
                String[] k = e.getKey().split("\\|", 2);
                List<Integer> v = e.getValue();
                int max = Integer.MIN_VALUE, min = Integer.MAX_VALUE, pass = 0;
                double sum = 0;
                for (int x : v) {
                    sum += x;
                    max = Math.max(max, x);
                    min = Math.min(min, x);
                    if (x >= MarkRecord.PASS_MARK) pass++;
                }
                subj.addRow(new Object[]{Integer.parseInt(k[0]), k[1], v.size(), Analytics.r2(sum / v.size()),
                        max, min, Analytics.r2(pass * 100.0 / v.size())});
            }
            cCount.setValue(String.valueOf(list.size()));
            cAvg.setValue(withData == 0 ? "-" : UIUtil.pct(sumPct / withData));
            cTop.setValue(best < 0 ? "-" : bestName + " (" + UIUtil.num(best) + ")");
            cRisk.setValue(String.valueOf(risk));
            extra[0] = "Filter: " + deptBox.getSelectedItem() + ", " + semBox.getSelectedItem()
                    + "  |  Students: " + list.size() + "  |  Class average: "
                    + (withData == 0 ? "-" : UIUtil.pct(sumPct / withData)) + "  |  At risk: " + risk
                    + "  |  Prepared by: " + user.getDisplayName();
        };
        deptBox.addActionListener(e -> load.run());
        semBox.addActionListener(e -> load.run());
        refresh.addActionListener(e -> load.run());
        export.addActionListener(e -> UIUtil.exportReport(this, "class_summary", "Class Summary Report", extra[0],
                new String[]{"Student-wise Summary", "Subject-wise Analysis"}, new DefaultTableModel[]{sm, subj}));
        load.run();
        refreshOut[0] = load;
        return p;
    }
}
