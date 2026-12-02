package erp.model;

/** Attendance per semester. Stored in data/attendance.txt as: studentId|semester|attended|totalClasses */
public class Attendance {
    private final String studentId;
    private final int semester;
    private int attended;
    private int total;

    public Attendance(String studentId, int semester, int attended, int total) {
        this.studentId = studentId;
        this.semester = semester;
        this.attended = attended;
        this.total = total;
    }

    public String getStudentId() { return studentId; }
    public int getSemester() { return semester; }
    public int getAttended() { return attended; }
    public void setAttended(int attended) { this.attended = attended; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    public double getPercent() { return total == 0 ? 0 : attended * 100.0 / total; }

    public static String status(double pct) {
        if (pct >= 75) return "Eligible";
        if (pct >= 65) return "Condonation";
        return "Shortage";
    }

    public String toLine() {
        return studentId + "|" + semester + "|" + attended + "|" + total;
    }

    public static Attendance fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new Attendance(p[0].trim(), Integer.parseInt(p[1].trim()),
                Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()));
    }
}
