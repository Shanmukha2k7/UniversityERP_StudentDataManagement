package erp.model;

/**
 * Marks of one student in one subject of one semester.
 * Stored in data/marks.txt as: studentId|semester|subject|midMarks|endSemMarks
 * Mid term is out of 30, End semester exam is out of 70 (total 100).
 */
public class MarkRecord {
    public static final int MID_MAX = 30;
    public static final int END_MAX = 70;
    public static final int PASS_MARK = 40;

    private final String studentId;
    private final int semester;
    private final String subject;
    private int mid;
    private int endSem;

    public MarkRecord(String studentId, int semester, String subject, int mid, int endSem) {
        this.studentId = studentId;
        this.semester = semester;
        this.subject = subject;
        this.mid = mid;
        this.endSem = endSem;
    }

    public String getStudentId() { return studentId; }
    public int getSemester() { return semester; }
    public String getSubject() { return subject; }
    public int getMid() { return mid; }
    public void setMid(int mid) { this.mid = mid; }
    public int getEndSem() { return endSem; }
    public void setEndSem(int endSem) { this.endSem = endSem; }

    public int getTotal() { return mid + endSem; }
    public String getGrade() { return grade(getTotal()); }
    public boolean isPass() { return getTotal() >= PASS_MARK; }

    public static String grade(double pct) {
        if (pct >= 90) return "O";
        if (pct >= 80) return "A+";
        if (pct >= 70) return "A";
        if (pct >= 60) return "B+";
        if (pct >= 50) return "B";
        if (pct >= 40) return "C";
        return "F";
    }

    public static int gradePoint(double pct) {
        if (pct >= 90) return 10;
        if (pct >= 80) return 9;
        if (pct >= 70) return 8;
        if (pct >= 60) return 7;
        if (pct >= 50) return 6;
        if (pct >= 40) return 5;
        return 0;
    }

    public String toLine() {
        return studentId + "|" + semester + "|" + subject + "|" + mid + "|" + endSem;
    }

    public static MarkRecord fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new MarkRecord(p[0].trim(), Integer.parseInt(p[1].trim()), p[2].trim(),
                Integer.parseInt(p[3].trim()), Integer.parseInt(p[4].trim()));
    }
}
