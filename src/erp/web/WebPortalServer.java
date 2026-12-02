package erp.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import erp.data.Analytics;
import erp.data.DataStore;
import erp.model.Attendance;
import erp.model.FeeRecord;
import erp.model.MarkRecord;
import erp.model.Student;
import erp.model.User;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executors;

/**
 * Pure-Java localhost web portal for University ERP using JDK's built-in HttpServer.
 * Shares the exact same file-based DataStore and images as the Swing desktop app.
 */
public class WebPortalServer {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        DataStore.init();
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        server.createContext("/", WebPortalServer::handleRoot);
        server.createContext("/images/", WebPortalServer::handleImage);
        server.createContext("/api/login", WebPortalServer::handleLogin);
        server.createContext("/api/student", WebPortalServer::handleStudent);
        server.createContext("/api/teacher/summary", WebPortalServer::handleTeacherSummary);
        server.createContext("/api/teacher/mark/delete", WebPortalServer::handleDeleteMark);
        server.createContext("/api/teacher/mark", WebPortalServer::handleSaveMark);
        server.createContext("/api/teacher/attendance", WebPortalServer::handleSaveAttendance);
        server.createContext("/api/management/overview", WebPortalServer::handleMgmtOverview);
        server.createContext("/api/management/fee/pay", WebPortalServer::handleFeePay);
        server.createContext("/api/management/fee/set", WebPortalServer::handleFeeSet);
        server.createContext("/api/management/student/add", WebPortalServer::handleAddStudent);
        server.createContext("/api/management/student/promote", WebPortalServer::handlePromote);
        server.createContext("/api/management/student/delete", WebPortalServer::handleDeleteStudent);

