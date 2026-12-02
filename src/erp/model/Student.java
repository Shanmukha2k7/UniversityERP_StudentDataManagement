package erp.model;

/** Student profile. Stored in data/students.txt as: id|name|department|semester|email|phone */
public class Student {
    private final String id;
    private String name;
    private String department;
    private int semester;
    private String email;
    private String phone;

    public Student(String id, String name, String department, int semester, String email, String phone) {
        this.id = id;
        this.name = name;
        this.department = department;
        this.semester = semester;
        this.email = email;
        this.phone = phone;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String toLine() {
        return id + "|" + name + "|" + department + "|" + semester + "|" + email + "|" + phone;
    }

    public static Student fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new Student(p[0].trim(), p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim()),
                p.length > 4 ? p[4].trim() : "", p.length > 5 ? p[5].trim() : "");
    }

    @Override
    public String toString() {
        return id + " - " + name + " (" + department + ", Sem " + semester + ")";
    }
}
