import java.util.regex.*;

    public static void main(String[] args) {

        // 1. Email pattern
        testRegex("Email Pattern: cannot exceed 50 characters",
                "^(?=.{1,50}$)[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$",
                "student@gmail.com",
                "studentgmail.com");

        // 2. Phone number (123-456-7890)
        testRegex("Phone Number Pattern-separated by - or space or .",
                "^\\d{3}[-. ]\\d{3}[-. ]\\d{4}$",
                "408-555-1234",
                "4085551234");

        // 3. Only letters
        testRegex("Letters Only",
                "^[A-Za-z]+$",
                "HelloWorld",
                "Hello123");

        // 4. ZIP code (5 digits)
        testRegex("ZIP Code",
                "^\\d{5}$",
                "95123",
                "9512A");

        // 5. Password (at least 8 characters, number and a sign)
        testRegex("Password Length: >7chars, capital,reg letters, number and special char ",
                "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*]).{8,}$",
                "mYpassword123!",
                "pass");
    }

    public static void testRegex(String description, String regex, String positiveTest, String negativeTest) {

        Pattern pattern = Pattern.compile(regex);

        System.out.println("\n--- " + description + " ---");
       // System.out.println("Regex: " + regex);

        // Positive test
        Matcher matcher1 = pattern.matcher(positiveTest);
        System.out.println("Testing: " + positiveTest + " -> " + matcher1.matches());

        // Negative test
        Matcher matcher2 = pattern.matcher(negativeTest);
        System.out.println("Testing: " + negativeTest + " -> " + matcher2.matches());
    }
