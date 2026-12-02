package erp.model;

/** Fee account per semester. Stored in data/fees.txt as: studentId|semester|totalFee|paid */
public class FeeRecord {
    private final String studentId;
    private final int semester;
    private double totalFee;
    private double paid;

    public FeeRecord(String studentId, int semester, double totalFee, double paid) {
        this.studentId = studentId;
        this.semester = semester;
        this.totalFee = totalFee;
        this.paid = paid;
    }

    public String getStudentId() { return studentId; }
    public int getSemester() { return semester; }
    public double getTotalFee() { return totalFee; }
    public void setTotalFee(double totalFee) { this.totalFee = totalFee; }
    public double getPaid() { return paid; }
    public void setPaid(double paid) { this.paid = paid; }

    public double getDue() { return Math.max(0, totalFee - paid); }

    public String getStatus() {
        if (getDue() <= 0) return "Paid";
        if (paid <= 0) return "Pending";
        return "Partial";
    }

    public String toLine() {
        return studentId + "|" + semester + "|" + totalFee + "|" + paid;
    }

    public static FeeRecord fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new FeeRecord(p[0].trim(), Integer.parseInt(p[1].trim()),
                Double.parseDouble(p[2].trim()), Double.parseDouble(p[3].trim()));
    }
}
