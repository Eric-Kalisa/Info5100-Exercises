import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public class CalculatorFX extends Application {

    private TextField display = new TextField();
    private double firstNumber = 0;
    private String operator = "";

    @Override
    public void start(Stage stage) {
        display.setEditable(false);
        display.setPrefHeight(50);

        GridPane grid = new GridPane();

        grid.setPadding(new Insets(10));
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(display, 0, 0, 4, 1);

        String[] buttons = {
                "7", "8", "9", "/",
                "4", "5", "6", "*",
                "1", "2", "3", "-",
                "0", "C", "=", "+"
        };

        int row = 1;
        int col = 0;

        for (String text : buttons) {
            Button btn = new Button(text);
            btn.setPrefSize(60, 60);

            btn.setOnAction(e -> handleInput(text));

            grid.add(btn, col, row);

            col++;
            if (col == 4) {
                col = 0;
                row++;
            }
        }

        Scene scene = new Scene(grid, 300, 350);
        stage.setTitle("JavaFX Calculator");
        stage.setScene(scene);
        stage.show();
    }

    private void handleInput(String value) {
        if (value.matches("[0-9]")) {
            display.setText(display.getText() + value);
        } else if (value.matches("[+\\-*/]")) {
            firstNumber = Double.parseDouble(display.getText());
            operator = value;
            display.clear();
        } else if (value.equals("=")) {
            double secondNumber = Double.parseDouble(display.getText());
            double result = calculate(firstNumber, secondNumber, operator);
            display.setText(String.valueOf(result));
        } else if (value.equals("C")) {
            display.clear();
            firstNumber = 0;
            operator = "";
        }
    }

    private double calculate(double a, double b, String op) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/": return b != 0 ? a / b : 0;
            default: return 0;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}