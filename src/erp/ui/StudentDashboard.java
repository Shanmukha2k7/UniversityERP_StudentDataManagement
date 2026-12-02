package erp.ui;

import erp.data.Analytics;
import erp.data.DataStore;
import erp.model.Attendance;
import erp.model.FeeRecord;
import erp.model.MarkRecord;
import erp.model.Student;
import erp.model.User;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/** Student portal: marks (mid + semester) per semester, attendance per semester and fee dues. */
public class StudentDashboard extends BaseDashboard {

    private final Student student;
    private final String sid;

    public StudentDashboard(User user) {
        super(user, "Student", UIUtil.STUDENT_COLOR);
        student = DataStore.student(user.getRefId());
        sid = student.getId();
        addTab("Overview", buildOverview(), null);
        addTab("Marks", buildMarks(), null);
        addTab("Attendance", buildAttendance(), null);
        addTab("Fee Dues", buildFees(), null);
    }

    private JPanel buildOverview() {
        JPanel p = UIUtil.page();
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(new UIUtil.StatCard("Current Semester", String.valueOf(student.getSemester()), UIUtil.PRIMARY));
        cards.add(new UIUtil.StatCard("CGPA", UIUtil.num(Analytics.cgpa(sid)), UIUtil.ACCENT));
        double att = Analytics.attendancePercent(sid);
        cards.add(new UIUtil.StatCard("Overall Attendance", UIUtil.pct(att), att >= 75 ? UIUtil.SUCCESS : UIUtil.DANGER));
        double due = Analytics.totalDue(sid);
        cards.add(new UIUtil.StatCard("Total Fee Due", UIUtil.money(due), due > 0 ? UIUtil.DANGER : UIUtil.SUCCESS));
        p.add(cards, BorderLayout.NORTH);

        JPanel profile = UIUtil.formPanel("Student Profile");
        String[][] rows = {
                {"Student ID", student.getId()},
                {"Name", student.getName()},
                {"Department", student.getDepartment()},
                {"Current Semester", String.valueOf(student.getSemester())},
                {"Email", student.getEmail()},
                {"Phone", student.getPhone()},
                {"Overall Percentage", UIUtil.pct(Analytics.overallPercent(sid))},
                {"Backlogs", String.valueOf(Analytics.backlogs(sid))},
                {"Academic Status", Analytics.status(sid)},
        };
        for (int i = 0; i < rows.length; i++) {
            JTextField f = new JTextField(rows[i][1]);
            f.setEditable(false);
            f.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
            f.setBackground(Color.WHITE);
            UIUtil.addRow(profile, i, rows[i][0], f);
        }
        List<String> concerns = Analytics.concerns(sid);
        JLabel alert = new JLabel(concerns.isEmpty() ? "No pending issues. Keep it up!"
                : "Attention: " + String.join(", ", concerns));
        alert.setFont(UIUtil.BOLD);
        alert.setForeground(concerns.isEmpty() ? UIUtil.SUCCESS : UIUtil.DANGER);
        UIUtil.addFull(profile, rows.length, alert);
        UIUtil.addFiller(profile, rows.length + 1);
        p.add(profile, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMarks() {
        JPanel p = UIUtil.page();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        JComboBox<Integer> semBox = new JComboBox<>();
        for (int i = 1; i <= student.getSemester(); i++) semBox.addItem(i);
        semBox.setSelectedIndex(semBox.getItemCount() - 1);
        JLabel l = new JLabel("Select Semester: ");
        l.setFont(UIUtil.BOLD);
        top.add(l);
        top.add(semBox);
        p.add(top, BorderLayout.NORTH);

        DefaultTableModel m = UIUtil.model("Subject", "Mid Term (/30)", "End Semester (/70)", "Total (/100)", "Grade", "Result");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 4, 5);
        p.add(UIUtil.scroll(t, "Semester Marks"), BorderLayout.CENTER);

        JLabel summary = new JLabel(" ");
        summary.setFont(UIUtil.H2);
        summary.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        p.add(summary, BorderLayout.SOUTH);

        Runnable load = () -> {
            m.setRowCount(0);
            Integer sem = (Integer) semBox.getSelectedItem();
            if (sem == null) return;
            List<MarkRecord> list = DataStore.marks(sid, sem);
            int midSum = 0, endSum = 0;
            for (MarkRecord r : list) {
                m.addRow(new Object[]{r.getSubject(), r.getMid(), r.getEndSem(), r.getTotal(), r.getGrade(), r.isPass() ? "Pass" : "Fail"});
                midSum += r.getMid();
                endSum += r.getEndSem();
            }
            if (list.isEmpty()) {
                summary.setText("Marks have not been uploaded for semester " + sem + " yet.");
            } else {
                summary.setText(String.format("Semester %d  |  Mid Total: %d/%d  |  End Sem Total: %d/%d  |  Percentage: %s  |  SGPA: %s  |  Backlogs: %d",
                        sem, midSum, list.size() * MarkRecord.MID_MAX, endSum, list.size() * MarkRecord.END_MAX,
                        UIUtil.pct(Analytics.semPercent(sid, sem)), UIUtil.num(Analytics.sgpa(sid, sem)),
                        Analytics.backlogs(sid, sem)));
            }
        };
        semBox.addActionListener(e -> load.run());
        load.run();
        return p;
    }

    private JPanel buildAttendance() {
        JPanel p = UIUtil.page();
        DefaultTableModel m = UIUtil.model("Semester", "Classes Held", "Classes Attended", "Percentage", "Status");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 4);
        for (Attendance a : DataStore.attendance(sid)) {
            m.addRow(new Object[]{a.getSemester(), a.getTotal(), a.getAttended(), Analytics.r2(a.getPercent()),
                    Attendance.status(a.getPercent())});
        }
        p.add(UIUtil.scroll(t, "Semester-wise Attendance"), BorderLayout.CENTER);
        double overall = Analytics.attendancePercent(sid);
        JLabel s = new JLabel("Overall Attendance: " + UIUtil.pct(overall)
                + "   (minimum 75% required to be eligible for end semester exams)");
        s.setFont(UIUtil.H2);
        s.setForeground(overall >= 75 ? UIUtil.SUCCESS : UIUtil.DANGER);
        p.add(s, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildFees() {
        JPanel p = UIUtil.page();
        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        double due = Analytics.totalDue(sid);
        cards.add(new UIUtil.StatCard("Total Billed", UIUtil.money(Analytics.totalBilled(sid)), UIUtil.PRIMARY));
        cards.add(new UIUtil.StatCard("Total Paid", UIUtil.money(Analytics.totalPaid(sid)), UIUtil.SUCCESS));
        cards.add(new UIUtil.StatCard("Outstanding Dues", UIUtil.money(due), due > 0 ? UIUtil.DANGER : UIUtil.SUCCESS));
        p.add(cards, BorderLayout.NORTH);

        DefaultTableModel m = UIUtil.model("Semester", "Total Fee (Rs.)", "Paid (Rs.)", "Due (Rs.)", "Status");
        JTable t = UIUtil.table(m);
        UIUtil.statusColumn(t, 4);
        for (FeeRecord f : DataStore.fees(sid)) {
            m.addRow(new Object[]{f.getSemester(), f.getTotalFee(), f.getPaid(), f.getDue(), f.getStatus()});
        }
        p.add(UIUtil.scroll(t, "Semester-wise Fee Details"), BorderLayout.CENTER);
        JLabel note = new JLabel(due > 0 ? "Please clear your dues at the accounts office to avoid a late fine."
                : "All fees are cleared.");
        note.setFont(UIUtil.BOLD);
        note.setForeground(due > 0 ? UIUtil.DANGER : UIUtil.SUCCESS);
        p.add(note, BorderLayout.SOUTH);
        return p;
    }
}
