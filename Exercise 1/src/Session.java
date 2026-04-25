import java.util.ArrayList;
import java.util.Collections;

class Session {
    private ArrayList<Student> students;

    public Session() {
        students = new ArrayList<>();
    }

    public void addStudent(Student s) {
        if (students.size() < 20) {
            students.add(s);
        }
    }

    // Average quiz score per student
    public void printAverageQuizScores() {
        System.out.println("Average Quiz Scores:");
        for (Student s : students) {
            System.out.println(s.getName() + ": " + s.calculateAverageQuiz());
        }
    }

    // Print all quiz scores sorted
    public void printSortedQuizScores() {
        ArrayList<Integer> allScores = new ArrayList<>();

        for (Student s : students) {
            allScores.addAll(s.getQuizScores());
        }

        Collections.sort(allScores);

        System.out.println("Sorted Quiz Scores:");
        System.out.println(allScores);
    }

    // Print names of part-time students
    public void printPartTimeStudents() {
        System.out.println("Part-Time Students:");
        for (Student s : students) {
            if (s instanceof PartTimeStudent) {
                System.out.println(s.getName());
            }
        }
    }

    // Print exam scores of full-time students
    public void printFullTimeExamScores() {
        System.out.println("Full-Time Students Exam Scores:");
        for (Student s : students) {
            if (s instanceof FullTimeStudent) {
                FullTimeStudent ft = (FullTimeStudent) s;
                System.out.println(ft.getName() +
                        " -> Exam1: " + ft.getExam1() +
                        ", Exam2: " + ft.getExam2());
            }
        }
    }
}