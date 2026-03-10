import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {

        
        Label nameLabel = new Label("Name:");
        Label dobLabel = new Label("Date of Birth:");
        Label genderLabel = new Label("Gender:");
        Label reservationLabel = new Label("Reservation:");
        Label techLabel = new Label("Technology:");
        Label eduLabel = new Label("Education:");
        Label locationLabel = new Label("Location:");

       
        TextField nameField = new TextField();
        DatePicker dobPicker = new DatePicker();

        RadioButton male = new RadioButton("Male");
        RadioButton female = new RadioButton("Female");
        ToggleGroup genderGroup = new ToggleGroup();
        male.setToggleGroup(genderGroup);
        female.setToggleGroup(genderGroup);

        CheckBox java = new CheckBox("Java");
        CheckBox dotnet = new CheckBox("DotNet");

        ComboBox<String> locationBox = new ComboBox<>();
        locationBox.getItems().addAll("Hyderabad", "Bangalore", "Chennai");
        locationBox.setValue("Hyderabad");

        ListView<String> educationList = new ListView<>();
        educationList.getItems().addAll("Engineering", "MCA", "MBA");
        educationList.setMaxHeight(70);

        Button yesBtn = new Button("Yes");
        Button noBtn = new Button("No");

        Button registerBtn = new Button("Register");

        Label resultLabel = new Label();

        
        registerBtn.setOnAction(e -> {
            resultLabel.setText("Registered Successfully!");
        });

        
        GridPane grid = new GridPane();
        grid.setVgap(10);
        grid.setHgap(10);
        grid.setStyle("-fx-padding:20;");

        grid.add(nameLabel, 0, 0);
        grid.add(nameField, 1, 0);

        grid.add(dobLabel, 0, 1);
        grid.add(dobPicker, 1, 1);

        grid.add(genderLabel, 0, 2);
        grid.add(male, 1, 2);
        grid.add(female, 2, 2);

        grid.add(reservationLabel, 0, 3);
        grid.add(yesBtn, 1, 3);
        grid.add(noBtn, 2, 3);

        grid.add(techLabel, 0, 4);
        grid.add(java, 1, 4);
        grid.add(dotnet, 2, 4);

        grid.add(eduLabel, 0, 5);
        grid.add(educationList, 1, 5);

        grid.add(locationLabel, 0, 6);
        grid.add(locationBox, 1, 6);

        grid.add(registerBtn, 1, 7);
        grid.add(resultLabel, 1, 8);

        Scene scene = new Scene(grid, 550, 450);
        stage.setTitle("Registration Form");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
