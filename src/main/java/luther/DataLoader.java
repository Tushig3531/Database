package luther;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class DataLoader {

    public static class LoadResult {
        public final List<Departments> departments;
        public final List<Buildings> locations;
        public final List<Faculty> faculty;
        public final List<Major> majors;
        public final List<Courses> courses;
        public final List<Section> sections;
        public final Map<String,Integer> deptNameToId;
        public final Map<String,Integer> locKeyToId;

        public LoadResult(List<Departments> departments,
                          List<Buildings> locations,
                          List<Faculty> faculty,
                          List<Major> majors,
                          List<Courses> courses,
                          List<Section> sections,
                          Map<String,Integer> deptNameToId,
                          Map<String,Integer> locKeyToId) {
            this.departments = departments;
            this.locations = locations;
            this.faculty = faculty;
            this.majors = majors;
            this.courses = courses;
            this.sections = sections;
            this.deptNameToId = deptNameToId;
            this.locKeyToId = locKeyToId;
        }
    }

    private static final Map<String,String> SUBJECT_TO_DEPT = new HashMap<>();
    static {
        SUBJECT_TO_DEPT.put("BIO",   "Biology");
        SUBJECT_TO_DEPT.put("CHEM",  "Chemistry");
        SUBJECT_TO_DEPT.put("CS",    "Computer Science");
        SUBJECT_TO_DEPT.put("MATH",  "Mathematics");
        SUBJECT_TO_DEPT.put("MUS",   "Music");
        SUBJECT_TO_DEPT.put("NURS",  "Nursing");
        SUBJECT_TO_DEPT.put("POLS",  "Political Science");
        SUBJECT_TO_DEPT.put("PSYC",  "Psychology");
        SUBJECT_TO_DEPT.put("REL",   "Religion");
        SUBJECT_TO_DEPT.put("SPAN",  "Modern Languages and Cultures");
        SUBJECT_TO_DEPT.put("FREN",  "Modern Languages and Cultures");
        SUBJECT_TO_DEPT.put("GER",   "Modern Languages and Cultures");
        SUBJECT_TO_DEPT.put("NORST", "Modern Languages and Cultures");
        SUBJECT_TO_DEPT.put("DAN",   "Visual and Performing Arts");
        SUBJECT_TO_DEPT.put("THE",   "Visual and Performing Arts");
        SUBJECT_TO_DEPT.put("ART",   "Visual and Performing Arts");
        SUBJECT_TO_DEPT.put("ARTH",  "Visual and Performing Arts");
        SUBJECT_TO_DEPT.put("COMS",  "Communication Studies");
        SUBJECT_TO_DEPT.put("JOUR",  "Communication Studies");
        SUBJECT_TO_DEPT.put("ENGL",  "English");
        SUBJECT_TO_DEPT.put("HIST",  "History");
        SUBJECT_TO_DEPT.put("ID",    "Identity Studies");
        SUBJECT_TO_DEPT.put("INTL",  "International Studies");
        SUBJECT_TO_DEPT.put("SOC",   "Sociology, Anthropology, and Social Work");
        SUBJECT_TO_DEPT.put("ANTH",  "Sociology, Anthropology, and Social Work");
        SUBJECT_TO_DEPT.put("SW",    "Sociology, Anthropology, and Social Work");
        SUBJECT_TO_DEPT.put("ES",    "Health and Exercise Science");
        SUBJECT_TO_DEPT.put("NEUR",  "Health and Exercise Science");
        SUBJECT_TO_DEPT.put("ENVS",  "Environmental Studies");
        SUBJECT_TO_DEPT.put("GH",    "Global Health");
        SUBJECT_TO_DEPT.put("ECON",  "Economics, Accounting, and Management");
        SUBJECT_TO_DEPT.put("ACCTG", "Economics, Accounting, and Management");
        SUBJECT_TO_DEPT.put("MGT",   "Economics, Accounting, and Management");
        SUBJECT_TO_DEPT.put("MKT",   "Economics, Accounting, and Management");
        SUBJECT_TO_DEPT.put("EDUC",  "Education");
        SUBJECT_TO_DEPT.put("ELED",  "Education");
        SUBJECT_TO_DEPT.put("PHIL",  "Philosophy");
        SUBJECT_TO_DEPT.put("PHYS",  "Physics");
        SUBJECT_TO_DEPT.put("VC",    "Visual Communication");
    }

    private static Integer mapSubjectToDepartmentId(String subject, Map<String,Integer> deptNameToId) {
        if (subject == null) return null;
        String subj = subject.trim().toUpperCase();
        String deptName = SUBJECT_TO_DEPT.get(subj);
        if (deptName != null) {
            Integer id = deptNameToId.get(deptName);
            if (id != null) return id;
        }
        return null;
    }

    private static int parseCreditsSafe(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.isEmpty() || t.equals("-")) return 0;
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Map<String,Integer> buildInstructorIndex(List<Faculty> faculty) {
        Map<String,Integer> idx = new HashMap<>();
        for (Faculty f : faculty) {
            String first = f.getFirstName();
            String last  = f.getLastName();
            if (first == null || last == null) continue;
            first = first.trim();
            last  = last.trim();
            if (first.isEmpty() || last.isEmpty()) continue;
            String key = (first.substring(0,1) + "." + last)
                    .toLowerCase()
                    .replace(" ", "");
            idx.put(key, f.getFacultyId());
        }
        return idx;
    }

    private static Integer findFacultyId(String instrField,
                                         Map<String,Integer> instrKeyToFacId,
                                         List<Faculty> faculty,
                                         Random rand) {
        if (instrField == null || instrField.isBlank()) {
            if (faculty.isEmpty()) return null;
            return faculty.get(rand.nextInt(faculty.size())).getFacultyId();
        }

        String[] parts = instrField.split("[/&]");
        String firstInstr = parts[0].trim();
        if (firstInstr.isEmpty()) {
            if (faculty.isEmpty()) return null;
            return faculty.get(rand.nextInt(faculty.size())).getFacultyId();
        }

        String key = firstInstr.toLowerCase().replace(" ", "");
        Integer id = instrKeyToFacId.get(key);
        if (id != null) return id;

        int dotIdx = firstInstr.indexOf('.');
        if (dotIdx > 0 && dotIdx < firstInstr.length() - 1) {
            String lastName = firstInstr.substring(dotIdx + 1).trim();
            for (Faculty f : faculty) {
                if (f.getLastName() != null &&
                    f.getLastName().equalsIgnoreCase(lastName)) {
                    return f.getFacultyId();
                }
            }
        }

        if (faculty.isEmpty()) return null;
        return faculty.get(rand.nextInt(faculty.size())).getFacultyId();
    }

    public LoadResult loadAll() throws Exception {
        Map<String,Integer> deptNameToId = new HashMap<>();
        Map<String,Integer> locKeyToId = new HashMap<>();
        List<Departments> departments = new ArrayList<>();
        List<Buildings> locations = new ArrayList<>();

        int nextDeptId = 1;
        int nextLocId = 1;

        Path deptFile = DatabaseConfig.path("departments.txt");
        List<String> lines = Files.readAllLines(deptFile);
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.equalsIgnoreCase("Departments")) {
                i++;
                continue;
            }

            String deptName   = line;
            String emailLine  = (i + 2 < lines.size()) ? lines.get(i + 2).trim() : "";
            String officeLine = (i + 3 < lines.size()) ? lines.get(i + 3).trim() : "";
            String phoneLine  = (i + 4 < lines.size()) ? lines.get(i + 4).trim() : "";
            i += 5;

            String[] br = CsvUtils.splitBuildingRoom(officeLine);
            String building = br[0];
            String room     = br[1];

            Integer officeLocationId = null;
            if (building != null && !building.isBlank()) {
                String key = building + "|" + room;
                officeLocationId = locKeyToId.get(key);
                if (officeLocationId == null) {
                    officeLocationId = nextLocId++;
                    locKeyToId.put(key, officeLocationId);
                    Buildings loc = new Buildings();
                    loc.setLocationId(officeLocationId);
                    loc.setBuilding(building);
                    loc.setRoom(room);
                    loc.setCapacity(null);
                    locations.add(loc);
                }
            }

            Departments dept = new Departments();
            int deptId = nextDeptId++;
            dept.setDepartmentId(deptId);
            dept.setName(deptName);
            dept.setEmail(CsvUtils.normalizeEmail(emailLine));
            dept.setPhone(phoneLine);
            dept.setOfficeLocationId(officeLocationId);
            dept.setChairFacultyId(null);
            departments.add(dept);
            deptNameToId.put(deptName, deptId);
        }

        if (!deptNameToId.containsKey("Other Staff")) {
            Departments other = new Departments();
            int otherDeptId = nextDeptId++;
            other.setDepartmentId(otherDeptId);
            other.setName("Other Staff");
            other.setEmail(null);
            other.setPhone(null);
            other.setOfficeLocationId(null);
            other.setChairFacultyId(null);
            departments.add(other);
            deptNameToId.put("Other Staff", otherDeptId);
        }

        List<Faculty> faculty = new ArrayList<>();
        Map<String,Faculty> facultyByEmail = new HashMap<>();

        Path facFile = DatabaseConfig.path("faculty_clean.csv");
        if (Files.exists(facFile)) {
            try (Stream<String> stream = Files.lines(facFile)) {
                Iterator<String> it = stream.iterator();

                if (it.hasNext()) it.next();

                int nextFacId = 1;

                while (it.hasNext()) {
                    String l = it.next();
                    if (l.isBlank()) continue;

                    List<String> f = CsvUtils.parseLine(l);
                    if (f.size() < 7) continue;

                    String deptName   = f.get(0).trim();
                    String nameField  = f.get(1).trim();
                    String title      = f.get(2).trim();
                    String emailRaw   = f.get(4).trim();
                    String phoneExt   = f.get(5).trim();
                    String office     = f.get(6).trim();

                    if (nameField.isEmpty()) continue;

                    String email = CsvUtils.normalizeEmail(emailRaw);
                    if (email == null || email.isEmpty()) continue;

                    if (facultyByEmail.containsKey(email)) {
                        continue;
                    }

                    String firstName;
                    String lastName;
                    if (nameField.contains(",")) {
                        String[] parts = nameField.split(",", 2);
                        lastName  = parts[0].replace("\"","").trim();
                        firstName = parts[1].replace("\"","").trim();
                    } else {
                        String[] parts = nameField.split(" ", 2);
                        firstName = parts[0];
                        lastName  = (parts.length > 1) ? parts[1] : "";
                    }

                    String originalDeptName = deptName;

                    if (deptName.equals("Economics, Accounting, & Management")) {
                        deptName = "Economics, Accounting, and Management";
                    }

                    Integer departmentId = deptNameToId.get(deptName);
                    if (departmentId == null && !deptName.isEmpty()) {
                        String normalized = deptName
                                .replace("Department of ", "")
                                .replace(" Dept.", "")
                                .replace(" Department", "")
                                .trim();
                        departmentId = deptNameToId.get(normalized);
                    }

                    if (departmentId == null) {
                        departmentId = deptNameToId.get("Other Staff");
                        if (departmentId == null) {
                            System.out.println("WARN: unknown faculty department '"
                                    + originalDeptName + "' for "
                                    + firstName + " " + lastName);
                        }
                    }

                    String phone = phoneExt.isEmpty() ? "" : "563-387-" + phoneExt;

                    String[] br2 = CsvUtils.splitBuildingRoom(office);
                    String building = br2[0];
                    String room     = br2[1];
                    Integer officeLocationId = null;

                    if (building != null && !building.isBlank()) {
                        String key = building + "|" + room;
                        officeLocationId = locKeyToId.get(key);
                        if (officeLocationId == null) {
                            officeLocationId = nextLocId++;
                            locKeyToId.put(key, officeLocationId);
                            Buildings loc = new Buildings();
                            loc.setLocationId(officeLocationId);
                            loc.setBuilding(building);
                            loc.setRoom(room);
                            loc.setCapacity(null);
                            locations.add(loc);
                        }
                    }

                    Faculty fac = new Faculty();
                    fac.setFacultyId(nextFacId++);
                    fac.setFirstName(firstName);
                    fac.setLastName(lastName);
                    fac.setTitle(title);
                    fac.setEmail(email);
                    fac.setPhone(phone);
                    fac.setDepartmentId(departmentId);
                    fac.setOfficeLocationId(officeLocationId);
                    fac.setStartDate(null);
                    fac.setEndDate(null);

                    faculty.add(fac);
                    facultyByEmail.put(email, fac);
                }
            }
        }

        List<Major> majors = new ArrayList<>();
        Path majorFile = DatabaseConfig.path("major.csv");
        List<String> mLines = Files.readAllLines(majorFile);
        boolean firstLine = true;
        for (String line : mLines) {
            if (firstLine) {
                firstLine = false;
                continue;
            }
            if (line.isBlank()) continue;
            List<String> f = CsvUtils.parseLine(line);
            if (f.size() < 6) continue;

            int id = Integer.parseInt(f.get(0));
            String deptName   = f.get(1).replace("\"","");
            String name       = f.get(2);
            String programCode = f.get(3);
            boolean offersMajor = Boolean.parseBoolean(f.get(4));
            boolean offersMinor = Boolean.parseBoolean(f.get(5));

            Integer deptId = deptNameToId.get(deptName);
            Major mj = new Major();
            mj.setMajorId(id);
            mj.setName(name);
            mj.setDepartmentId(deptId);
            mj.setProgramCode(programCode);
            mj.setOffersMajor(offersMajor);
            mj.setOffersMinor(offersMinor);
            majors.add(mj);
        }

        List<Courses> courses = new ArrayList<>();
        List<Section> sections = new ArrayList<>();

        Path enrollFile = DatabaseConfig.path("enroll.csv");
        if (Files.exists(enrollFile)) {
            List<String> eLines = Files.readAllLines(enrollFile);

            Map<String,Integer> instrIndex = buildInstructorIndex(faculty);
            Map<String,Integer> courseKeyToId = new HashMap<>();

            int nextCourseId = 1;
            int nextSectionId = 1;
            Random rand = new Random();
            Set<String> sectionKeys = new HashSet<>();
            for (String line : eLines) {
                if (line.isBlank()) continue;
                List<String> f = CsvUtils.parseLine(line);
                if (f.isEmpty()) continue;

                String first = f.get(0).trim();
                if (first.isEmpty()) continue;

                if (first.equalsIgnoreCase("Section")) {
                    continue;
                }

                boolean looksLikeDeptHeader = first.matches("[A-Z]{2,4}")
                        && (f.size() == 1 || f.get(1).isBlank());
                if (looksLikeDeptHeader) {
                    continue;
                }

                String sectionCode = first;
                String title = f.size() > 1 ? f.get(1).trim() : "";
                String instrField = f.size() > 2 ? f.get(2).trim() : "";
                String creditStr  = f.size() > 3 ? f.get(3).trim() : "";
                String capStr     = f.size() > 12 ? f.get(12).trim() : "";
                String locField   = f.size() > 14 ? f.get(14).trim() : "";

                String[] parts = sectionCode.split("-");
                if (parts.length < 2) continue;
                String subject = parts[0].trim();
                String numPart = parts[1].trim();
                String sectionNumber = (parts.length >= 3) ? parts[2].trim() : "01";

                String courseNumber = subject + "-" + numPart;

                Integer deptId = mapSubjectToDepartmentId(subject, deptNameToId);
                if (deptId == null) {
                    if (!deptNameToId.isEmpty()) {
                        deptId = deptNameToId.values().iterator().next();
                    } else {
                        continue;
                    }
                }

                Integer courseId = courseKeyToId.get(courseNumber);
                if (courseId == null) {
                    courseId = nextCourseId++;

                    Courses c = new Courses();
                    c.setCourseId(courseId);
                    c.setDepartmentId(deptId);
                    c.setCourseNumber(courseNumber);
                    c.setTitle(title.isEmpty() ? courseNumber : title);
                    int credits = parseCreditsSafe(creditStr);
                    if (credits <= 0) credits = 4;
                    c.setCredits(credits);
                    c.setAbbreviation(null);

                    courses.add(c);
                    courseKeyToId.put(courseNumber, courseId);
                }

                int semesterId = 1;
                String sectionKey = courseId + ":" + semesterId + ":" + sectionNumber;
                if (sectionKeys.contains(sectionKey)) {
                    continue;
                }
                sectionKeys.add(sectionKey);

                Integer facultyId = findFacultyId(instrField, instrIndex, faculty, rand);
                if (facultyId == null) {
                    continue;
                }

                Integer locationId = null;
                if (locField != null && !locField.isBlank()) {
                    String[] br = CsvUtils.splitBuildingRoom(locField);
                    String building = br[0];
                    String room     = br[1];
                    if (building != null && !building.isBlank()) {
                        String key = building + "|" + room;
                        locationId = locKeyToId.get(key);
                        if (locationId == null) {
                            locationId = nextLocId++;
                            locKeyToId.put(key, locationId);
                            Buildings loc = new Buildings();
                            loc.setLocationId(locationId);
                            loc.setBuilding(building);
                            loc.setRoom(room);
                            loc.setCapacity(null);
                            locations.add(loc);
                        }
                    }
                }

                Integer maxEnroll = null;
                if (!capStr.isBlank() && !capStr.equals("-")) {
                    try {
                        maxEnroll = Integer.parseInt(capStr);
                    } catch (NumberFormatException e) {
                    }
                }

                Section se = new Section();
                se.setSectionId(nextSectionId++);
                se.setCourseId(courseId);
                se.setSectionNumber(sectionNumber);
                se.setFacultyId(facultyId);
                se.setSemesterId(semesterId);
                se.setLocationId(locationId);
                se.setMaxEnrollment(maxEnroll);
                sections.add(se);
            }
        }

        return new LoadResult(
                departments,
                locations,
                faculty,
                majors,
                courses,
                sections,
                deptNameToId,
                locKeyToId
        );
    }
}
