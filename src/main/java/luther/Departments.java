package luther;

public class Departments {
    private int departmentId;
    private String name;
    private Integer chairFacultyId;    
    private Integer officeLocationId;
    private String phone;
    private String email;

    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getChairFacultyId() { return chairFacultyId; }
    public void setChairFacultyId(Integer chairFacultyId) { this.chairFacultyId = chairFacultyId; }
    public Integer getOfficeLocationId() { return officeLocationId; }
    public void setOfficeLocationId(Integer officeLocationId) { this.officeLocationId = officeLocationId; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
