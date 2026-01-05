package luther;

import java.util.*;

public class SectionAndEnrollmentGenerator {

    private final Random random = new Random();

    public List<Section> generateSections(List<Courses> courses,
                                          List<Faculty> faculty,
                                          Map<Integer, Integer> deptToOfficeLoc,
                                          int semesterId) {

        Map<Integer, List<Faculty>> facByDept = new HashMap<>();
        for (Faculty f : faculty) {
            Integer d = f.getDepartmentId();
            if (d == null) continue;
            facByDept.computeIfAbsent(d, k -> new ArrayList<>()).add(f);
        }

        List<Section> sections = new ArrayList<>();
        int nextSectionId = 1;

        for (Courses c : courses) {
            int numSections = 1 + random.nextInt(2);
            for (int n = 1; n <= numSections; n++) {
                Section se = new Section();
                se.setSectionId(nextSectionId++);
                se.setCourseId(c.getCourseId());
                se.setSectionNumber(String.format("%02d", n));

                List<Faculty> list = facByDept.get(c.getDepartmentId());
                Faculty chosen;
                if (list != null && !list.isEmpty()) {
                    chosen = list.get(random.nextInt(list.size()));
                } else if (!faculty.isEmpty()) {
                    chosen = faculty.get(random.nextInt(faculty.size()));
                } else {
                    continue;
                }
                se.setFacultyId(chosen.getFacultyId());
                se.setSemesterId(semesterId);

                Integer loc = deptToOfficeLoc.get(c.getDepartmentId());
                se.setLocationId(loc);
                se.setMaxEnrollment(35);

                sections.add(se);
            }
        }
        return sections;
    }

    public List<Enroll> generateEnrollment(List<Section> sections,
                                           List<Student> students,
                                           Map<Integer, Courses> courseById) {

        List<Enroll> enrollments = new ArrayList<>();
        Map<Integer, Integer> sectionEnrollCount = new HashMap<>();
        int nextEnrollId = 1;

        String[] grades = {"A", "A-", "B+", "B", "B-", "C+", "C", "D+", "D", "F", null};

        Map<Integer, Integer> creditsByCourse = new HashMap<>();
        for (Courses c : courseById.values()) {
            int cr = c.getCredits();
            if (cr <= 0) cr = 4;
            creditsByCourse.put(c.getCourseId(), cr);
        }

        for (Student s : students) {
            int sid = s.getStudentId();
            int targetCredits = 12 + random.nextInt(5);
            int currentCredits = 0;

            List<Section> shuffled = new ArrayList<>(sections);
            Collections.shuffle(shuffled, random);

            for (Section se : shuffled) {
                if (currentCredits >= targetCredits) break;

                int secId = se.getSectionId();
                int enrolledInSection = sectionEnrollCount.getOrDefault(secId, 0);

                int max = (se.getMaxEnrollment() != null) ? se.getMaxEnrollment() : 9999;
                if (enrolledInSection >= max) continue;

                int courseId = se.getCourseId();
                int courseCredits = creditsByCourse.getOrDefault(courseId, 4);

                if (currentCredits + courseCredits > 20) continue;

                if (random.nextDouble() < 0.4) continue;

                Enroll e = new Enroll();
                e.setEnrollId(nextEnrollId++);
                e.setStudentId(sid);
                e.setSectionId(secId);
                String g = grades[random.nextInt(grades.length)];
                e.setGrade(g);

                enrollments.add(e);

                sectionEnrollCount.put(secId, enrolledInSection + 1);
                currentCredits += courseCredits;
            }
        }

        return enrollments;
    }
}
