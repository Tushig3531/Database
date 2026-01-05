package luther;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseR implements AutoCloseable {

    private final Connection conn;

    public DatabaseR() throws Exception {
        this.conn = DriverManager.getConnection("jdbc:sqlite:" + DatabaseConfig.DB_PATH);
        conn.createStatement().execute("PRAGMA foreign_keys = ON");
    }

    @Override
    public void close() throws Exception {
        conn.close();
    }

    public List<Departments> getAllDepartments() throws Exception {
        String sql = "SELECT department_id, name, chair_faculty_id, office_location_id, phone, email " +
                     "FROM DEPARTMENT ORDER BY name";
        List<Departments> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Departments d = new Departments();
                d.setDepartmentId(rs.getInt("department_id"));
                d.setName(rs.getString("name"));
                int chairId = rs.getInt("chair_faculty_id");
                d.setChairFacultyId(rs.wasNull() ? null : chairId);
                int officeLocId = rs.getInt("office_location_id");
                d.setOfficeLocationId(rs.wasNull() ? null : officeLocId);
                d.setPhone(rs.getString("phone"));
                d.setEmail(rs.getString("email"));
                result.add(d);
            }
        }
        return result;
    }

    public List<Faculty> getFacultyByDepartment(int deptId) throws Exception {
        String sql = """
            SELECT faculty_id, first_name, last_name, title, email, phone,
                   department_id, office_location_id, start_date, end_date
            FROM FACULTY
            WHERE department_id = ?
            ORDER BY last_name, first_name
            """;
        List<Faculty> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Faculty f = new Faculty();
                    f.setFacultyId(rs.getInt("faculty_id"));
                    f.setFirstName(rs.getString("first_name"));
                    f.setLastName(rs.getString("last_name"));
                    f.setTitle(rs.getString("title"));
                    f.setEmail(rs.getString("email"));
                    f.setPhone(rs.getString("phone"));
                    int dep = rs.getInt("department_id");
                    f.setDepartmentId(rs.wasNull() ? null : dep);
                    int officeLoc = rs.getInt("office_location_id");
                    f.setOfficeLocationId(rs.wasNull() ? null : officeLoc);
                    f.setStartDate(rs.getString("start_date"));
                    f.setEndDate(rs.getString("end_date"));
                    result.add(f);
                }
            }
        }
        return result;
    }

    public Faculty findDepartmentHead(int deptId) throws Exception {
        String sql = """
            SELECT f.*
            FROM FACULTY f
            WHERE f.department_id = ?
              AND (
                    f.title LIKE '%Dept. Head%'
                 OR f.title LIKE '%Department Head%'
                 OR f.title LIKE '%Dept Head%'
                 OR f.title LIKE '%Dept. Head%'
                 OR f.title LIKE '%Department Head%'
              )
            LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Faculty f = new Faculty();
                    f.setFacultyId(rs.getInt("faculty_id"));
                    f.setFirstName(rs.getString("first_name"));
                    f.setLastName(rs.getString("last_name"));
                    f.setTitle(rs.getString("title"));
                    f.setEmail(rs.getString("email"));
                    f.setPhone(rs.getString("phone"));
                    int dep = rs.getInt("department_id");
                    f.setDepartmentId(rs.wasNull() ? null : dep);
                    int officeLoc = rs.getInt("office_location_id");
                    f.setOfficeLocationId(rs.wasNull() ? null : officeLoc);
                    f.setStartDate(rs.getString("start_date"));
                    f.setEndDate(rs.getString("end_date"));
                    return f;
                }
            }
        }
        return null;
    }

    public List<Courses> getCoursesByDepartment(int deptId) throws Exception {
        String sql = """
            SELECT course_id, department_id, course_number, title, credits, abbreviation
            FROM COURSE
            WHERE department_id = ?
            ORDER BY course_number
            """;
        List<Courses> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Courses c = new Courses();
                    c.setCourseId(rs.getInt("course_id"));
                    c.setDepartmentId(rs.getInt("department_id"));
                    c.setCourseNumber(rs.getString("course_number"));
                    c.setTitle(rs.getString("title"));
                    c.setCredits(rs.getInt("credits"));
                    c.setAbbreviation(rs.getString("abbreviation"));
                    result.add(c);
                }
            }
        }
        return result;
    }

    public static class TranscriptRow {
        public final String term;
        public final int year;
        public final String courseNumber;
        public final String title;
        public final int credits;
        public final String grade;

        public TranscriptRow(String term, int year, String courseNumber,
                             String title, int credits, String grade) {
            this.term = term;
            this.year = year;
            this.courseNumber = courseNumber;
            this.title = title;
            this.credits = credits;
            this.grade = grade;
        }
    }

    public List<TranscriptRow> getTranscriptRows(int studentId) throws Exception {
        String sql = """
            SELECT term, year, course_number, title, credits, grade
            FROM TRANSCRIPT
            WHERE student_id = ?
            ORDER BY year, term, course_number
            """;
        List<TranscriptRow> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new TranscriptRow(
                            rs.getString("term"),
                            rs.getInt("year"),
                            rs.getString("course_number"),
                            rs.getString("title"),
                            rs.getInt("credits"),
                            rs.getString("grade")
                    ));
                }
            }
        }
        return result;
    }
}
