public class Student {
    String id, name, major, email, address, phone, employmentStatus , advisor;
    double gpa;

    public Student(String id) {
        this.id = id;
        System.out.println("Student created: " + id);
    }

    boolean academicProbation() {return true;} //  returns true if a student does not meet required GPA
    void getPhone() {}
    void getAdvisor() {}
}
