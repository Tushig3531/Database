package luther;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class SchemaCreator {

    public void createSchema() throws Exception {
        DatabaseConfig.ensureDataDir();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + DatabaseConfig.DB_PATH);
             Statement st = conn.createStatement()) {

            st.execute("PRAGMA foreign_keys = OFF");

            st.executeUpdate("DROP TABLE IF EXISTS ENROLLMENT");
            st.executeUpdate("DROP TABLE IF EXISTS SECTION");
            st.executeUpdate("DROP TABLE IF EXISTS COURSE");
            st.executeUpdate("DROP TABLE IF EXISTS STUDENT");
            st.executeUpdate("DROP TABLE IF EXISTS FACULTY");
            st.executeUpdate("DROP TABLE IF EXISTS MAJOR");
            st.executeUpdate("DROP TABLE IF EXISTS DEPARTMENT");
            st.executeUpdate("DROP TABLE IF EXISTS LOCATION");
            st.executeUpdate("DROP TABLE IF EXISTS SEMESTER");

            st.executeUpdate("""
                CREATE TABLE SEMESTER (
                    semester_id  INTEGER PRIMARY KEY,
                    term         TEXT NOT NULL,
                    year         INTEGER NOT NULL,
                    start_date   TEXT,
                    end_date     TEXT,
                    UNIQUE(term, year)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE LOCATION (
                    location_id  INTEGER PRIMARY KEY,
                    building     TEXT NOT NULL,
                    room         TEXT NOT NULL,
                    capacity     INTEGER
                )
                """);

            st.executeUpdate("""
                CREATE TABLE DEPARTMENT (
                    department_id      INTEGER PRIMARY KEY,
                    name               TEXT NOT NULL UNIQUE,
                    chair_faculty_id   INTEGER,
                    office_location_id INTEGER,
                    phone              TEXT,
                    email              TEXT,
                    FOREIGN KEY (chair_faculty_id)   REFERENCES FACULTY(faculty_id),
                    FOREIGN KEY (office_location_id) REFERENCES LOCATION(location_id)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE FACULTY (
                    faculty_id         INTEGER PRIMARY KEY,
                    first_name         TEXT NOT NULL,
                    last_name          TEXT NOT NULL,
                    title              TEXT,
                    email              TEXT UNIQUE,
                    phone              TEXT,
                    department_id      INTEGER,
                    office_location_id INTEGER,
                    start_date         TEXT,
                    end_date           TEXT,
                    FOREIGN KEY (department_id)      REFERENCES DEPARTMENT(department_id),
                    FOREIGN KEY (office_location_id) REFERENCES LOCATION(location_id)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE MAJOR (
                    major_id      INTEGER PRIMARY KEY,
                    name          TEXT NOT NULL,
                    department_id INTEGER,
                    program_code  TEXT UNIQUE,
                    offers_major  INTEGER NOT NULL DEFAULT 1,
                    offers_minor  INTEGER NOT NULL DEFAULT 1,
                    FOREIGN KEY (department_id) REFERENCES DEPARTMENT(department_id)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE STUDENT (
                    student_id INTEGER PRIMARY KEY,
                    first_name TEXT NOT NULL,
                    last_name  TEXT NOT NULL,
                    email      TEXT UNIQUE,
                    major_id   INTEGER,
                    entry_year INTEGER,
                    grad_year  INTEGER,
                    gpa        REAL,
                    FOREIGN KEY (major_id) REFERENCES MAJOR(major_id)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE COURSE (
                    course_id     INTEGER PRIMARY KEY,
                    department_id INTEGER NOT NULL,
                    course_number TEXT NOT NULL,
                    title         TEXT NOT NULL,
                    credits       INTEGER NOT NULL,
                    abbreviation  TEXT,
                    FOREIGN KEY (department_id) REFERENCES DEPARTMENT(department_id),
                    UNIQUE (department_id, course_number)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE SECTION (
                    section_id     INTEGER PRIMARY KEY,
                    course_id      INTEGER NOT NULL,
                    section_number TEXT NOT NULL,
                    faculty_id     INTEGER NOT NULL,
                    semester_id    INTEGER NOT NULL,
                    location_id    INTEGER,
                    max_enrollment INTEGER,
                    FOREIGN KEY (course_id)   REFERENCES COURSE(course_id),
                    FOREIGN KEY (faculty_id)  REFERENCES FACULTY(faculty_id),
                    FOREIGN KEY (semester_id) REFERENCES SEMESTER(semester_id),
                    FOREIGN KEY (location_id) REFERENCES LOCATION(location_id),
                    UNIQUE (course_id, semester_id, section_number)
                )
                """);

            st.executeUpdate("""
                CREATE TABLE ENROLLMENT (
                    enroll_id  INTEGER PRIMARY KEY,
                    student_id INTEGER NOT NULL,
                    section_id INTEGER NOT NULL,
                    grade      TEXT,
                    FOREIGN KEY (student_id) REFERENCES STUDENT(student_id),
                    FOREIGN KEY (section_id) REFERENCES SECTION(section_id),
                    UNIQUE (student_id, section_id)
                )
                """);

            st.execute("PRAGMA foreign_keys = ON");

            st.executeUpdate("DROP TRIGGER IF EXISTS trg_future_course_grade_null");
            st.executeUpdate("""
                CREATE TRIGGER trg_future_course_grade_null
                AFTER INSERT ON ENROLLMENT
                BEGIN
                    UPDATE ENROLLMENT
                    SET grade = NULL
                    WHERE enroll_id = NEW.enroll_id
                      AND EXISTS (
                          SELECT 1
                          FROM SECTION se
                          JOIN SEMESTER sem ON sem.semester_id = se.semester_id
                          WHERE se.section_id = NEW.section_id
                            AND date(sem.start_date) > date('now')
                      );
                END;
                """);

            st.executeUpdate("DROP TRIGGER IF EXISTS trg_major_delete_null_students");
            st.executeUpdate("""
                CREATE TRIGGER trg_major_delete_null_students
                AFTER DELETE ON MAJOR
                FOR EACH ROW
                BEGIN
                    UPDATE STUDENT
                    SET major_id = NULL
                    WHERE major_id = OLD.major_id;
                END;
                """);


            st.executeUpdate("DROP TRIGGER IF EXISTS trg_course_abbrev_default");
            st.executeUpdate("""
                CREATE TRIGGER trg_course_abbrev_default
                AFTER INSERT ON COURSE
                FOR EACH ROW
                WHEN NEW.abbreviation IS NULL
                BEGIN
                    UPDATE COURSE
                    SET abbreviation = substr(title, 1, 3)
                    WHERE course_id = NEW.course_id;
                END;
                """);

            st.executeUpdate("DROP VIEW IF EXISTS TRANSCRIPT");
            st.executeUpdate("""
                CREATE VIEW TRANSCRIPT AS
                SELECT
                    s.student_id,
                    s.first_name,
                    s.last_name,
                    sem.term,
                    sem.year,
                    c.course_number,
                    c.title,
                    c.credits,
                    e.grade
                FROM STUDENT s
                JOIN ENROLLMENT e ON e.student_id = s.student_id
                JOIN SECTION se   ON se.section_id = e.section_id
                JOIN COURSE c     ON c.course_id = se.course_id
                JOIN SEMESTER sem ON sem.semester_id = se.semester_id;
                """);

            st.executeUpdate("""
                INSERT INTO SEMESTER(semester_id, term, year, start_date, end_date) VALUES
                (1, 'Fall',  2025, '2025-09-01', '2025-12-20'),
                (2, 'J-Term',2026, '2026-01-05', '2026-01-31'),
                (3, 'Spring',2026, '2026-02-03', '2026-05-25'),
                (4, 'Summer',2026, '2026-06-01', '2026-08-15')
                """);
        }
    }
}
