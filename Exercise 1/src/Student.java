import java.util.*;

abstract class Student {
    protected String name;
    protected ArrayList<Integer> quizScores;

    public Student(String name) {
        this.name = name;
        this.quizScores = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void addQuizScore(int score) {
        quizScores.add(score);
    }

    public ArrayList<Integer> getQuizScores() {
        return quizScores;
    }

    public double calculateAverageQuiz() {
        int sum = 0;
        for (int score : quizScores) {
            sum += score;
        }
        return (double) sum / quizScores.size();
    }
}