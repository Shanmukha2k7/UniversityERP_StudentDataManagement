package erp.model;

/** A login account. Stored in data/users.txt as: username|password|role|displayName|refId */
public class User {
    public static final String STUDENT = "STUDENT";
    public static final String TEACHER = "TEACHER";
    public static final String MANAGEMENT = "MANAGEMENT";

    private final String username;
    private String password;
    private final String role;
    private final String displayName;
    private final String refId; // student id for students, staff id otherwise

    public User(String username, String password, String role, String displayName, String refId) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.displayName = displayName;
        this.refId = refId;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public String getDisplayName() { return displayName; }
    public String getRefId() { return refId; }

    public String toLine() {
        return username + "|" + password + "|" + role + "|" + displayName + "|" + refId;
    }

    public static User fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new User(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim());
    }
}
