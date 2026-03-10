import javafx.application.Application;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.image.ImageView;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Paths;
import java.sql.*;
import java.time.*;
import java.util.Optional;

import java.net.InetAddress;
import java.net.URL;
import java.net.URLConnection;
import java.io.BufferedReader;
import java.io.InputStreamReader;

import java.net.ServerSocket;
import java.net.Socket;
import java.net.MulticastSocket;
import java.net.DatagramPacket;

import java.io.PrintWriter;
import java.io.IOException;
import java.net.NetworkInterface;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;


public class PetAdoptionApp extends Application {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/adoption_center?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "root";

    private BorderPane root;
    private VBox addAnimalPage;
    private VBox managePage;

    // UI controls
    private TextField tfId = new TextField();
    private TextField tfName = new TextField();
    private TextField tfAge = new TextField();
    private ComboBox<String> cbType = new ComboBox<>();
    private TextField tfBreed = new TextField();
    private TextField tfColour = new TextField();
    private ChoiceBox<String> chGender = new ChoiceBox<>();
    private DatePicker dpArrival = new DatePicker();
    private TextArea taNotes = new TextArea();

    // ===== LAB REQUIREMENT: Scrollable & Updatable ResultSet =====
    private Connection navConn;
    private Statement navStmt;
    private ResultSet navRs;

    // ===== LAB REQUIREMENT: Image Storage =====
    private ImageView animalImage = new ImageView();

    {
        cbType.getItems().addAll("Dog", "Cat", "Other");
        cbType.setValue("Dog");

        chGender.getItems().addAll("Male", "Female", "Unknown");
        chGender.setValue("Unknown");

        dpArrival.setValue(LocalDate.now());
    }

    private Button btnAdd = new Button("ADD");
    private Button btnDisplay = new Button("DISPLAY");
    private Button btnClear = new Button("CLEAR");
    private Button btnShowAdoptions = new Button("SHOW ADOPTIONS");
    private TextField tfAdopterName = new TextField();
    private DatePicker dpAdoptionDate = new DatePicker();
    private Button btnAdopt = new Button("MARK AS ADOPTED");
    private Button btnUpdateRS = new Button("UPDATE USING RESULTSET");
    private Button btnMeta = new Button("SHOW METADATA");

        // ===== LAB REQUIREMENT: Networking =====
    private Button btnInet = new Button("CHECK HOST (InetAddress)");
    private Button btnURL = new Button("CONNECT URL (URLConnection)");



    // ===== Image Upload =====
    private Button btnUploadPhoto = new Button("UPLOAD PHOTO");

    // =====  Record Navigation Buttons =====
    private Button btnFirst = new Button("FIRST");
    private Button btnPrev = new Button("PREVIOUS");
    private Button btnNext = new Button("NEXT");
    private Button btnLast = new Button("LAST");

    private TableView<AnimalRecord> table = new TableView<>();
    private ObservableList<AnimalRecord> data = FXCollections.observableArrayList();

