# Database Browser

## Overview
This project builds a relational SQLite database using Luther College open-source data and synthetic student data generated with JavaFaker (~800 students). It includes a Java Swing GUI for browsing departments, faculty, course sections, enrollments, and student transcripts.

---

## Data Sources
- Open-source dataset: Luther College public/open data (departments, faculty, courses, etc.).
- Synthetic dataset: ~800 student records generated using JavaFaker.
- Normalization scripts (Python):
  - `major.py` — extracts major descriptions from a PDF on the school website and normalizes them into CSV.
  - `parse_faculty.py` — normalizes faculty data and produces bulk CSV for loading.

---

## Database Design
The project creates a normalized relational database with primary keys and foreign keys connecting core entities such as:
![University DB Schema](skeleton.png)

---

## Advanced Database Features

### Triggers
1) **Future-course grades become NULL**  
   Trigger on ENROLLMENT: checks the semester start date; if the section’s semester is in the future, forces `grade = NULL`.

2) **Deleting a major updates students**  
   DELETE trigger on MAJOR: sets `STUDENT.major_id = NULL` for students who were in the deleted major.

3) **Course abbreviation auto-fills**  
   INSERT trigger on COURSE: if `abbreviation` is NULL, sets it to the first 3 characters of the course `title`.

### View
1) **TRANSCRIPT view (all courses taken by a student)**  
   View joins STUDENT, ENROLLMENT, SECTION, COURSE, SEMESTER and shows:
   - `student_id, first_name, last_name, term, year, course_number, title, credits, grade`

---

## Build and Dependency Management
This project uses Gradle for:
- dependency management (SQLite JDBC, JavaFaker)
- building and running the application

---

## Running the Application
Run the GUI application with:

```bash
./gradlew run
