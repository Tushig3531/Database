package luther;

import com.github.javafaker.Faker;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class StudentGenerator {

    private final Faker faker = new Faker();
    private final Random random = new Random();
    private int nextId = 1;

    public List<Student> generateStudents(int count, List<Major> majors) {
        List<Student> students   = new ArrayList<>();
        Set<String> usedEmails   = new HashSet<>();
        List<Major> majorChoices = new ArrayList<>();
        if (majors != null) {
            for (Major m : majors) {
                if (m.isOffersMajor()) {
                    majorChoices.add(m);
                }
            }
        }

        for (int i = 0; i < count; i++) {
            Student s = new Student();
            int id = nextId++;
            s.setStudentId(id);


            String firstName = faker.name().firstName();
            String lastName  = faker.name().lastName();
            s.setFirstName(firstName);
            s.setLastName(lastName);

            String base = (firstName.substring(0, 1) + lastName)
                    .toLowerCase()
                    .replaceAll("[^a-z]", "");
            if (base.isEmpty()) {
                base = "student";
            }

            String email;
            int suffix = 1;
            do {
                email = base + suffix + "@luther.edu";
                suffix++;
            } while (usedEmails.contains(email));
            usedEmails.add(email);
            s.setEmail(email);


            Integer majorId = null;
            if (!majorChoices.isEmpty()) {
                Major m = majorChoices.get(random.nextInt(majorChoices.size()));
                majorId = m.getMajorId();
            }
            s.setMajorId(majorId);


            int entryYear = 2022 + random.nextInt(4); 
            s.setEntryYear(entryYear);
            s.setGradYear(entryYear + 4);

            double gpa = 2.0 + random.nextDouble() * 2.0;
            gpa = Math.round(gpa * 100.0) / 100.0;
            s.setGpa(gpa);

            students.add(s);
        }

        return students;
    }
}
