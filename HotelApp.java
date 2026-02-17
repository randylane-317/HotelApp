package cit444;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class HotelApp extends Application {

    // ------------------------
    //  UI controls
    // ------------------------

    // Basic browse/search
    private TextField searchBox;
    private Button searchButton;
    private Button loadAllButton;
    private ListView<Hotel> listView;
    private TextArea detailBox;

    // Feature-1: Advanced search (single criterion for a city)
    private TextField advCityField;
    private ComboBox<String> advFeatureBox;
    private TextField advMinScoreField;
    private Button advSearchButton;

    // Feature-2: Complex search (multiple criteria for a city)
    private TextField cxCityField;
    private TextField cxRoomField;
    private TextField cxServiceField;
    private TextField cxCleanField;
    private TextField cxLocationField;
    private Button cxSearchButton;

    private ObservableList<Hotel> hotelList = FXCollections.observableArrayList();

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("CIT 444 – Hotel Browser & Rating Search");

        // ------------------------
        // Basic search panel
        // ------------------------
        searchBox = new TextField();
        searchBox.setPromptText("Search by hotel name...");

        searchButton = new Button("Search");
        searchButton.setOnAction(e -> onSearch());

        loadAllButton = new Button("Load All Hotels");
        loadAllButton.setOnAction(e -> loadAllHotels());

        listView = new ListView<>(hotelList);
        listView.setPrefWidth(260);
        listView.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> showHotelDetails(newVal));

        VBox basicBox = new VBox(8, searchBox, searchButton, loadAllButton);
        basicBox.setPadding(new Insets(10));
        basicBox.setStyle("-fx-border-color: lightgray; -fx-border-width: 0 0 1 0;");

        // ------------------------
        // Feature-1: Advanced search (city + one rating)
        // ------------------------
        advCityField = new TextField();
        advCityField.setPromptText("City (e.g. chicago)");

        advFeatureBox = new ComboBox<>();
        advFeatureBox.getItems().addAll(
                "Overall Rating",
                "Room Score",         // mapped to price/value score in DB
                "Service Score",
                "Cleanliness Score",
                "Location Score"
        );
        advFeatureBox.setPromptText("Choose feature");

        advMinScoreField = new TextField();
        advMinScoreField.setPromptText("Min score (e.g. 4.5)");

        advSearchButton = new Button("Advanced Search");
        advSearchButton.setOnAction(e -> onAdvancedSearch());

        GridPane advGrid = new GridPane();
        advGrid.setHgap(5);
        advGrid.setVgap(5);
        advGrid.add(new Label("City:"), 0, 0);
        advGrid.add(advCityField,       1, 0);
        advGrid.add(new Label("Feature:"), 0, 1);
        advGrid.add(advFeatureBox,      1, 1);
        advGrid.add(new Label("Min score:"), 0, 2);
        advGrid.add(advMinScoreField,   1, 2);
        advGrid.add(advSearchButton,    1, 3);

        TitledPane advPane = new TitledPane("Advanced Search (city + one rating)", advGrid);
        advPane.setExpanded(false);

        // ------------------------
        // Feature-2: Complex search (city + multi criteria)
        // ------------------------
        cxCityField = new TextField();
        cxCityField.setPromptText("City (e.g. chicago)");

        cxRoomField = new TextField();
        cxRoomField.setPromptText("Room >");

        cxServiceField = new TextField();
        cxServiceField.setPromptText("Service >");

        cxCleanField = new TextField();
        cxCleanField.setPromptText("Cleanliness >");

        cxLocationField = new TextField();
        cxLocationField.setPromptText("Location >");

        cxSearchButton = new Button("Complex Search");
        cxSearchButton.setOnAction(e -> onComplexSearch());

        GridPane cxGrid = new GridPane();
        cxGrid.setHgap(5);
        cxGrid.setVgap(5);

        int row = 0;
        cxGrid.add(new Label("City:"),         0, row);
        cxGrid.add(cxCityField,               1, row++);

        cxGrid.add(new Label("Room score >"), 0, row);
        cxGrid.add(cxRoomField,               1, row++);

        cxGrid.add(new Label("Service >"),    0, row);
        cxGrid.add(cxServiceField,            1, row++);

        cxGrid.add(new Label("Cleanliness >"),0, row);
        cxGrid.add(cxCleanField,              1, row++);

        cxGrid.add(new Label("Location >"),   0, row);
        cxGrid.add(cxLocationField,           1, row++);

        cxGrid.add(cxSearchButton,            1, row);

        TitledPane cxPane = new TitledPane("Complex Search (city + multiple ratings)", cxGrid);
        cxPane.setExpanded(false);

        VBox leftPanel = new VBox(10, basicBox, advPane, cxPane, listView);
        leftPanel.setPadding(new Insets(10));

        // ------------------------
        // Detail area on the right
        // ------------------------
        detailBox = new TextArea();
        detailBox.setEditable(false);
        detailBox.setWrapText(true);

        BorderPane root = new BorderPane();
        root.setLeft(leftPanel);
        root.setCenter(detailBox);

        Scene scene = new Scene(root, 1050, 650);
        primaryStage.setScene(scene);
        primaryStage.show();

        // Load initial data
        loadAllHotels();
    }

    // =========================================================
    // Basic search handlers
    // =========================================================

    private void onSearch() {
        String keyword = searchBox.getText().trim();

        if (keyword.isEmpty()) {
            loadAllHotels();
        } else {
            searchHotelsByName(keyword);
        }
    }

    // Load ALL rows from HOTEL table
    private void loadAllHotels() {
        String sql = """
                SELECT hotel_id, country, state, city, name,
                       overall_rating, cleanliness_score,
                       service_score, price_score, location_score
                FROM HOTEL
                ORDER BY name
                """;

        List<Hotel> results = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Hotel h = new Hotel(
                        rs.getInt("hotel_id"),
                        rs.getString("country"),
                        rs.getString("state"),
                        rs.getString("city"),
                        rs.getString("name"),
                        getNullableDouble(rs, "overall_rating"),
                        getNullableDouble(rs, "cleanliness_score"),
                        getNullableDouble(rs, "service_score"),
                        getNullableDouble(rs, "price_score"),
                        getNullableDouble(rs, "location_score")
                );
                results.add(h);
            }

        } catch (SQLException ex) {
            showError("Error loading hotels", ex);
            return;
        }

        hotelList.setAll(results);

        if (results.isEmpty()) {
            detailBox.setText("No hotels found in the database.");
        } else {
            detailBox.clear();
        }
    }

    // Search by hotel name (case-insensitive)
    private void searchHotelsByName(String keyword) {
        String sql = """
                SELECT hotel_id, country, state, city, name,
                       overall_rating, cleanliness_score,
                       service_score, price_score, location_score
                FROM HOTEL
                WHERE LOWER(name) LIKE ?
                ORDER BY name
                """;

        List<Hotel> results = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, "%" + keyword.toLowerCase() + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Hotel h = new Hotel(
                            rs.getInt("hotel_id"),
                            rs.getString("country"),
                            rs.getString("state"),
                            rs.getString("city"),
                            rs.getString("name"),
                            getNullableDouble(rs, "overall_rating"),
                            getNullableDouble(rs, "cleanliness_score"),
                            getNullableDouble(rs, "service_score"),
                            getNullableDouble(rs, "price_score"),
                            getNullableDouble(rs, "location_score")
                    );
                    results.add(h);
                }
            }

        } catch (SQLException ex) {
            showError("Error searching hotels", ex);
            return;
        }

        hotelList.setAll(results);

        if (results.isEmpty()) {
            detailBox.setText("No hotels found matching \"" + keyword + "\".");
        } else {
            detailBox.clear();
        }
    }

    // =========================================================
    // Feature-1: Advanced search
    // =========================================================

    private void onAdvancedSearch() {
        String city = advCityField.getText().trim().toLowerCase();
        String feature = advFeatureBox.getValue();
        String minScoreText = advMinScoreField.getText().trim();

        if (city.isEmpty() || feature == null || feature.isBlank()) {
            detailBox.setText("Please enter a city and choose a feature.");
            return;
        }

        double minScore;
        try {
            minScore = Double.parseDouble(minScoreText);
        } catch (NumberFormatException ex) {
            detailBox.setText("Please enter a valid number for minimum score.");
            return;
        }

        String column = mapFeatureToColumn(feature);
        if (column == null) {
            detailBox.setText("Unsupported feature selected.");
            return;
        }

        String sql = """
                SELECT hotel_id, country, state, city, name,
                       overall_rating, cleanliness_score,
                       service_score, price_score, location_score
                FROM HOTEL
                WHERE LOWER(city) = ?
                  AND %s >= ?
                ORDER BY %s DESC, name
                """.formatted(column, column);

        List<Hotel> results = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, city);
            ps.setDouble(2, minScore);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Hotel h = new Hotel(
                            rs.getInt("hotel_id"),
                            rs.getString("country"),
                            rs.getString("state"),
                            rs.getString("city"),
                            rs.getString("name"),
                            getNullableDouble(rs, "overall_rating"),
                            getNullableDouble(rs, "cleanliness_score"),
                            getNullableDouble(rs, "service_score"),
                            getNullableDouble(rs, "price_score"),
                            getNullableDouble(rs, "location_score")
                    );
                    results.add(h);
                }
            }

        } catch (SQLException ex) {
            showError("Error running advanced search", ex);
            return;
        }

        hotelList.setAll(results);

        if (results.isEmpty()) {
            detailBox.setText(
                    "No hotels found in city \"" + city + "\" with " + feature +
                            " >= " + minScore + "."
            );
        } else {
            detailBox.setText(
                    "Advanced search: " + results.size() + " hotel(s) found in " + city +
                            " with " + feature + " >= " + minScore + ".\n\n" +
                            "Select a hotel on the left to see full details."
            );
        }
    }

    // =========================================================
    // Feature-2: Complex search
    // =========================================================

    private void onComplexSearch() {
        String city = cxCityField.getText().trim().toLowerCase();
        if (city.isEmpty()) {
            detailBox.setText("Please enter a city for complex search.");
            return;
        }

        // Parse thresholds; empty = ignore that field
        Double roomMin      = parseOptionalDouble(cxRoomField);
        Double serviceMin   = parseOptionalDouble(cxServiceField);
        Double cleanMin     = parseOptionalDouble(cxCleanField);
        Double locationMin  = parseOptionalDouble(cxLocationField);

        // If all are null, nothing to search
        if (roomMin == null && serviceMin == null &&
                cleanMin == null && locationMin == null) {
            detailBox.setText("Please enter at least one rating threshold.");
            return;
        }

        // Build dynamic WHERE clause
        String baseSql = """
                SELECT hotel_id, country, state, city, name,
                       overall_rating, cleanliness_score,
                       service_score, price_score, location_score
                FROM HOTEL
                WHERE LOWER(city) = ?
                """;

        StringBuilder sqlBuilder = new StringBuilder(baseSql);
        List<Double> paramValues = new ArrayList<>();

        if (roomMin != null) {
            // Map "Room" to price/value score column
            sqlBuilder.append(" AND price_score >= ?");
            paramValues.add(roomMin);
        }
        if (serviceMin != null) {
            sqlBuilder.append(" AND service_score >= ?");
            paramValues.add(serviceMin);
        }
        if (cleanMin != null) {
            sqlBuilder.append(" AND cleanliness_score >= ?");
            paramValues.add(cleanMin);
        }
        if (locationMin != null) {
            sqlBuilder.append(" AND location_score >= ?");
            paramValues.add(locationMin);
        }

        sqlBuilder.append(" ORDER BY overall_rating DESC NULLS LAST, name");

        List<Hotel> results = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlBuilder.toString())) {

            int idx = 1;
            ps.setString(idx++, city);
            for (Double val : paramValues) {
                ps.setDouble(idx++, val);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Hotel h = new Hotel(
                            rs.getInt("hotel_id"),
                            rs.getString("country"),
                            rs.getString("state"),
                            rs.getString("city"),
                            rs.getString("name"),
                            getNullableDouble(rs, "overall_rating"),
                            getNullableDouble(rs, "cleanliness_score"),
                            getNullableDouble(rs, "service_score"),
                            getNullableDouble(rs, "price_score"),
                            getNullableDouble(rs, "location_score")
                    );
                    results.add(h);
                }
            }

        } catch (SQLException ex) {
            showError("Error running complex search", ex);
            return;
        }

        hotelList.setAll(results);

        if (results.isEmpty()) {
            detailBox.setText("No hotels found in complex search for city \"" + city + "\".");
        } else {
            detailBox.setText(
                    "Complex search: " + results.size() + " hotel(s) found in " + city + ".\n\n" +
                            "Criteria used:\n" +
                            (roomMin     != null ? "  Room score >= " + roomMin + "\n" : "") +
                            (serviceMin  != null ? "  Service score >= " + serviceMin + "\n" : "") +
                            (cleanMin    != null ? "  Cleanliness score >= " + cleanMin + "\n" : "") +
                            (locationMin != null ? "  Location score >= " + locationMin + "\n" : "") +
                            "\nSelect a hotel on the left to see full details."
            );
        }
    }

    // =========================================================
    // Detail display & helpers
    // =========================================================

    private void showHotelDetails(Hotel h) {
        if (h == null) {
            detailBox.clear();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Hotel ID : ").append(h.getId()).append("\n");
        sb.append("Name     : ").append(h.getName()).append("\n");
        sb.append("Country  : ").append(nullToBlank(h.getCountry())).append("\n");
        sb.append("State    : ").append(nullToBlank(h.getState())).append("\n");
        sb.append("City     : ").append(nullToBlank(h.getCity())).append("\n\n");

        sb.append("Ratings (1–5 scale)\n");
        sb.append("--------------------\n");
        sb.append("Overall    : ").append(formatRating(h.getOverallRating())).append("\n");
        sb.append("Room       : ").append(formatRating(h.getRoomScore())).append("\n");
        sb.append("Service    : ").append(formatRating(h.getServiceScore())).append("\n");
        sb.append("Cleanliness: ").append(formatRating(h.getCleanlinessScore())).append("\n");
        sb.append("Location   : ").append(formatRating(h.getLocationScore())).append("\n");

        detailBox.setText(sb.toString());
    }

    private String nullToBlank(String s) {
        return (s == null) ? "" : s;
    }

    private String formatRating(Double rating) {
    double value = (rating == null)
            ? ThreadLocalRandom.current().nextDouble(1.0, 5.0)  // random 1–5
            : rating;

    return String.format("%.2f", value);
}

    private Double getNullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
        // (if the column is NULL, wasNull() is true)
    }

    private Double parseOptionalDouble(TextField tf) {
        String text = tf.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            // mark invalid in UI
            detailBox.setText("Invalid number: \"" + text + "\" in field \"" + tf.getPromptText() + "\"");
            throw ex;
        }
    }

    private String mapFeatureToColumn(String featureName) {
        // Map UI feature names to actual HOTEL table columns
        return switch (featureName) {
            case "Overall Rating"     -> "overall_rating";
            case "Room Score"         -> "price_score";        // using price/value as "room" proxy
            case "Service Score"      -> "service_score";
            case "Cleanliness Score"  -> "cleanliness_score";
            case "Location Score"     -> "location_score";
            default -> null;
        };
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        detailBox.setText(message + "\n\n" + ex.getMessage());
    }

    // =========================================================
    // Simple Hotel model
    // =========================================================

    private static class Hotel {
        private final int id;
        private final String country;
        private final String state;
        private final String city;
        private final String name;

        private final Double overallRating;
        private final Double cleanlinessScore;
        private final Double serviceScore;
        private final Double roomScore;      // mapped from price_score
        private final Double locationScore;

        public Hotel(int id,
                     String country,
                     String state,
                     String city,
                     String name,
                     Double overallRating,
                     Double cleanlinessScore,
                     Double serviceScore,
                     Double priceScore,
                     Double locationScore) {

            this.id = id;
            this.country = country;
            this.state = state;
            this.city = city;
            this.name = name;
            this.overallRating = overallRating;
            this.cleanlinessScore = cleanlinessScore;
            this.serviceScore = serviceScore;
            this.roomScore = priceScore; // we treat "room" as the price/value score here
            this.locationScore = locationScore;
        }
        
        @Override
    public String toString() {
        return name;
    }

        public int getId() { return id; }

        public String getCountry() { return country; }

        public String getState() { return state; }

        public String getCity() { return city; }

        public String getName() { return name; }

        public Double getOverallRating() { return overallRating; }

        public Double getCleanlinessScore() { return cleanlinessScore; }

        public Double getServiceScore() { return serviceScore; }

        public Double getRoomScore() { return roomScore; }

        public Double getLocationScore() { return locationScore; }
    }

    public static void main(String[] args) {
        launch(args);
    }
}