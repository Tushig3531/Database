package luther;

public class Semester {
    private int semesterId;
    private String term;
    private int year;
    private String startDate;
    private String endDate;

    public int getSemesterId() { return semesterId; }
    public void setSemesterId(int semesterId) { this.semesterId = semesterId; }
    public String getTerm() { return term; }
    public void setTerm(String term) { this.term = term; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
}
