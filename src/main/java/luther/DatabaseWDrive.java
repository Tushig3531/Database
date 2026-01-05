package luther;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseWDrive {

    public static void main(String[] args) {
        try {
            SchemaCreator schemaCreator = new SchemaCreator();
            schemaCreator.createSchema();

            DataLoader loader = new DataLoader();
            DataLoader.LoadResult data = loader.loadAll();

            StudentGenerator studentGen = new StudentGenerator();
            List<Student> students = studentGen.generateStudents(800, data.majors);

            Map<Integer, Courses> courseById = new HashMap<>();
            for (Courses c : data.courses) {
                courseById.put(c.getCourseId(), c);
            }

            SectionAndEnrollmentGenerator seg = new SectionAndEnrollmentGenerator();
            List<Enroll> enrollments =
                    seg.generateEnrollment(data.sections, students, courseById);

            try (DatabaseW writer = new DatabaseW()) {
                writer.insertLocations(data.locations);
                writer.insertDepartments(data.departments);
                writer.insertFaculty(data.faculty);
                writer.insertMajors(data.majors);
                writer.insertStudents(students);
                writer.insertCourses(data.courses);
                writer.insertSections(data.sections);
                writer.insertEnrollment(enrollments);
            }

            System.out.println("Database created at " + DatabaseConfig.DB_PATH);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
