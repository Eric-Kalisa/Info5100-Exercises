public class Professor {
    String id, name, subject, email, phone, department, office, qualification;
    double salary;

    public Professor(String id) {
        this.id = id;
        System.out.println("professor created: " + id);
    }

    Boolean teachingCurrently() {return false;} //shows whether the prof is teaching within the semester
    void studentRating() {}// from end of semester reviews
    void getSalary() {}
}
