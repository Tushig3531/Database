package luther;

public class Major {
    private int majorId;
    private String name;
    private Integer departmentId;
    private String programCode;
    private boolean offersMajor;
    private boolean offersMinor;

    public int getMajorId() { return majorId; }
    public void setMajorId(int majorId) { this.majorId = majorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getDepartmentId() { return departmentId; }
    public void setDepartmentId(Integer departmentId) { this.departmentId = departmentId; }
    public String getProgramCode() { return programCode; }
    public void setProgramCode(String programCode) { this.programCode = programCode; }
    public boolean isOffersMajor() { return offersMajor; }
    public void setOffersMajor(boolean offersMajor) { this.offersMajor = offersMajor; }
    public boolean isOffersMinor() { return offersMinor; }
    public void setOffersMinor(boolean offersMinor) { this.offersMinor = offersMinor; }
}
