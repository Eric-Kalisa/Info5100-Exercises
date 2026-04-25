public static void main(String[] args) {
        Session session = new Session();
        Random rand = new Random();

        // Create 20 students
        for (int i = 1; i <= 20; i++) {
            Student student;

            if (i % 2 == 0) {
                // Full-time student
                student = new FullTimeStudent(
                        "FullTime_" + i,
                        rand.nextInt(101),
                        rand.nextInt(101)
                );
            } else {
                // Part-time student
                student = new PartTimeStudent("PartTime_" + i);
            }

            // Add 15 quiz scores
            for (int j = 0; j < 15; j++) {
                student.addQuizScore(rand.nextInt(101));
            }

            session.addStudent(student);
        }

        // Call all methods
        session.printAverageQuizScores();
        System.out.println();

        session.printSortedQuizScores();
        System.out.println();

        session.printPartTimeStudents();
        System.out.println();

        session.printFullTimeExamScores();
    }
