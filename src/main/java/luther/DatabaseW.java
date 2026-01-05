package luther;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.List;

public class DatabaseW implements AutoCloseable {

    private final Connection conn;

    public DatabaseW() throws Exception {
        this.conn = DriverManager.getConnection("jdbc:sqlite:" + DatabaseConfig.DB_PATH);
        conn.createStatement().execute("PRAGMA foreign_keys = ON");
    }

    @Override
    public void close() throws Exception {
        if (conn != null) conn.close();
    }

    public void insertLocations(List<Buildings> locs) throws Exception {
        String sql = "INSERT INTO LOCATION(location_id, building, room, capacity) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Buildings l : locs) {
                ps.setInt(1, l.getLocationId());
                ps.setString(2, l.getBuilding());
                ps.setString(3, l.getRoom());
                if (l.getCapacity() == null) ps.setNull(4, Types.INTEGER);
                else ps.setInt(4, l.getCapacity());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertDepartments(List<Departments> depts) throws Exception {
        String sql = "INSERT INTO DEPARTMENT(department_id, name, chair_faculty_id, office_location_id, phone, email) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Departments d : depts) {
                ps.setInt(1, d.getDepartmentId());
                ps.setString(2, d.getName());
                if (d.getChairFacultyId() == null) ps.setNull(3, Types.INTEGER);
                else ps.setInt(3, d.getChairFacultyId());
                if (d.getOfficeLocationId() == null) ps.setNull(4, Types.INTEGER);
                else ps.setInt(4, d.getOfficeLocationId());
                ps.setString(5, d.getPhone());
                ps.setString(6, d.getEmail());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertFaculty(List<Faculty> faculty) throws Exception {
        String sql = "INSERT INTO FACULTY(faculty_id, first_name, last_name, title, email, phone, " +
                     "department_id, office_location_id, start_date, end_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Faculty f : faculty) {
                ps.setInt(1, f.getFacultyId());
                ps.setString(2, f.getFirstName());
                ps.setString(3, f.getLastName());
                ps.setString(4, f.getTitle());
                ps.setString(5, f.getEmail());
                ps.setString(6, f.getPhone());
                if (f.getDepartmentId() == null) ps.setNull(7, Types.INTEGER);
                else ps.setInt(7, f.getDepartmentId());
                if (f.getOfficeLocationId() == null) ps.setNull(8, Types.INTEGER);
                else ps.setInt(8, f.getOfficeLocationId());
                if (f.getStartDate() == null) ps.setNull(9, Types.VARCHAR);
                else ps.setString(9, f.getStartDate());
                if (f.getEndDate() == null) ps.setNull(10, Types.VARCHAR);
                else ps.setString(10, f.getEndDate());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertMajors(List<Major> majors) throws Exception {
        String sql = "INSERT INTO MAJOR(major_id, name, department_id, program_code, offers_major, offers_minor) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Major m : majors) {
                ps.setInt(1, m.getMajorId());
                ps.setString(2, m.getName());
                if (m.getDepartmentId() == null) ps.setNull(3, Types.INTEGER);
                else ps.setInt(3, m.getDepartmentId());
                ps.setString(4, m.getProgramCode());
                ps.setInt(5, m.isOffersMajor() ? 1 : 0);
                ps.setInt(6, m.isOffersMinor() ? 1 : 0);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertStudents(List<Student> students) throws Exception {
        String sql = "INSERT INTO STUDENT(student_id, first_name, last_name, email, major_id, entry_year, grad_year, gpa) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Student s : students) {
                ps.setInt(1, s.getStudentId());
                ps.setString(2, s.getFirstName());
                ps.setString(3, s.getLastName());
                ps.setString(4, s.getEmail());
                if (s.getMajorId() == null) ps.setNull(5, Types.INTEGER);
                else ps.setInt(5, s.getMajorId());
                if (s.getEntryYear() == null) ps.setNull(6, Types.INTEGER);
                else ps.setInt(6, s.getEntryYear());
                if (s.getGradYear() == null) ps.setNull(7, Types.INTEGER);
                else ps.setInt(7, s.getGradYear());
                if (s.getGpa() == null) ps.setNull(8, Types.REAL);
                else ps.setDouble(8, s.getGpa());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertCourses(List<Courses> courses) throws Exception {
        String sql = "INSERT INTO COURSE(course_id, department_id, course_number, title, credits, abbreviation) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Courses c : courses) {
                ps.setInt(1, c.getCourseId());
                ps.setInt(2, c.getDepartmentId());
                ps.setString(3, c.getCourseNumber());
                ps.setString(4, c.getTitle());
                ps.setInt(5, c.getCredits());
                if (c.getAbbreviation() == null || c.getAbbreviation().isBlank())
                    ps.setNull(6, Types.VARCHAR);
                else
                    ps.setString(6, c.getAbbreviation());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertSections(List<Section> sections) throws Exception {
        String sql = "INSERT INTO SECTION(section_id, course_id, section_number, faculty_id, semester_id, location_id, max_enrollment) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Section se : sections) {
                ps.setInt(1, se.getSectionId());
                ps.setInt(2, se.getCourseId());
                ps.setString(3, se.getSectionNumber());
                ps.setInt(4, se.getFacultyId());
                ps.setInt(5, se.getSemesterId());
                if (se.getLocationId() == null) ps.setNull(6, Types.INTEGER);
                else ps.setInt(6, se.getLocationId());
                if (se.getMaxEnrollment() == null) ps.setNull(7, Types.INTEGER);
                else ps.setInt(7, se.getMaxEnrollment());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void insertEnrollment(List<Enroll> enrollments) throws Exception {
        String sql = "INSERT INTO ENROLLMENT(enroll_id, student_id, section_id, grade) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Enroll e : enrollments) {
                ps.setInt(1, e.getEnrollId());
                ps.setInt(2, e.getStudentId());
                ps.setInt(3, e.getSectionId());
                if (e.getGrade() == null) ps.setNull(4, Types.VARCHAR);
                else ps.setString(4, e.getGrade());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