    private Label lblTotalValue = new Label("0");
    private Label lblDogsValue = new Label("0");
    private Label lblCatsValue = new Label("0");

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {

        /* ------------------ SIDEBAR ------------------ */
        VBox sidebar = new VBox(28);
        sidebar.getStyleClass().add("sidebar");

        Label appTitle = new Label("Pet Centre");
        appTitle.getStyleClass().add("sidebar-title");

        Button dashBtn = new Button("Dashboard");
        dashBtn.getStyleClass().add("sidebar-button");

        Button addBtnSide = new Button("Add Animal");
        addBtnSide.getStyleClass().add("sidebar-button");

        Button manageBtnSide = new Button("Manage Records");
        manageBtnSide.getStyleClass().add("sidebar-button");

        sidebar.getChildren().addAll(appTitle, dashBtn, addBtnSide, manageBtnSide);

        //  Image Display (BLOB) 
        animalImage.setFitWidth(150);
        animalImage.setFitHeight(150);
        animalImage.setPreserveRatio(true);
        animalImage.setStyle(
                "-fx-border-color: #cfd8e3;" +
                        "-fx-border-radius: 8;" +
                        "-fx-background-radius: 8;" +
                        "-fx-background-color: #ffffff;");

        btnUploadPhoto.getStyleClass().add("action-button");

        btnUploadPhoto.setOnAction(e -> {
            if (tfId.getText().isBlank()) {
                alertError("Please enter Animal ID before uploading photo");
                return;
            }
            uploadAnimalImage();
            loadImageFromDatabase(tfId.getText());
        });

        
        btnAdd.getStyleClass().add("action-button");
        btnDisplay.getStyleClass().add("action-button");
        btnClear.getStyleClass().add("action-button");

        btnAdd.setOnAction(e -> addAnimal());
        btnDisplay.setOnAction(e -> {
            loadAnimals();
            root.setCenter(managePage);
        });
        btnClear.setOnAction(e -> clearForm());

        HBox buttonRow = new HBox(12, btnAdd, btnDisplay, btnClear);
        buttonRow.setPadding(new Insets(10));

        btnFirst.setOnAction(e -> moveRecord("FIRST"));
        btnPrev.setOnAction(e -> moveRecord("PREVIOUS"));
        btnNext.setOnAction(e -> moveRecord("NEXT"));
        btnLast.setOnAction(e -> moveRecord("LAST"));

        btnAdopt.setOnAction(e -> {
            addAdoption();
            loadAnimals();
            showAdoptionJoin();
            root.setCenter(managePage);
        });

        /* ------------------ TABLE COLUMNS------------------ */
        TableColumn<AnimalRecord, String> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colId.setPrefWidth(80);

        TableColumn<AnimalRecord, String> colName = new TableColumn<>("Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colName.setPrefWidth(140);

        TableColumn<AnimalRecord, Integer> colAge = new TableColumn<>("Age");
        colAge.setCellValueFactory(new PropertyValueFactory<>("age"));
        colAge.setPrefWidth(60);

        TableColumn<AnimalRecord, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colType.setPrefWidth(90);

        TableColumn<AnimalRecord, String> colBreed = new TableColumn<>("Breed");
        colBreed.setCellValueFactory(new PropertyValueFactory<>("breed"));
        colBreed.setPrefWidth(120);

        TableColumn<AnimalRecord, String> colColour = new TableColumn<>("Colour");
        colColour.setCellValueFactory(new PropertyValueFactory<>("colour"));
        colColour.setPrefWidth(100);

        TableColumn<AnimalRecord, String> colGender = new TableColumn<>("Gender");
        colGender.setCellValueFactory(new PropertyValueFactory<>("gender"));
        colGender.setPrefWidth(90);

        TableColumn<AnimalRecord, LocalDate> colArrival = new TableColumn<>("Arrival");
        colArrival.setCellValueFactory(new PropertyValueFactory<>("arrival"));
        colArrival.setPrefWidth(110);

        TableColumn<AnimalRecord, String> colNotes = new TableColumn<>("Notes");
        colNotes.setCellValueFactory(new PropertyValueFactory<>("notes"));
        colNotes.setPrefWidth(240);

        table.getColumns().addAll(colId, colName, colAge, colType, colBreed, colColour, colGender, colArrival,
                colNotes);
        table.setItems(data);
        table.setPlaceholder(new Label("No records to show"));

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null)
                populateFormFromRecord(newSel);
        });

        /* HOME PAGE  */
        Label dashboardTitle = new Label("Dashboard Overview");
        dashboardTitle.getStyleClass().add("section-title");

        VBox card1 = createStatCard("Total Animals", lblTotalValue, "#4a83f5");
        VBox card2 = createStatCard("Dogs", lblDogsValue, "#41cf8e");
        VBox card3 = createStatCard("Cats", lblCatsValue, "#ff9f43");

        HBox cards = new HBox(18, card1, card2, card3);
        cards.setPadding(new Insets(18));

        // --- WELCOME TITLE ---
        Label welcome = new Label("WELCOME TO PAWPICK");
        welcome.setStyle("-fx-font-size: 40px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox welcomeBox = new HBox(welcome);
        welcomeBox.setAlignment(Pos.CENTER);
        welcomeBox.setPadding(new Insets(20, 0, 10, 0));

        VBox homePage = new VBox(25, welcomeBox, dashboardTitle, cards);
        homePage.setPadding(new Insets(40, 24, 24, 24));

        /* ADD ANIMAL PAGE*/
        Label formTitle = new Label("Add / Edit Animal");
        formTitle.getStyleClass().add("section-title");

        tfId.getStyleClass().add("input-field");
        tfName.getStyleClass().add("input-field");
        tfAge.getStyleClass().add("input-field");
        tfBreed.getStyleClass().add("input-field");
        tfColour.getStyleClass().add("input-field");
        taNotes.getStyleClass().add("input-field");

        cbType.getStyleClass().add("combo-box");
        chGender.getStyleClass().add("combo-box");
        dpArrival.getStyleClass().add("date-picker");

        // Grid layout
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        grid.add(new Label("ID:"), 0, 0);
        grid.add(tfId, 1, 0);
        grid.add(new Label("Name:"), 2, 0);
        grid.add(tfName, 3, 0);

        grid.add(new Label("Age:"), 0, 1);
        grid.add(tfAge, 1, 1);
        grid.add(new Label("Type:"), 2, 1);
        grid.add(cbType, 3, 1);

        grid.add(new Label("Breed:"), 0, 2);
        grid.add(tfBreed, 1, 2);
        grid.add(new Label("Colour:"), 2, 2);
        grid.add(tfColour, 3, 2);

        grid.add(new Label("Gender:"), 0, 3);
        grid.add(chGender, 1, 3);
        grid.add(new Label("Arrival Date:"), 2, 3);
        grid.add(dpArrival, 3, 3);

        grid.add(new Label("Notes:"), 0, 4);
        grid.add(taNotes, 1, 4, 3, 2);

        grid.add(new Label("Adopter Name:"), 0, 7);
        grid.add(tfAdopterName, 1, 7);

        grid.add(new Label("Adoption Date:"), 2, 7);
        grid.add(dpAdoptionDate, 3, 7);

        grid.add(btnAdopt, 1, 8);

        VBox photoCard = new VBox(10);
        photoCard.getStyleClass().add("photo-card");

        Label photoTitle = new Label("Animal Photo");
        photoTitle.getStyleClass().add("sub-title");

        HBox uploadRow = new HBox(10, btnUploadPhoto);
        uploadRow.setAlignment(Pos.CENTER_LEFT);

        photoCard.getChildren().addAll(photoTitle, animalImage, uploadRow);

        VBox adoptionCard = new VBox(10);
        adoptionCard.getStyleClass().add("photo-card");

        Label adoptTitle = new Label("Adoption Details");
        adoptTitle.getStyleClass().add("sub-title");

        GridPane adoptGrid = new GridPane();
        adoptGrid.setHgap(12);
        adoptGrid.setVgap(10);

        adoptGrid.add(new Label("Adopter Name"), 0, 0);
        adoptGrid.add(tfAdopterName, 1, 0);
        adoptGrid.add(new Label("Adoption Date"), 0, 1);
        adoptGrid.add(dpAdoptionDate, 1, 1);

        adoptionCard.getChildren().addAll(adoptTitle, adoptGrid, btnAdopt);

        HBox lowerSection = new HBox(30, photoCard, adoptionCard);
        lowerSection.setPadding(new Insets(20, 0, 0, 0));

        grid.add(lowerSection, 0, 6, 4, 1);

        Region navSpacer = new Region();
        HBox.setHgrow(navSpacer, Priority.ALWAYS);

        HBox navBar = new HBox(12, navSpacer, btnFirst, btnPrev, btnNext, btnLast);
        navBar.setAlignment(Pos.CENTER_RIGHT);
        navBar.setPadding(new Insets(10, 20, 0, 20));

        VBox formCard = new VBox(20, grid, navBar);
        formCard.getStyleClass().add("form-card");

        addAnimalPage = new VBox(
                25,
                formTitle,
                formCard,
                buttonRow);

        addAnimalPage.setPadding(new Insets(20));

        addAnimalPage.setPadding(new Insets(20));

        addAnimalPage.setPadding(new Insets(20));

        /* MANAGE RECORDS PAGE */
        Label manageTitle = new Label("Animal Records");
        manageTitle.getStyleClass().add("section-title");

        // Buttons ONLY for Manage page
        Button editBtnManage = new Button("EDIT");
        Button deleteBtnManage = new Button("DELETE");

        btnFirst.getStyleClass().add("action-button");
        btnPrev.getStyleClass().add("action-button");
        btnNext.getStyleClass().add("action-button");
        btnLast.getStyleClass().add("action-button");

        editBtnManage.getStyleClass().add("action-button");
        deleteBtnManage.getStyleClass().addAll("action-button", "delete-button");

        // hook actions
        editBtnManage.setOnAction(e -> editSelectedAnimal());


        deleteBtnManage.setOnAction(e -> deleteSelectedAnimal());

        HBox manageButtons = new HBox(
                12,
                editBtnManage,
                deleteBtnManage,
                btnShowAdoptions,
                btnInet,
                btnURL
        );

        manageButtons.setPadding(new Insets(0, 0, 10, 0));

        btnShowAdoptions.getStyleClass().add("action-button");

        btnInet.getStyleClass().add("action-button");
        btnURL.getStyleClass().add("action-button");


        btnShowAdoptions.setOnAction(e -> showAdoptionJoin());

        btnInet.setOnAction(e -> demoInetAddress());
        btnURL.setOnAction(e -> demoURLConnection());


        managePage = new VBox(20, manageTitle, manageButtons, table);
        managePage.setPadding(new Insets(20));

        btnUpdateRS.setOnAction(e -> updateUsingResultSet());
        btnMeta.setOnAction(e -> showResultSetMetaData());

        /* ROOT LAYOUT */
        root = new BorderPane();
        root.setLeft(sidebar);
        root.setCenter(homePage); 

        Scene scene = new Scene(root, 1200, 720);
        try {
            String css = Paths.get("C:/Javafx/javafx-sdk-21.0.9/style.css").toUri().toString();
            scene.getStylesheets().add(css);
        } catch (Exception ignored) {
        }

        /* SIDEBAR PAGE SWITCHING */
        dashBtn.setOnAction(e -> {
            loadAnimals();
            updateDashboardCounts();
            root.setCenter(homePage);
        });

        addBtnSide.setOnAction(e -> {
        ScrollPane scroll = new ScrollPane(addAnimalPage);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);

        root.setCenter(scroll);

        });

        manageBtnSide.setOnAction(e -> {
            loadAnimals();
            updateDashboardCounts();
            root.setCenter(managePage);
        });

        manageButtons.getChildren().addAll(btnUpdateRS, btnMeta);


        btnDisplay.setOnAction(e -> {
            loadAnimals();
            updateDashboardCounts();
            root.setCenter(managePage);
        });

        primaryStage.setScene(scene);
        primaryStage.setTitle("Pet Adoption System - Dashboard");
        primaryStage.show();

        //  Initialise Scrollable ResultSet =====
        initNavigationResultSet();

        // initial data load
        loadAnimals();
        updateDashboardCounts();
    }

    //  Update using Updatable ResultSet =====
    private void updateUsingResultSet() {
        try {
            navRs.updateString("name", tfName.getText());
            navRs.updateInt("age", Integer.parseInt(tfAge.getText()));
            navRs.updateRow();
            alertInfo("Updated using ResultSet");
            loadAnimals();
        } catch (SQLException e) {
            alertError(e.getMessage());
        }
    }

    //  ResultSetMetaData =====
    private void showResultSetMetaData() {
        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT * FROM animals")) {

            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();

            StringBuilder sb = new StringBuilder("Total Columns: " + cols + "\n\n");
            for (int i = 1; i <= cols; i++) {
                sb.append(meta.getColumnName(i))
                        .append(" : ")
                        .append(meta.getColumnTypeName(i))
                        .append("\n");
            }

            alertInfo(sb.toString());
        } catch (SQLException e) {
            alertError(e.getMessage());
        }
    }

    private void uploadAnimalImage() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"));

        File file = fc.showOpenDialog(null);
        if (file == null)
            return;

        String sql = "UPDATE animals SET photo = ? WHERE animal_id = ?";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                FileInputStream fis = new FileInputStream(file)) {

            ps.setBinaryStream(1, fis, file.length());
            ps.setString(2, tfId.getText());
            ps.executeUpdate();

            // Preview immediately
            animalImage.setImage(new Image(file.toURI().toString()));

            alertInfo("Photo uploaded successfully");
            initNavigationResultSet();

        } catch (Exception e) {
            alertError("Image upload failed: " + e.getMessage());
        }
    }

    private void addAdoption() {

    if (tfId.getText().isBlank()) {
        alertError("Select or enter an Animal ID first");
        return;
    }

    if (tfAdopterName.getText().isBlank()) {
        alertError("Enter adopter name");
        return;
    }

    // ===== JavaBean Implementation =====
    AdopterBean bean = new AdopterBean();

    bean.setAdopterName(tfAdopterName.getText());
    bean.setPhone("9876543210");        // demo value for bean
    bean.setAddress("Bangalore");       // demo value for bean
    bean.setAdoptionDate(dpAdoptionDate.getValue());

    String sql = "INSERT INTO adoption (animal_id, adopter_name, adoption_date) VALUES (?, ?, ?)";

    try (Connection conn = getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        ps.setString(1, tfId.getText());
        ps.setString(2, bean.getAdopterName());
        ps.setDate(3, Date.valueOf(bean.getAdoptionDate()));

        ps.executeUpdate();

        // ===== Display JavaBean Data =====
        alertInfo(
                "Adoption Recorded Successfully\n\n" +
                "JavaBean Demonstration\n\n" +
                "Adopter Name: " + bean.getAdopterName() + "\n" +
                "Phone: " + bean.getPhone() + "\n" +
                "Address: " + bean.getAddress() + "\n" +
                "Adoption Date: " + bean.getAdoptionDate()
        );

        tfAdopterName.clear();
        dpAdoptionDate.setValue(LocalDate.now());

    } catch (SQLException e) {
        alertError(e.getMessage());
    }
}

    private void loadImageFromDatabase(String animalId) {
        String sql = "SELECT photo FROM animals WHERE animal_id = ?";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, animalId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Blob blob = rs.getBlob("photo");
                if (blob != null) {
                    animalImage.setImage(new Image(blob.getBinaryStream()));
                } else {
                    animalImage.setImage(null); 
                }

            }

        } catch (Exception e) {
            alertError("Unable to load image: " + e.getMessage());
        }
    }

    // ===== LAB REQUIREMENT: JOIN Operation =====
    private void showAdoptionJoin() {
        data.clear();

        String sql = "SELECT a.animal_id, a.name, a.age, a.type, a.breed, a.colour, " +
                "a.gender, a.arrival_date, a.notes, ad.adopter_name, ad.adoption_date " +
                "FROM animals a " +
                "JOIN adoption ad ON a.animal_id = ad.animal_id";

        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                data.add(new AnimalRecord(
                        rs.getString("animal_id"),
                        rs.getString("name") + " (Adopted by " + rs.getString("adopter_name") + ")",
                        rs.getInt("age"),
                        rs.getString("type"),
                        rs.getString("breed"),
                        rs.getString("colour"),
                        rs.getString("gender"),
                        rs.getDate("arrival_date").toLocalDate(),
                        "Adopted on " + rs.getDate("adoption_date")));
            }

        } catch (SQLException e) {
            alertError(e.getMessage());
        }
    }

    // ===== LAB REQUIREMENT: Scrollable & Updatable ResultSet =====
    private void initNavigationResultSet() {
        try {
            navConn = getConnection();
            navStmt = navConn.createStatement(
                    ResultSet.TYPE_SCROLL_INSENSITIVE,
                    ResultSet.CONCUR_UPDATABLE);
            navRs = navStmt.executeQuery("SELECT * FROM animals");
        } catch (SQLException e) {
            alertError(e.getMessage());
        }
    }


    private void demoURLConnection() {
    try {
        URL url = new URL("https://www.rspca.org.uk/adviceandwelfare/pets");
        URLConnection connection = url.openConnection();

        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
        connection.setConnectTimeout(3000);

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream())
        );

        StringBuilder tips = new StringBuilder();
        String line;
        int count = 0;
        boolean inBody = false;
        boolean inScript = false;

        while ((line = reader.readLine()) != null) {

            line = line.trim();

            if (line.toLowerCase().contains("<body")) {
                inBody = true;
                continue;
            }
            if (!inBody) continue;

            if (line.toLowerCase().contains("<script") || line.toLowerCase().contains("<iframe")) {
                inScript = true;
                continue;
            }
            if (line.toLowerCase().contains("</script>") || line.toLowerCase().contains("</iframe>")) {
                inScript = false;
                continue;
            }
            if (inScript) continue;

            String text = line.replaceAll("<[^>]*>", "").trim();

            if (text.length() < 80) continue;

            tips.append("• ").append(text).append("\n\n");
            count++;

            if (count == 5) break;
        }

        reader.close();

        alertInfo(
                "Online Pet Adoption Guidelines\n\n" +
                "Source: RSPCA\n\n" +
                tips
        );

    } catch (Exception e) {
        alertError("Unable to fetch adoption tips");
    }
}

    private VBox createStatCard(String title, Label valueLabel, String colorHex) {
        String icon = "";
        if (title.equalsIgnoreCase("Dogs"))
            icon = "🐶";
        if (title.equalsIgnoreCase("Cats"))
            icon = "🐱";

        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 34px; -fx-text-fill: white;");

        Label t = new Label(title);
        t.setStyle("-fx-font-size: 15px; -fx-text-fill: rgba(255,255,255,0.92);");

        valueLabel.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: white;");

        VBox box = new VBox(6);
        if (!icon.isEmpty())
            box.getChildren().add(iconLabel);
        box.getChildren().addAll(t, valueLabel);

        box.setPadding(new Insets(18));
        box.setAlignment(Pos.CENTER_LEFT);
        box.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 12; "
                + "-fx-effect: dropshadow(two-pass-box, rgba(0,0,0,0.15), 10, 0, 0, 4);");
        box.setPrefWidth(220);

        return box;
    }

    private void demoInetAddress() {
        try {
            
            InetAddress shelterServer = InetAddress.getByName("localhost");

            String result =
                    "Adoption Centre Server Status\n\n" +
                    "Host Name: " + shelterServer.getHostName() + "\n" +
                    "IP Address: " + shelterServer.getHostAddress() + "\n" +
                    "Server Reachable: " + shelterServer.isReachable(3000);

            if (shelterServer.isReachable(3000)) {
                result += "\n\nStatus: Server is ONLINE\nYou can sync adoptions safely.";
            } else {
                result += "\n\nStatus: Server is OFFLINE\nPlease try again later.";
            }

            alertInfo(result);

        } catch (Exception e) {
            alertError("Network check failed: " + e.getMessage());
        }
    }


    private void updateDashboardCounts() {
        int t = data.size();
        int d = (int) data.stream().filter(a -> a.getType().equalsIgnoreCase("Dog")).count();
        int c = (int) data.stream().filter(a -> a.getType().equalsIgnoreCase("Cat")).count();

        lblTotalValue.setText(String.valueOf(t));
        lblDogsValue.setText(String.valueOf(d));
        lblCatsValue.setText(String.valueOf(c));
    }

    // --- Data model for TableView rows ---
    public static class AnimalRecord {
        private final StringProperty id = new SimpleStringProperty();
        private final StringProperty name = new SimpleStringProperty();
        private final IntegerProperty age = new SimpleIntegerProperty();
        private final StringProperty type = new SimpleStringProperty();
        private final StringProperty breed = new SimpleStringProperty();
        private final StringProperty colour = new SimpleStringProperty();
        private final StringProperty gender = new SimpleStringProperty();
        private final ObjectProperty<LocalDate> arrival = new SimpleObjectProperty<>();
        private final StringProperty notes = new SimpleStringProperty();

        public AnimalRecord(String id, String name, int age, String type, String breed, String colour, String gender,
                LocalDate arrival, String notes) {
            this.id.set(id);
            this.name.set(name);
            this.age.set(age);
            this.type.set(type);
            this.breed.set(breed);
            this.colour.set(colour);
            this.gender.set(gender);
            this.arrival.set(arrival);
            this.notes.set(notes);
        }

        // getters for PropertyValueFactory
        public String getId() {
            return id.get();
        }

        public String getName() {
            return name.get();
        }

        public int getAge() {
            return age.get();
        }

        public String getType() {
            return type.get();
        }

        public String getBreed() {
            return breed.get();
        }

        public String getColour() {
            return colour.get();
        }

        public String getGender() {
            return gender.get();
        }

        public LocalDate getArrival() {
            return arrival.get();
        }

        public String getNotes() {
            return notes.get();
        }
    }

    // --- Form helpers ---
    private void populateFormFromRecord(AnimalRecord r) {
        tfId.setText(r.getId());
        tfName.setText(r.getName());
        tfAge.setText(String.valueOf(r.getAge()));
        cbType.setValue(r.getType());
        tfBreed.setText(r.getBreed());
        tfColour.setText(r.getColour());
        chGender.setValue(r.getGender());
        dpArrival.setValue(r.getArrival());
        taNotes.setText(r.getNotes());
        loadImageFromDatabase(r.getId());

    }

    // ===== LAB REQUIREMENT: Record Navigation Logic =====
    private void moveRecord(String direction) {
        try {
            if (navRs == null)
                return;

            switch (direction) {
                case "FIRST" -> navRs.first();
                case "PREVIOUS" -> navRs.previous();
                case "NEXT" -> navRs.next();
                case "LAST" -> navRs.last();
            }

            populateFormFromResultSet(navRs);

        } catch (SQLException e) {
            alertError(e.getMessage());
        }
    }

    private void populateFormFromResultSet(ResultSet rs) throws SQLException {
        tfId.setText(rs.getString("animal_id"));
        tfName.setText(rs.getString("name"));
        tfAge.setText(String.valueOf(rs.getInt("age")));
        cbType.setValue(rs.getString("type"));
        tfBreed.setText(rs.getString("breed"));
        tfColour.setText(rs.getString("colour"));
        chGender.setValue(rs.getString("gender"));
        dpArrival.setValue(rs.getDate("arrival_date").toLocalDate());
        taNotes.setText(rs.getString("notes"));
        loadImageFromDatabase(rs.getString("animal_id"));

        Blob blob = rs.getBlob("photo");
        if (blob != null) {
            animalImage.setImage(new Image(blob.getBinaryStream()));
        }
    }

    private void clearForm() {
        tfId.clear();
        tfName.clear();
        tfAge.clear();
        cbType.setValue("Dog");
        tfBreed.clear();
        tfColour.clear();
        chGender.setValue("Unknown");
        dpArrival.setValue(LocalDate.now());
        taNotes.clear();
        table.getSelectionModel().clearSelection();
        animalImage.setImage(null);

    }

    // --- CRUD methods ---
    private void addAnimal() {
        
        String id = tfId.getText().trim();
        if (id.isEmpty()) {
            alertError("ID required");
            return;
        }
        String name = tfName.getText().trim();
        if (name.isEmpty()) {
            alertError("Name required");
            return;
        }
        int age = parseIntSafe(tfAge.getText().trim(), -1);
        if (age < 0) {
            alertError("Age must be a non-negative integer");
            return;
        }

        String sql = "INSERT INTO animals (animal_id, name, age, type, breed, colour, gender, arrival_date, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, name);
            ps.setInt(3, age);
            ps.setString(4, cbType.getValue());
            ps.setString(5, tfBreed.getText().trim());
            ps.setString(6, tfColour.getText().trim());
            ps.setString(7, chGender.getValue());
            ps.setDate(8, Date.valueOf(dpArrival.getValue()));
            ps.setString(9, taNotes.getText().trim());
            ps.executeUpdate();
            alertInfo("Added: " + name);
            loadAnimals();
            initNavigationResultSet();
            clearForm();
        } catch (SQLIntegrityConstraintViolationException dup) {
            alertError("ID already exists. Use unique ID.");
        } catch (SQLException ex) {
            alertError("Database error: " + ex.getMessage());
            System.err.println("SQLState: " + ex.getSQLState() + " ErrorCode: " + ex.getErrorCode());
            ex.printStackTrace();
        }
    }

    private void loadAnimals() {
        data.clear();
        String sql = "SELECT animal_id, name, age, type, breed, colour, gender, arrival_date, notes FROM animals ORDER BY arrival_date DESC";
        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString("animal_id");
                String name = rs.getString("name");
                int age = rs.getInt("age");
                String type = rs.getString("type");
                String breed = rs.getString("breed");
                String colour = rs.getString("colour");
                String gender = rs.getString("gender");
                Date d = rs.getDate("arrival_date");
                LocalDate arrival = d != null ? d.toLocalDate() : LocalDate.now();
                String notes = rs.getString("notes");
                data.add(new AnimalRecord(id, name, age, type, breed, colour, gender, arrival, notes));
            }
        } catch (SQLException ex) {
            alertError("Unable to load animals: " + ex.getMessage());
            System.err.println("SQLState: " + ex.getSQLState() + " ErrorCode: " + ex.getErrorCode());
            ex.printStackTrace();
        }
    }

    private void editSelectedAnimal() {
        AnimalRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            alertError("Select a row to edit");
            return;
        }

        String id = tfId.getText().trim();
        if (id.isEmpty()) {
            alertError("ID required");
            return;
        }
        String name = tfName.getText().trim();
        int age = parseIntSafe(tfAge.getText().trim(), -1);
        if (age < 0) {
            alertError("Age must be a non-negative integer");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Update record with ID " + sel.getId() + " ?",
                ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isEmpty() || res.get() != ButtonType.YES)
            return;

        String sql = "UPDATE animals SET animal_id = ?, name = ?, age = ?, type = ?, breed = ?, colour = ?, gender = ?, arrival_date = ?, notes = ? WHERE animal_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, name);
            ps.setInt(3, age);
            ps.setString(4, cbType.getValue());
            ps.setString(5, tfBreed.getText().trim());
            ps.setString(6, tfColour.getText().trim());
            ps.setString(7, chGender.getValue());
            ps.setDate(8, Date.valueOf(dpArrival.getValue()));
            ps.setString(9, taNotes.getText().trim());
            ps.setString(10, sel.getId()); // where clause uses old id
            int updated = ps.executeUpdate();
            if (updated > 0) {
                alertInfo("Updated: " + name);
                loadAnimals();
                clearForm();
            } else {
                alertError("No record updated (it might have been deleted)");
            }
        } catch (SQLException ex) {
            alertError("Database error: " + ex.getMessage());
            System.err.println("SQLState: " + ex.getSQLState() + " ErrorCode: " + ex.getErrorCode());
            ex.printStackTrace();
        }
    }

    private void deleteSelectedAnimal() {
        AnimalRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            alertError("Select a row to delete");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete record ID " + sel.getId() + " (" + sel.getName() + ")?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isEmpty() || res.get() != ButtonType.YES)
            return;

        String sql = "DELETE FROM animals WHERE animal_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sel.getId());
            int deleted = ps.executeUpdate();
            if (deleted > 0) {
                alertInfo("Deleted: " + sel.getName());
                loadAnimals();
                initNavigationResultSet(); 
                clearForm();
            } else {
                alertError("No record deleted (it might already be gone)");
            }
        } catch (SQLException ex) {
            alertError("Database error: " + ex.getMessage());
            System.err.println("SQLState: " + ex.getSQLState() + " ErrorCode: " + ex.getErrorCode());
            ex.printStackTrace();
        }
    }

    private Connection getConnection() throws SQLException {
        try {
            
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found in classpath.");
            e.printStackTrace();
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private void alertError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Error");
        a.showAndWait();
    }

    private void alertInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private int parseIntSafe(String s, int defaultVal) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return defaultVal;
        }
    }
}