        server.start();
        System.out.println("University ERP Web Portal running at http://localhost:" + port + "/");
    }

    // ------------------------------------------------------------------ HTTP helpers

    private static void handleRoot(HttpExchange ex) throws IOException {
        if (!"/".equals(ex.getRequestURI().getPath())) {
            send(ex, 404, "text/plain", "Not Found");
            return;
        }
        send(ex, 200, "text/html; charset=utf-8", HTML_PAGE);
    }

    private static void handleImage(HttpExchange ex) throws IOException {
        String name = ex.getRequestURI().getPath().substring("/images/".length());
        if (name.contains("..") || name.contains("/") || name.contains("\\")) {
            send(ex, 403, "text/plain", "Forbidden");
            return;
        }
        Path p = Paths.get("images", name);
        if (!Files.exists(p)) {
            send(ex, 404, "text/plain", "Image not found");
            return;
        }
        byte[] bytes = Files.readAllBytes(p);
        ex.getResponseHeaders().set("Content-Type", "image/png");
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleLogin(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        User u = DataStore.authenticate(p.getOrDefault("username", ""), p.getOrDefault("password", ""), p.getOrDefault("role", ""));
        if (u == null) {
            sendJson(ex, 401, "{\"ok\":false,\"error\":\"Invalid credentials for this portal.\"}");
            return;
        }
        sendJson(ex, 200, "{\"ok\":true,\"username\":" + q(u.getUsername()) + ",\"role\":" + q(u.getRole())
                + ",\"displayName\":" + q(u.getDisplayName()) + ",\"refId\":" + q(u.getRefId()) + "}");
    }

    private static void handleStudent(HttpExchange ex) throws IOException {
        Map<String, String> q = queryParams(ex);
        String sid = q.getOrDefault("id", "");
        Student s = DataStore.student(sid);
        if (s == null) {
            sendJson(ex, 404, "{\"error\":\"Student not found\"}");
            return;
        }
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"student\":").append(studentJson(s)).append(",");
        sb.append("\"cgpa\":").append(Analytics.r2(Analytics.cgpa(sid))).append(",");
        sb.append("\"overallPct\":").append(Analytics.r2(Analytics.overallPercent(sid))).append(",");
        sb.append("\"attendancePct\":").append(Analytics.r2(Analytics.attendancePercent(sid))).append(",");
        sb.append("\"totalDue\":").append(Analytics.totalDue(sid)).append(",");
        sb.append("\"totalPaid\":").append(Analytics.totalPaid(sid)).append(",");
        sb.append("\"totalBilled\":").append(Analytics.totalBilled(sid)).append(",");
        sb.append("\"backlogs\":").append(Analytics.backlogs(sid)).append(",");
        sb.append("\"status\":").append(q(Analytics.status(sid))).append(",");
        sb.append("\"concerns\":").append(strArrayJson(Analytics.concerns(sid))).append(",");

        sb.append("\"marks\":[");
        List<MarkRecord> marks = DataStore.marks(sid);
        for (int i = 0; i < marks.size(); i++) {
            MarkRecord m = marks.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"semester\":").append(m.getSemester())
                    .append(",\"subject\":").append(q(m.getSubject()))
                    .append(",\"mid\":").append(m.getMid())
                    .append(",\"endSem\":").append(m.getEndSem())
                    .append(",\"total\":").append(m.getTotal())
                    .append(",\"grade\":").append(q(m.getGrade()))
                    .append(",\"pass\":").append(m.isPass()).append("}");
        }
        sb.append("],\"attendance\":[");
        List<Attendance> atts = DataStore.attendance(sid);
        for (int i = 0; i < atts.size(); i++) {
            Attendance a = atts.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"semester\":").append(a.getSemester())
                    .append(",\"attended\":").append(a.getAttended())
                    .append(",\"total\":").append(a.getTotal())
                    .append(",\"percent\":").append(Analytics.r2(a.getPercent()))
                    .append(",\"status\":").append(q(Attendance.status(a.getPercent()))).append("}");
        }
        sb.append("],\"fees\":[");
        List<FeeRecord> fees = DataStore.fees(sid);
        for (int i = 0; i < fees.size(); i++) {
            FeeRecord f = fees.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"semester\":").append(f.getSemester())
                    .append(",\"totalFee\":").append(f.getTotalFee())
                    .append(",\"paid\":").append(f.getPaid())
                    .append(",\"due\":").append(f.getDue())
                    .append(",\"status\":").append(q(f.getStatus())).append("}");
        }
        sb.append("]}");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleTeacherSummary(HttpExchange ex) throws IOException {
        Map<String, String> q = queryParams(ex);
        String dept = q.getOrDefault("dept", "ALL");
        int sem = parseInt(q.getOrDefault("sem", "0"), 0);
        List<Student> list = new ArrayList<>();
        for (Student s : DataStore.students()) {
            if (!"ALL".equals(dept) && !dept.equals(s.getDepartment())) continue;
            if (sem > 0 && s.getSemester() != sem) continue;
            list.add(s);
        }
        Map<String, List<Integer>> subjMap = new TreeMap<>();
        StringBuilder rows = new StringBuilder("[");
        double sumPct = 0;
        int withData = 0, risk = 0;
        double best = -1;
        String bestName = "-";
        for (int i = 0; i < list.size(); i++) {
            Student s = list.get(i);
            String id = s.getId();
            double overall = Analytics.overallPercent(id);
            double cg = Analytics.cgpa(id);
            String st = Analytics.status(id);
            if (overall >= 0) { sumPct += overall; withData++; }
            if (cg > best) { best = cg; bestName = s.getName(); }
            if ("At Risk".equals(st)) risk++;
            if (i > 0) rows.append(",");
            rows.append("{\"id\":").append(q(id))
                    .append(",\"name\":").append(q(s.getName()))
                    .append(",\"dept\":").append(q(s.getDepartment()))
                    .append(",\"sem\":").append(s.getSemester())
                    .append(",\"avgMid\":").append(Analytics.r2(Analytics.avgMid(id)))
                    .append(",\"avgEnd\":").append(Analytics.r2(Analytics.avgEnd(id)))
                    .append(",\"overall\":").append(Analytics.r2(overall))
                    .append(",\"cgpa\":").append(Analytics.r2(cg))
                    .append(",\"att\":").append(Analytics.r2(Analytics.attendancePercent(id)))
                    .append(",\"backlogs\":").append(Analytics.backlogs(id))
                    .append(",\"status\":").append(q(st)).append("}");
            List<MarkRecord> mks = sem > 0 ? DataStore.marks(id, sem) : DataStore.marks(id);
            for (MarkRecord r : mks) {
                subjMap.computeIfAbsent(r.getSemester() + "|" + r.getSubject(), k -> new ArrayList<>()).add(r.getTotal());
            }
        }
        rows.append("]");

        StringBuilder subjs = new StringBuilder("[");
        int si = 0;
        for (Map.Entry<String, List<Integer>> e : subjMap.entrySet()) {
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
            if (si++ > 0) subjs.append(",");
            subjs.append("{\"sem\":").append(Integer.parseInt(k[0]))
                    .append(",\"subject\":").append(q(k[1]))
                    .append(",\"count\":").append(v.size())
                    .append(",\"avg\":").append(Analytics.r2(sum / v.size()))
                    .append(",\"max\":").append(max)
                    .append(",\"min\":").append(min)
                    .append(",\"passPct\":").append(Analytics.r2(pass * 100.0 / v.size())).append("}");
        }
        subjs.append("]");

        StringBuilder allStudents = new StringBuilder("[");
        List<Student> all = DataStore.students();
        for (int i = 0; i < all.size(); i++) {
            if (i > 0) allStudents.append(",");
            allStudents.append(studentJson(all.get(i)));
        }
        allStudents.append("]");

        String json = "{\"count\":" + list.size()
                + ",\"classAvg\":" + (withData == 0 ? 0 : Analytics.r2(sumPct / withData))
                + ",\"topPerformer\":" + q(best < 0 ? "-" : bestName + " (" + Analytics.r2(best) + ")")
                + ",\"atRisk\":" + risk
                + ",\"departments\":" + strArrayJson(DataStore.departments())
                + ",\"allStudents\":" + allStudents
                + ",\"students\":" + rows
                + ",\"subjects\":" + subjs + "}";
        sendJson(ex, 200, json);
    }

    private static void handleSaveMark(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.saveMark(p.get("studentId"), Integer.parseInt(p.get("semester")),
                    p.get("subject"), Integer.parseInt(p.get("mid")), Integer.parseInt(p.get("endSem")));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleDeleteMark(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            boolean ok = DataStore.deleteMark(p.get("studentId"), Integer.parseInt(p.get("semester")), p.get("subject"));
            sendJson(ex, 200, "{\"ok\":" + ok + "}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleSaveAttendance(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.saveAttendance(p.get("studentId"), Integer.parseInt(p.get("semester")),
                    Integer.parseInt(p.get("attended")), Integer.parseInt(p.get("total")));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleMgmtOverview(HttpExchange ex) throws IOException {
        List<Student> all = DataStore.students();
        double cgSum = 0, collected = 0, due = 0, billed = 0;
        int cgN = 0, risk = 0, defaulters = 0;
        Map<String, double[]> dept = new TreeMap<>();
        StringBuilder attList = new StringBuilder("[");
        int ai = 0;
        StringBuilder progList = new StringBuilder("[");
        for (int i = 0; i < all.size(); i++) {
            Student s = all.get(i);
            String id = s.getId();
            double cg = Analytics.cgpa(id), att = Analytics.attendancePercent(id);
            double paid = Analytics.totalPaid(id), d = Analytics.totalDue(id), b = Analytics.totalBilled(id);
            String status = Analytics.status(id);
            boolean atRisk = "At Risk".equals(status);
            if (cg >= 0) { cgSum += cg; cgN++; }
            collected += paid;
            due += d;
            billed += b;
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
            if (!concerns.isEmpty()) {
                if (ai++ > 0) attList.append(",");
                attList.append("{\"id\":").append(q(id)).append(",\"name\":").append(q(s.getName()))
                        .append(",\"dept\":").append(q(s.getDepartment())).append(",\"sem\":").append(s.getSemester())
                        .append(",\"concerns\":").append(q(String.join("; ", concerns))).append("}");
            }
            if (i > 0) progList.append(",");
            progList.append("{\"id\":").append(q(id)).append(",\"name\":").append(q(s.getName()))
                    .append(",\"dept\":").append(q(s.getDepartment())).append(",\"sem\":").append(s.getSemester())
                    .append(",\"email\":").append(q(s.getEmail())).append(",\"phone\":").append(q(s.getPhone()))
                    .append(",\"cgpa\":").append(Analytics.r2(cg))
                    .append(",\"overall\":").append(Analytics.r2(Analytics.overallPercent(id)))
                    .append(",\"att\":").append(Analytics.r2(att))
                    .append(",\"backlogs\":").append(Analytics.backlogs(id))
                    .append(",\"due\":").append(d)
                    .append(",\"status\":").append(q(status)).append("}");
        }
        attList.append("]");
        progList.append("]");

        StringBuilder deptList = new StringBuilder("[");
        int di = 0;
        for (Map.Entry<String, double[]> e : dept.entrySet()) {
            double[] v = e.getValue();
            if (di++ > 0) deptList.append(",");
            deptList.append("{\"dept\":").append(q(e.getKey()))
                    .append(",\"students\":").append((int) v[0])
                    .append(",\"avgCgpa\":").append(Analytics.r2(v[2] == 0 ? -1 : v[1] / v[2]))
                    .append(",\"avgAtt\":").append(Analytics.r2(v[4] == 0 ? -1 : v[3] / v[4]))
                    .append(",\"collected\":").append(v[5])
                    .append(",\"due\":").append(v[6])
                    .append(",\"atRisk\":").append((int) v[7]).append("}");
        }
        deptList.append("]");

        StringBuilder feeList = new StringBuilder("[");
        List<FeeRecord> fees = DataStore.allFees();
        for (int i = 0; i < fees.size(); i++) {
            FeeRecord f = fees.get(i);
            Student s = DataStore.student(f.getStudentId());
            if (i > 0) feeList.append(",");
            feeList.append("{\"id\":").append(q(f.getStudentId()))
                    .append(",\"name\":").append(q(s == null ? "?" : s.getName()))
                    .append(",\"dept\":").append(q(s == null ? "?" : s.getDepartment()))
                    .append(",\"sem\":").append(f.getSemester())
                    .append(",\"totalFee\":").append(f.getTotalFee())
                    .append(",\"paid\":").append(f.getPaid())
                    .append(",\"due\":").append(f.getDue())
                    .append(",\"status\":").append(q(f.getStatus())).append("}");
        }
        feeList.append("]");

        String json = "{\"totalStudents\":" + all.size()
                + ",\"avgCgpa\":" + Analytics.r2(cgN == 0 ? -1 : cgSum / cgN)
                + ",\"atRisk\":" + risk
                + ",\"collected\":" + collected
                + ",\"due\":" + due
                + ",\"billed\":" + billed
                + ",\"defaulters\":" + defaulters
                + ",\"departments\":" + deptList
                + ",\"attention\":" + attList
                + ",\"progress\":" + progList
                + ",\"fees\":" + feeList + "}";
        sendJson(ex, 200, json);
    }

    private static void handleFeePay(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.recordPayment(p.get("studentId"), Integer.parseInt(p.get("semester")), Double.parseDouble(p.get("amount")));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleFeeSet(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.setFee(p.get("studentId"), Integer.parseInt(p.get("semester")), Double.parseDouble(p.get("amount")));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleAddStudent(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            Student s = new Student(
                    DataStore.clean(p.get("id")).toUpperCase(),
                    DataStore.clean(p.get("name")),
                    DataStore.clean(p.get("dept")).toUpperCase(),
                    Integer.parseInt(p.get("sem")),
                    DataStore.clean(p.get("email")),
                    DataStore.clean(p.get("phone")));
            DataStore.addStudent(s, p.get("password"), Double.parseDouble(p.get("fee")));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handlePromote(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.promote(p.get("id"));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private static void handleDeleteStudent(HttpExchange ex) throws IOException {
        Map<String, String> p = readForm(ex);
        try {
            DataStore.deleteStudent(p.get("id"));
            sendJson(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    // ------------------------------------------------------------------ utilities

    private static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        send(ex, code, "application/json; charset=utf-8", json);
    }

    private static Map<String, String> queryParams(HttpExchange ex) {
        return parseKv(ex.getRequestURI().getRawQuery());
    }

    private static Map<String, String> readForm(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = ex.getRequestBody()) {
            byte[] buf = new byte[4096];
            int r;
            while ((r = is.read(buf)) != -1) sb.append(new String(buf, 0, r, StandardCharsets.UTF_8));
        }
        return parseKv(sb.toString());
    }

    private static Map<String, String> parseKv(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                map.put(dec(pair.substring(0, idx)), dec(pair.substring(idx + 1)));
            }
        }
        return map;
    }

    private static String dec(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    private static String q(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }

    private static String studentJson(Student s) {
        return "{\"id\":" + q(s.getId()) + ",\"name\":" + q(s.getName()) + ",\"dept\":" + q(s.getDepartment())
                + ",\"sem\":" + s.getSemester() + ",\"email\":" + q(s.getEmail()) + ",\"phone\":" + q(s.getPhone()) + "}";
    }

    private static String strArrayJson(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(q(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private static final String HTML_PAGE = "<!DOCTYPE html>\n"
            + "<html lang=\"en\">\n"
            + "<head>\n"
            + "<meta charset=\"UTF-8\">\n"
            + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
            + "<title>University ERP System</title>\n"
            + "<style>\n"
            + "  :root { --primary:#19376D; --student:#1565C0; --teacher:#00796B; --mgmt:#6A1B9A; --bg:#F2F5FA; --danger:#C62828; --success:#2E7D32; --warn:#EF6C00; }\n"
            + "  * { box-sizing:border-box; font-family: 'Segoe UI', system-ui, -apple-system, sans-serif; }\n"
            + "  body { margin:0; background:var(--bg); color:#1E293B; }\n"
            + "  .header { background:var(--primary); color:#fff; padding:22px 24px; display:flex; align-items:center; justify-content:space-between; }\n"
            + "  .header.center { flex-direction:column; text-align:center; gap:6px; }\n"
            + "  .header h1 { margin:0; font-size:26px; }\n"
            + "  .header p { margin:0; color:#C8D7F0; font-size:15px; }\n"
            + "  .container { max-width:1240px; margin:0 auto; padding:28px 20px; }\n"
            + "  .portal-grid { display:grid; grid-template-columns:repeat(auto-fit, minmax(290px, 1fr)); gap:26px; margin-top:10px; }\n"
            + "  .portal-card { background:#fff; border-radius:10px; padding:24px 20px; box-shadow:0 4px 16px rgba(15,23,42,0.08); display:flex; flex-direction:column; align-items:center; text-align:center; border-top:6px solid var(--primary); transition:transform .15s; }\n"
            + "  .portal-card:hover { transform:translateY(-3px); }\n"
            + "  .portal-card.student { border-top-color:var(--student); }\n"
            + "  .portal-card.teacher { border-top-color:var(--teacher); }\n"
            + "  .portal-card.mgmt { border-top-color:var(--mgmt); }\n"
            + "  .badge-letter { font-size:32px; font-weight:800; margin-bottom:4px; }\n"
            + "  .portal-card.student .badge-letter { color:var(--student); }\n"
            + "  .portal-card.teacher .badge-letter { color:var(--teacher); }\n"
            + "  .portal-card.mgmt .badge-letter { color:var(--mgmt); }\n"
            + "  .portal-card h2 { margin:4px 0 12px; font-size:20px; }\n"
            + "  .portal-img { width:210px; height:210px; object-fit:contain; margin:8px 0 14px; border-radius:8px; }\n"
            + "  .portal-desc { color:#475569; font-size:14px; line-height:1.5; margin-bottom:20px; min-height:42px; }\n"
            + "  .btn { border:none; border-radius:6px; padding:10px 18px; font-weight:700; font-size:14px; color:#fff; cursor:pointer; background:var(--primary); }\n"
            + "  .btn:hover { opacity:0.92; }\n"
            + "  .btn.student { background:var(--student); width:100%; }\n"
            + "  .btn.teacher { background:var(--teacher); width:100%; }\n"
            + "  .btn.mgmt { background:var(--mgmt); width:100%; }\n"
            + "  .btn.danger { background:var(--danger); }\n"
            + "  .btn.success { background:var(--success); }\n"
            + "  .btn.secondary { background:#475569; }\n"
            + "  .footer { text-align:center; color:#64748B; font-size:13px; padding:18px; }\n"
            + "  .login-box { max-width:420px; margin:40px auto; background:#fff; border-radius:10px; overflow:hidden; box-shadow:0 8px 28px rgba(15,23,42,0.12); }\n"
            + "  .login-top { padding:22px; color:#fff; text-align:center; }\n"
            + "  .login-body { padding:24px; display:flex; flex-direction:column; gap:14px; }\n"
            + "  label { font-weight:600; font-size:13px; display:block; margin-bottom:4px; }\n"
            + "  input, select { width:100%; padding:9px 11px; border:1px solid #CBD5E1; border-radius:6px; font-size:14px; }\n"
            + "  .tabs { display:flex; gap:8px; margin-bottom:18px; flex-wrap:wrap; }\n"
            + "  .tab { padding:9px 16px; background:#E2E8F0; border:none; border-radius:6px; font-weight:700; cursor:pointer; color:#334155; }\n"
            + "  .tab.active { background:var(--primary); color:#fff; }\n"
            + "  .stats { display:grid; grid-template-columns:repeat(auto-fit, minmax(200px, 1fr)); gap:14px; margin-bottom:18px; }\n"
            + "  .stat { background:#fff; padding:14px 16px; border-radius:8px; border-left:6px solid var(--primary); box-shadow:0 2px 8px rgba(15,23,42,0.05); }\n"
            + "  .stat .k { font-size:13px; color:#475569; font-weight:600; }\n"
            + "  .stat .v { font-size:22px; font-weight:800; margin-top:4px; }\n"
            + "  .panel { background:#fff; border-radius:8px; padding:16px; box-shadow:0 2px 8px rgba(15,23,42,0.05); margin-bottom:16px; overflow-x:auto; }\n"
            + "  .panel h3 { margin:0 0 12px; color:var(--primary); font-size:16px; }\n"
            + "  table { width:100%; border-collapse:collapse; font-size:13px; }\n"
            + "  th, td { text-align:left; padding:9px 10px; border-bottom:1px solid #E2E8F0; }\n"
            + "  th { background:#F8FAFC; font-weight:700; }\n"
            + "  .good { color:var(--success); font-weight:700; }\n"
            + "  .bad { color:var(--danger); font-weight:700; }\n"
            + "  .warn { color:var(--warn); font-weight:700; }\n"
            + "  .row-form { display:grid; grid-template-columns:repeat(auto-fit, minmax(160px, 1fr)); gap:10px; align-items:end; }\n"
            + "  .err { color:var(--danger); font-weight:600; font-size:13px; }\n"
            + "  .okmsg { color:var(--success); font-weight:600; font-size:13px; }\n"
            + "  .hidden { display:none; }\n"
            + "</style>\n"
            + "</head>\n"
            + "<body>\n"
            + "<div id=\"app\"></div>\n"
            + "<script>\n"
            + "const app = document.getElementById('app');\n"
            + "let session = null;\n"
            + "\n"
            + "function money(v){ return 'Rs. ' + Number(v || 0).toLocaleString('en-IN', {minimumFractionDigits:2, maximumFractionDigits:2}); }\n"
            + "function badgeClass(s){ if(['Excellent','Good','Paid','Pass','Eligible','O','A+'].includes(s)) return 'good'; if(['At Risk','Shortage','Pending','Fail','F'].includes(s)) return 'bad'; if(['Average','Condonation','Partial'].includes(s)) return 'warn'; return ''; }\n"
            + "\n"
            + "function showPortals(){\n"
            + "  session = null;\n"
            + "  app.innerHTML = `\n"
            + "    <div class=\"header center\">\n"
            + "      <h1>University ERP System</h1>\n"
            + "      <p>Select your portal to sign in</p>\n"
            + "    </div>\n"
            + "    <div class=\"container\">\n"
            + "      <div class=\"portal-grid\">\n"
            + "        <div class=\"portal-card student\">\n"
            + "          <div class=\"badge-letter\">S</div>\n"
            + "          <h2>Student Portal</h2>\n"
            + "          <img class=\"portal-img\" src=\"/images/student_portal.png\" alt=\"Student Portal\">\n"
            + "          <div class=\"portal-desc\">View semester &amp; mid marks, attendance and fee dues</div>\n"
            + "          <button class=\"btn student\" onclick=\"showLogin('STUDENT','Student','#1565C0')\">Student Login</button>\n"
            + "        </div>\n"
            + "        <div class=\"portal-card teacher\">\n"
            + "          <div class=\"badge-letter\">T</div>\n"
            + "          <h2>Teacher Portal</h2>\n"
            + "          <img class=\"portal-img\" src=\"/images/teacher_portal.png\" alt=\"Teacher Portal\">\n"
            + "          <div class=\"portal-desc\">Enter marks &amp; attendance, generate class summaries</div>\n"
            + "          <button class=\"btn teacher\" onclick=\"showLogin('TEACHER','Teacher','#00796B')\">Teacher Login</button>\n"
            + "        </div>\n"
            + "        <div class=\"portal-card mgmt\">\n"
            + "          <div class=\"badge-letter\">M</div>\n"
            + "          <h2>Management Portal</h2>\n"
            + "          <img class=\"portal-img\" src=\"/images/management_portal.png\" alt=\"Management Portal\">\n"
            + "          <div class=\"portal-desc\">Track student progress, fee collection and dues</div>\n"
            + "          <button class=\"btn mgmt\" onclick=\"showLogin('MANAGEMENT','Management','#6A1B9A')\">Management Login</button>\n"
            + "        </div>\n"
            + "      </div>\n"
            + "    </div>\n"
            + "    <div class=\"footer\">Pure Java | Built-in JDK HttpServer &amp; Swing UI | File-based storage (data/*.txt)</div>`;\n"
            + "}\n"
            + "\n"
            + "function showLogin(role, title, color){\n"
            + "  const hint = role==='STUDENT' ? 'Demo: S101 / pass101 ... S106 / pass106' : role==='TEACHER' ? 'Demo: teacher / teach123' : 'Demo: admin / admin123';\n"
            + "  app.innerHTML = `\n"
            + "    <div class=\"login-box\">\n"
            + "      <div class=\"login-top\" style=\"background:${color}\"><h2 style=\"margin:0\">${title} Login</h2><p style=\"margin:4px 0 0;opacity:.85\">University ERP System</p></div>\n"
            + "      <form class=\"login-body\" onsubmit=\"doLogin(event,'${role}','${color}')\">\n"
            + "        <div><label>${role==='STUDENT'?'Student ID':'Username'}</label><input id=\"lu\" required></div>\n"
            + "        <div><label>Password</label><input id=\"lp\" type=\"password\" required></div>\n"
            + "        <div id=\"lerr\" class=\"err\"></div>\n"
            + "        <button class=\"btn\" style=\"background:${color}\" type=\"submit\">Login</button>\n"
            + "        <button class=\"btn secondary\" type=\"button\" onclick=\"showPortals()\">&lt; Back to portals</button>\n"
            + "        <div style=\"text-align:center;color:#64748B;font-size:12px\">${hint}</div>\n"
            + "      </form>\n"
            + "    </div>`;\n"
            + "}\n"
            + "\n"
            + "async function doLogin(e, role, color){\n"
            + "  e.preventDefault();\n"
            + "  const body = new URLSearchParams({username:lu.value, password:lp.value, role});\n"
            + "  const r = await fetch('/api/login', {method:'POST', body});\n"
            + "  const d = await r.json();\n"
            + "  if(!d.ok){ lerr.textContent = d.error; return; }\n"
            + "  session = d;\n"
            + "  if(role==='STUDENT') loadStudent();\n"
            + "  else if(role==='TEACHER') loadTeacher();\n"
            + "  else loadMgmt();\n"
            + "}\n"
            + "\n"
            + "function topBar(title, color){\n"
            + "  return `<div class=\"header\" style=\"background:${color}\"><div><h1>University ERP | ${title} Portal</h1></div><div><strong>Welcome, ${session.displayName}</strong> &nbsp; <button class=\"btn danger\" onclick=\"showPortals()\">Logout</button></div></div>`;\n"
            + "}\n"
            + "\n"
            + "async function loadStudent(){\n"
            + "  const d = await (await fetch('/api/student?id=' + encodeURIComponent(session.refId))).json();\n"
            + "  const s = d.student;\n"
            + "  const sems = [...new Set(d.marks.map(m => m.semester))];\n"
            + "  app.innerHTML = topBar('Student', '#1565C0') + `\n"
            + "    <div class=\"container\">\n"
            + "      <div class=\"stats\">\n"
            + "        <div class=\"stat\"><div class=\"k\">Current Semester</div><div class=\"v\">${s.sem}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">CGPA</div><div class=\"v\">${d.cgpa}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Overall Attendance</div><div class=\"v ${d.attendancePct>=75?'good':'bad'}\">${d.attendancePct}%</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Total Fee Due</div><div class=\"v ${d.totalDue>0?'bad':'good'}\">${money(d.totalDue)}</div></div>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Profile &amp; Status</h3>\n"
            + "        <p><strong>ID:</strong> ${s.id} | <strong>Name:</strong> ${s.name} | <strong>Dept:</strong> ${s.dept} | <strong>Email:</strong> ${s.email} | <strong>Status:</strong> <span class=\"${badgeClass(d.status)}\">${d.status}</span></p>\n"
            + "        <p class=\"${d.concerns.length?'bad':'good'}\">${d.concerns.length ? 'Attention: ' + d.concerns.join(', ') : 'No pending issues. Keep it up!'}</p>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Semester Marks (Mid /30 + End Sem /70)</h3>\n"
            + "        <table><thead><tr><th>Sem</th><th>Subject</th><th>Mid (/30)</th><th>End Sem (/70)</th><th>Total</th><th>Grade</th><th>Result</th></tr></thead>\n"
            + "        <tbody>${d.marks.map(m=>`<tr><td>${m.semester}</td><td>${m.subject}</td><td>${m.mid}</td><td>${m.endSem}</td><td>${m.total}</td><td class=\"${badgeClass(m.grade)}\">${m.grade}</td><td class=\"${m.pass?'good':'bad'}\">${m.pass?'Pass':'Fail'}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Attendance Per Semester</h3>\n"
            + "        <table><thead><tr><th>Semester</th><th>Held</th><th>Attended</th><th>Percentage</th><th>Status</th></tr></thead>\n"
            + "        <tbody>${d.attendance.map(a=>`<tr><td>${a.semester}</td><td>${a.total}</td><td>${a.attended}</td><td>${a.percent}%</td><td class=\"${badgeClass(a.status)}\">${a.status}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Fee Dues Per Semester</h3>\n"
            + "        <table><thead><tr><th>Semester</th><th>Total Fee</th><th>Paid</th><th>Due</th><th>Status</th></tr></thead>\n"
            + "        <tbody>${d.fees.map(f=>`<tr><td>${f.semester}</td><td>${money(f.totalFee)}</td><td>${money(f.paid)}</td><td>${money(f.due)}</td><td class=\"${badgeClass(f.status)}\">${f.status}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "    </div>`;\n"
            + "}\n"
            + "\n"
            + "async function loadTeacher(dept='ALL', sem='0'){\n"
            + "  const d = await (await fetch('/api/teacher/summary?dept='+encodeURIComponent(dept)+'&sem='+sem)).json();\n"
            + "  const stuOpts = d.allStudents.map(s=>`<option value=\"${s.id}\">${s.id} - ${s.name} (Sem ${s.sem})</option>`).join('');\n"
            + "  app.innerHTML = topBar('Teacher', '#00796B') + `\n"
            + "    <div class=\"container\">\n"
            + "      <div class=\"stats\">\n"
            + "        <div class=\"stat\"><div class=\"k\">Students</div><div class=\"v\">${d.count}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Class Average</div><div class=\"v\">${d.classAvg}%</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Top Performer</div><div class=\"v\" style=\"font-size:17px\">${d.topPerformer}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Students At Risk</div><div class=\"v bad\">${d.atRisk}</div></div>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Add / Update Student Marks</h3>\n"
            + "        <form class=\"row-form\" onsubmit=\"saveMark(event)\">\n"
            + "          <div><label>Student</label><select id=\"msid\">${stuOpts}</select></div>\n"
            + "          <div><label>Semester</label><input id=\"msem\" type=\"number\" min=\"1\" max=\"8\" value=\"1\" required></div>\n"
            + "          <div><label>Subject</label><input id=\"msub\" placeholder=\"e.g. Data Structures\" required></div>\n"
            + "          <div><label>Mid (0-30)</label><input id=\"mmid\" type=\"number\" min=\"0\" max=\"30\" required></div>\n"
            + "          <div><label>End Sem (0-70)</label><input id=\"mend\" type=\"number\" min=\"0\" max=\"70\" required></div>\n"
            + "          <div><button class=\"btn teacher\" type=\"submit\">Save Marks</button></div>\n"
            + "        </form><div id=\"mmsg\" style=\"margin-top:8px\"></div>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Class Summary</h3>\n"
            + "        <div style=\"display:flex;gap:10px;margin-bottom:12px;flex-wrap:wrap\">\n"
            + "          <select style=\"width:auto\" onchange=\"loadTeacher(this.value, '${sem}')\">\n"
            + "            <option value=\"ALL\">All Departments</option>\n"
            + "            ${d.departments.map(x=>`<option value=\"${x}\" ${x===dept?'selected':''}>${x}</option>`).join('')}\n"
            + "          </select>\n"
            + "          <select style=\"width:auto\" onchange=\"loadTeacher('${dept}', this.value)\">\n"
            + "            <option value=\"0\">All Semesters</option>\n"
            + "            ${[1,2,3,4,5,6,7,8].map(x=>`<option value=\"${x}\" ${String(x)===String(sem)?'selected':''}>Semester ${x}</option>`).join('')}\n"
            + "          </select>\n"
            + "        </div>\n"
            + "        <table><thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Sem</th><th>Avg Mid</th><th>Avg End</th><th>Overall %</th><th>CGPA</th><th>Att %</th><th>Backlogs</th><th>Status</th></tr></thead>\n"
            + "        <tbody>${d.students.map(s=>`<tr><td>${s.id}</td><td>${s.name}</td><td>${s.dept}</td><td>${s.sem}</td><td>${s.avgMid}</td><td>${s.avgEnd}</td><td>${s.overall}%</td><td>${s.cgpa}</td><td>${s.att}%</td><td>${s.backlogs}</td><td class=\"${badgeClass(s.status)}\">${s.status}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Subject-wise Analysis</h3>\n"
            + "        <table><thead><tr><th>Sem</th><th>Subject</th><th>Students</th><th>Average</th><th>Highest</th><th>Lowest</th><th>Pass %</th></tr></thead>\n"
            + "        <tbody>${d.subjects.map(s=>`<tr><td>${s.sem}</td><td>${s.subject}</td><td>${s.count}</td><td>${s.avg}</td><td>${s.max}</td><td>${s.min}</td><td>${s.passPct}%</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "    </div>`;\n"
            + "}\n"
            + "\n"
            + "async function saveMark(e){\n"
            + "  e.preventDefault();\n"
            + "  const body = new URLSearchParams({studentId:msid.value, semester:msem.value, subject:msub.value, mid:mmid.value, endSem:mend.value});\n"
            + "  const r = await fetch('/api/teacher/mark', {method:'POST', body});\n"
            + "  const d = await r.json();\n"
            + "  if(!d.ok){ mmsg.className='err'; mmsg.textContent=d.error; return; }\n"
            + "  loadTeacher();\n"
            + "}\n"
            + "\n"
            + "async function loadMgmt(){\n"
            + "  const d = await (await fetch('/api/management/overview')).json();\n"
            + "  app.innerHTML = topBar('Management', '#6A1B9A') + `\n"
            + "    <div class=\"container\">\n"
            + "      <div class=\"stats\">\n"
            + "        <div class=\"stat\"><div class=\"k\">Total Students</div><div class=\"v\">${d.totalStudents}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Average CGPA</div><div class=\"v\">${d.avgCgpa}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Students At Risk</div><div class=\"v bad\">${d.atRisk}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Fees Collected</div><div class=\"v good\">${money(d.collected)}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Outstanding Dues</div><div class=\"v bad\">${money(d.due)}</div></div>\n"
            + "        <div class=\"stat\"><div class=\"k\">Students With Dues</div><div class=\"v warn\">${d.defaulters}</div></div>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Department-wise Overview</h3>\n"
            + "        <table><thead><tr><th>Department</th><th>Students</th><th>Avg CGPA</th><th>Avg Att %</th><th>Collected</th><th>Outstanding</th><th>At Risk</th></tr></thead>\n"
            + "        <tbody>${d.departments.map(x=>`<tr><td>${x.dept}</td><td>${x.students}</td><td>${x.avgCgpa}</td><td>${x.avgAtt}%</td><td>${money(x.collected)}</td><td>${money(x.due)}</td><td class=\"${x.atRisk>0?'bad':''}\">${x.atRisk}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Students Needing Attention</h3>\n"
            + "        <table><thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Sem</th><th>Concerns</th></tr></thead>\n"
            + "        <tbody>${d.attention.map(x=>`<tr><td>${x.id}</td><td>${x.name}</td><td>${x.dept}</td><td>${x.sem}</td><td class=\"bad\">${x.concerns}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Student Progress Tracker</h3>\n"
            + "        <table><thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Sem</th><th>CGPA</th><th>Overall %</th><th>Att %</th><th>Backlogs</th><th>Fee Due</th><th>Status</th></tr></thead>\n"
            + "        <tbody>${d.progress.map(s=>`<tr><td>${s.id}</td><td>${s.name}</td><td>${s.dept}</td><td>${s.sem}</td><td>${s.cgpa}</td><td>${s.overall}%</td><td>${s.att}%</td><td>${s.backlogs}</td><td>${money(s.due)}</td><td class=\"${badgeClass(s.status)}\">${s.status}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "      <div class=\"panel\"><h3>Fee Dues Ledger</h3>\n"
            + "        <table><thead><tr><th>ID</th><th>Name</th><th>Dept</th><th>Sem</th><th>Total Fee</th><th>Paid</th><th>Due</th><th>Status</th><th>Action</th></tr></thead>\n"
            + "        <tbody>${d.fees.map(f=>`<tr><td>${f.id}</td><td>${f.name}</td><td>${f.dept}</td><td>${f.sem}</td><td>${money(f.totalFee)}</td><td>${money(f.paid)}</td><td>${money(f.due)}</td><td class=\"${badgeClass(f.status)}\">${f.status}</td><td>${f.due>0?`<button class=\"btn success\" onclick=\"payFee('${f.id}',${f.sem},${f.due})\">Clear Due</button>`:'-'}</td></tr>`).join('')}</tbody></table>\n"
            + "      </div>\n"
            + "    </div>`;\n"
            + "}\n"
            + "\n"
            + "async function payFee(id, sem, due){\n"
            + "  const amt = prompt('Enter payment amount for ' + id + ' (Sem ' + sem + '), max ' + due + ':', due);\n"
            + "  if(!amt) return;\n"
            + "  const r = await fetch('/api/management/fee/pay', {method:'POST', body:new URLSearchParams({studentId:id, semester:sem, amount:amt})});\n"
            + "  const d = await r.json();\n"
            + "  if(!d.ok) alert(d.error);\n"
            + "  else loadMgmt();\n"
            + "}\n"
            + "\n"
            + "showPortals();\n"
            + "</script>\n"
            + "</body>\n"
            + "</html>\n";
}
