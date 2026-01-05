package luther;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseRGUI extends JFrame {

    private final Connection conn;
    private final List<FacultyRow> currentFaculty = new ArrayList<>();

    private final JList<DepartmentItem> deptList = new JList<>();
    private final JLabel deptHeaderLabel = new JLabel("Department:");
    private final JLabel deptPhoneLabel  = new JLabel("Phone:");
    private final JLabel deptEmailLabel  = new JLabel("Email:");
    private final DefaultTableModel facultyTableModel =
        new DefaultTableModel(new Object[]{"First Name", "Last Name", "Title", "Email"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    private final JTable facultyTable = new JTable(facultyTableModel);

    public DatabaseRGUI() throws SQLException {
        super("Luther College Database Browser");

        conn = DriverManager.getConnection("jdbc:sqlite:" + DatabaseConfig.DB_PATH);
        conn.createStatement().execute("PRAGMA foreign_keys = ON");

        buildUI();
        loadDepartments();
    }

    private record DepartmentItem(int id, String name, String phone, String email) {
        @Override
        public String toString() { return name; }
    }

    private record FacultyRow(int id, String firstName, String lastName,
                              String title, String email) {}

    private void buildUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        setContentPane(root);

        JButton deptTabButton = new JButton("Departments");
        deptTabButton.setEnabled(false);
        JPanel top = new JPanel();
        top.add(deptTabButton);
        root.add(top, BorderLayout.NORTH);

        JScrollPane deptScroll = new JScrollPane(deptList);
        deptList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        deptScroll.setPreferredSize(new Dimension(220, 0));
        root.add(deptScroll, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new BorderLayout());
        root.add(rightPanel, BorderLayout.CENTER);

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.add(deptHeaderLabel);
        infoPanel.add(deptPhoneLabel);
        infoPanel.add(deptEmailLabel);
        rightPanel.add(infoPanel, BorderLayout.NORTH);

        facultyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rightPanel.add(new JScrollPane(facultyTable), BorderLayout.CENTER);
        facultyTable.setDefaultEditor(Object.class, null);

        deptList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                DepartmentItem item = deptList.getSelectedValue();
                if (item != null) {
                    updateDepartmentInfo(item);
                    try {
                        loadFacultyForDepartment(item.id());
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(this,
                                "Error loading faculty: " + ex.getMessage(),
                                "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });

        facultyTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = facultyTable.getSelectedRow();
                    if (row >= 0 && row < currentFaculty.size()) {
                        FacultyRow f = currentFaculty.get(row);
                        showFacultyCoursesDialog(f);
                    }
                }
            }
        });
    }

    private void loadDepartments() throws SQLException {
        List<DepartmentItem> items = new ArrayList<>();

        String sql = """
            SELECT department_id, name, phone, email
            FROM DEPARTMENT
            ORDER BY name
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id       = rs.getInt("department_id");
                String name  = rs.getString("name");
                String phone = rs.getString("phone");
                String email = rs.getString("email");

                items.add(new DepartmentItem(
                        id,
                        name,
                        phone != null ? phone : "(not recorded)",
                        email != null ? email : "(not recorded)")
                );
            }
        }

        DefaultListModel<DepartmentItem> model = new DefaultListModel<>();
        for (DepartmentItem it : items) {
            model.addElement(it);
        }
        deptList.setModel(model);

        if (!items.isEmpty()) {
            deptList.setSelectedIndex(0);
        }
    }

    private void updateDepartmentInfo(DepartmentItem item) {
        deptHeaderLabel.setText("Department: " + item.name());
        deptPhoneLabel.setText("Phone: " + item.phone());
        deptEmailLabel.setText("Email: " + item.email());
    }

    private void loadFacultyForDepartment(int departmentId) throws SQLException {
        facultyTableModel.setRowCount(0);
        currentFaculty.clear();

        String sql = """
            SELECT faculty_id, first_name, last_name, title, email
            FROM FACULTY
            WHERE department_id = ?
            ORDER BY last_name, first_name
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id       = rs.getInt("faculty_id");
                    String first = rs.getString("first_name");
                    String last  = rs.getString("last_name");
                    String title = rs.getString("title");
                    String email = rs.getString("email");

                    currentFaculty.add(new FacultyRow(id, first, last, title, email));
                    facultyTableModel.addRow(new Object[]{ first, last, title, email });
                }
            }
        }
    }

    private boolean tableExists(String tableName) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, tableName, null)) {
                return rs.next();
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private boolean columnExists(String tableName, String columnName) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, tableName, columnName)) {
                return rs.next();
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private void showFacultyCoursesDialog(FacultyRow fac) {
        String sql = """
            SELECT
                s.section_id,
                c.course_number,
                c.title,
                s.section_number,
                s.semester_id
            FROM SECTION s
            JOIN COURSE c ON c.course_id = s.course_id
            WHERE s.faculty_id = ?
            ORDER BY c.course_number, s.section_number
        """;

        List<Object[]> rows = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, fac.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int sectionId   = rs.getInt("section_id");
                    String courseNo = rs.getString("course_number");
                    String title    = rs.getString("title");
                    String secNum   = rs.getString("section_number");
                    int semId       = rs.getInt("semester_id");

                    rows.add(new Object[]{
                            sectionId,
                            courseNo,
                            title,
                            secNum,
                            "Sem " + semId
                    });
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Error loading courses for " + fac.firstName() + " " + fac.lastName(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String dlgTitle = "Courses taught by " + fac.firstName() + " " + fac.lastName();
        JDialog dlg = new JDialog(this, dlgTitle, true);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Section ID", "Course", "Title", "Sec", "Semester"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        for (Object[] r : rows) model.addRow(r);

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row >= 0) {
                        int sectionId = (Integer) table.getValueAt(row, 0);
                        String label = table.getValueAt(row, 1) + "-" +
                                       table.getValueAt(row, 3);
                        showSectionStudentsDialog(sectionId, label);
                    }
                }
            }
        });

        dlg.add(new JScrollPane(table));
        dlg.setSize(700, 400);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void showSectionStudentsDialog(int sectionId, String courseLabel) {
        String enrollTable;
        if (tableExists("ENROLL")) {
            enrollTable = "ENROLL";
        } else if (tableExists("ENROLLMENT")) {
            enrollTable = "ENROLLMENT";
        } else {
            JOptionPane.showMessageDialog(this,
                    "Cannot show students for " + courseLabel +
                    " because neither ENROLL nor ENROLLMENT table exists.",
                    "No enrollment table",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String sql =
            "SELECT " +
            "    st.student_id, " +
            "    st.first_name, " +
            "    st.last_name, " +
            "    e.grade " +
            "FROM " + enrollTable + " e " +
            "JOIN STUDENT st ON st.student_id = e.student_id " +
            "WHERE e.section_id = ? " +
            "ORDER BY st.last_name, st.first_name";

        List<Object[]> rows = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int studentId = rs.getInt("student_id");
                    String first  = rs.getString("first_name");
                    String last   = rs.getString("last_name");
                    String grade  = rs.getString("grade");

                    rows.add(new Object[]{ studentId, first, last, grade });
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Error loading students for " + courseLabel,
                    "Database error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No enrollments found for " + courseLabel + ".",
                    "No students",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String dlgTitle = "Students in " + courseLabel;
        JDialog dlg = new JDialog(this, dlgTitle, true);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Student ID", "First Name", "Last Name", "Grade"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        for (Object[] r : rows) model.addRow(r);

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row >= 0) {
                        int studentId = (Integer) table.getValueAt(row, 0);
                        String name = table.getValueAt(row, 1) + " " +
                                      table.getValueAt(row, 2);
                        showTranscriptDialog(studentId, name);
                    }
                }
            }
        });

        dlg.add(new JScrollPane(table));
        dlg.setSize(600, 350);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void showTranscriptDialog(int studentId, String studentName) {
        List<Object[]> rows = new ArrayList<>();

        boolean hasEnroll  = tableExists("ENROLL") || tableExists("ENROLLMENT");
        boolean hasSection = tableExists("SECTION");
        boolean hasCourse  = tableExists("COURSE");

        if (hasEnroll && hasSection && hasCourse) {
            String enrollTable = tableExists("ENROLL") ? "ENROLL" : "ENROLLMENT";

            String sql =
                    "SELECT " +
                    "    s.semester_id, " +
                    "    c.course_number, " +
                    "    c.title, " +
                    "    c.credits, " +
                    "    e.grade " +
                    "FROM " + enrollTable + " e " +
                    "JOIN SECTION s   ON s.section_id   = e.section_id " +
                    "JOIN COURSE  c   ON c.course_id    = s.course_id " +
                    "WHERE e.student_id = ? " +
                    "ORDER BY s.semester_id, c.course_number";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int semId   = rs.getInt("semester_id");
                        String term = "Semester " + semId;

                        String cnum  = rs.getString("course_number");
                        String title = rs.getString("title");
                        int credits  = rs.getInt("credits");
                        String grade = rs.getString("grade");

                        rows.add(new Object[]{ term, cnum, title, credits, grade });
                    }
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this,
                        "Error loading transcript for " + studentName,
                        "Database error", JOptionPane.ERROR_MESSAGE);
                return;
            }

        } else if (tableExists("TRANSCRIPT")
                && columnExists("TRANSCRIPT", "semester")
                && columnExists("TRANSCRIPT", "year")) {

            String sql =
                    "SELECT semester, year, course_number, title, credits, grade " +
                    "FROM TRANSCRIPT " +
                    "WHERE student_id = ? " +
                    "ORDER BY year, semester, course_number";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String term  = rs.getString("semester") + " " + rs.getInt("year");
                        String cnum  = rs.getString("course_number");
                        String title = rs.getString("title");
                        int credits  = rs.getInt("credits");
                        String grade = rs.getString("grade");

                        rows.add(new Object[]{ term, cnum, title, credits, grade });
                    }
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this,
                        "TRANSCRIPT table exists but is not compatible with this viewer.",
                        "Transcript not usable",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

        } else {
            JOptionPane.showMessageDialog(this,
                    "Transcript requires ENROLL/ENROLLMENT, SECTION, and COURSE tables\n" +
                    "or a TRANSCRIPT table with semester/year columns. They are missing\n" +
                    "or incompatible in the current database.",
                    "No transcript data",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No transcript records found for " + studentName + ".",
                    "No transcript data",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String dlgTitle = "Transcript: " + studentName;
        JDialog dlg = new JDialog(this, dlgTitle, true);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Term", "Course", "Title", "Credits", "Grade"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        for (Object[] r : rows) model.addRow(r);

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        dlg.add(new JScrollPane(table));
        dlg.setSize(700, 400);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new DatabaseRGUI().setVisible(true);
            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Could not open database: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