class AdoptionServer {

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(5000)) {
            System.out.println("Pet Adoption Server started...");

            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("Client registered: " +
                        client.getInetAddress() + ":" + client.getPort());

                new Thread(() -> handleClient(client)).start();
            }

        } catch (Exception e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    private static void handleClient(Socket client) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(client.getInputStream()))) {

            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("Client says: " + msg);
            }

        } catch (Exception e) {
            System.out.println("Client disconnected");
        }
    }
}

class AdoptionClient {

    public static void main(String[] args) {
        try {
            Socket socket = new Socket("localhost", 5000);
            System.out.println("Connected to Adoption Server");

            PrintWriter out = new PrintWriter(
                    socket.getOutputStream(), true);
            out.println("Registered for adoption notifications");

            MulticastReceiver.startReceiver();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}

class AdoptionNotifier {

    public static void main(String[] args) {
        try {
            InetAddress group = InetAddress.getByName("224.0.0.1");

            MulticastSocket socket = new MulticastSocket();

            
            NetworkInterface nif = NetworkInterface.getByInetAddress(
                    InetAddress.getLocalHost());

            socket.setNetworkInterface(nif);

            String msg = "New pet available for adoption!";
            DatagramPacket packet = new DatagramPacket(
                    msg.getBytes(), msg.length(), group, 6000);

            socket.send(packet);
            System.out.println("Notification sent");

            socket.close();

        } catch (Exception e) {
            System.out.println("Notifier error: " + e.getMessage());
        }
    }
}

class MulticastReceiver {

    public static void main(String[] args) {
        startReceiver();
    }

    public static void startReceiver() {
        try {
            InetAddress group = InetAddress.getByName("224.0.0.1");
            MulticastSocket socket = new MulticastSocket(6000);

            NetworkInterface nif = NetworkInterface.getByInetAddress(
                    InetAddress.getLocalHost());

            socket.joinGroup(new InetSocketAddress(group, 6000), nif);

            System.out.println("Listening for adoption alerts...");

            byte[] buffer = new byte[1024];

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String msg = new String(
                        packet.getData(), 0, packet.getLength());

                System.out.println(" ALERT: " + msg);
            }

        } catch (Exception e) {
            System.out.println("Receiver error: " + e.getMessage());
        }
    }
}
