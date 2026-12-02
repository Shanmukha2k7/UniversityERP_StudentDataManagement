# University ERP (Pure Java + Swing + File Storage)

A desktop University ERP built only with the JDK. It needs no libraries and no SQL database. The UI is written in **Java Swing**, and all data is saved in **plain text files**.

## Run
- **Windows:** double-click `run.bat`. It compiles the code into `out/` and starts the app.
- **Linux/macOS:** `sh run.sh`
- **Manually:** `javac -d out src/erp/*.java src/erp/*/*.java` then `java -cp out erp.Main`

Requires JDK 8 or newer. The first time it runs, the app creates a `data/` folder with demo data.

## Login portals and demo credentials
| Portal | Username | Password |
|---|---|---|
| Student | `S101` … `S106` | `pass101` … `pass106` |
| Teacher | `teacher` / `teacher2` | `teach123` / `teach456` |
| Management | `admin` | `admin123` |

## Features
**Student**
- Overview with profile, CGPA, overall attendance, total dues and alerts
- Marks for each semester: Mid term (/30), End semester (/70), total, grade, pass/fail, SGPA
- Attendance for each semester with eligibility status (75% rule)
- Fee dues for each semester: billed, paid and due

**Teacher**
- Add, update or delete marks for any student, semester or subject (input is validated)
- Update attendance for each semester
- Class summary filtered by department and semester: average mid/end marks, overall %, CGPA, attendance, backlogs and status
- Subject-wise analysis: average, highest, lowest and pass %
- Export the summary as a text report to `data/reports/`

**Management**
- Dashboard: totals, average CGPA, at-risk count, fees collected and outstanding, department breakdown, list of students needing attention
- Student progress tracker with search, plus a detailed view per student (results and fees for each semester, all marks)
- Fee ledger: filter records, record payments, change fee amounts, export a dues report
- Manage students: register a new student (this also creates their login), promote to the next semester, reset a password, delete a student

**All roles:** change password and logout.

## Data files (`data/`, pipe `|` delimited)
| File | Format |
|---|---|
| users.txt | username\|password\|role\|displayName\|refId |
| students.txt | id\|name\|department\|semester\|email\|phone |
| marks.txt | studentId\|semester\|subject\|mid\|endSem |
| attendance.txt | studentId\|semester\|attended\|totalClasses |
| fees.txt | studentId\|semester\|totalFee\|paid |

To restore the demo data, delete the `data/` folder.

## Grading
Total = Mid (30) + End Sem (70). Grades and grade points: O ≥ 90 (10), A+ ≥ 80 (9), A ≥ 70 (8), B+ ≥ 60 (7), B ≥ 50 (6), C ≥ 40 (5), F < 40 (0).
SGPA is the average of the grade points in a semester. CGPA is the average of the SGPAs.

## Structure
```
src/erp/Main.java              entry point
src/erp/model/                 User, Student, MarkRecord, Attendance, FeeRecord
src/erp/data/DataStore.java    file persistence + demo data
src/erp/data/Analytics.java    SGPA/CGPA, attendance, dues, status
src/erp/ui/                    RoleSelectFrame, LoginFrame, BaseDashboard,
                               StudentDashboard, TeacherDashboard, ManagementDashboard, UIUtil
```
