package com.hrdb;

import javafx.application.Application;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class MainApp extends Application {

    static class DB {
        static String host;
        static int port;
        static String user;
        static String password;
        static String dbName;

        static {
            try (var in = MainApp.class.getResourceAsStream("/application.properties")) {
                Properties p = new Properties();
                p.load(in);
                host = p.getProperty("db.host", "127.0.0.1");
                port = Integer.parseInt(p.getProperty("db.port", "3306"));
                user = p.getProperty("db.user", "root");
                password = p.getProperty("db.password", "");
                dbName = p.getProperty("db.name", "RACING");
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (Exception e) {
                throw new RuntimeException("Failed to load DB config: " + e.getMessage(), e);
            }
        }

        public static Connection get() throws SQLException {
            String url = "jdbc:mysql://" + host + ":" + port + "/" + dbName +
                    "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            return DriverManager.getConnection(url, user, password);
        }
    }

    public static class HorseOwnerRow {
        private final StringProperty horse = new SimpleStringProperty();
        private final IntegerProperty age = new SimpleIntegerProperty();
        private final StringProperty trainer = new SimpleStringProperty();

        public HorseOwnerRow(String horse, Integer age, String trainer) {
            this.horse.set(horse);
            if (age != null) this.age.set(age);
            this.trainer.set(trainer);
        }
        public String getHorse() { return horse.get(); }
        public int getAge() { return age.get(); }
        public String getTrainer() { return trainer.get(); }
        public StringProperty horseProperty() { return horse; }
        public IntegerProperty ageProperty() { return age; }
        public StringProperty trainerProperty() { return trainer; }
    }

    public static class WinningTrainerRow {
        private final StringProperty trainer = new SimpleStringProperty();
        private final StringProperty horse = new SimpleStringProperty();
        private final StringProperty race = new SimpleStringProperty();
        public WinningTrainerRow(String trainer, String horse, String race) {
            this.trainer.set(trainer);
            this.horse.set(horse);
            this.race.set(race);
        }
        public String getTrainer() { return trainer.get(); }
        public String getHorse() { return horse.get(); }
        public String getRace() { return race.get(); }
        public StringProperty trainerProperty() { return trainer; }
        public StringProperty horseProperty() { return horse; }
        public StringProperty raceProperty() { return race; }
    }

    public static class TrainerWinningsRow {
        private final StringProperty trainer = new SimpleStringProperty();
        private final ObjectProperty<BigDecimal> total = new SimpleObjectProperty<>();
        public TrainerWinningsRow(String trainer, BigDecimal total) {
            this.trainer.set(trainer);
            this.total.set(total);
        }
        public String getTrainer() { return trainer.get(); }
        public BigDecimal getTotal() { return total.get(); }
        public StringProperty trainerProperty() { return trainer; }
        public ObjectProperty<BigDecimal> totalProperty() { return total; }
    }

    public static class TrackStatsRow {
        private final StringProperty track = new SimpleStringProperty();
        private final IntegerProperty races = new SimpleIntegerProperty();
        private final IntegerProperty participants = new SimpleIntegerProperty();
        public TrackStatsRow(String track, Integer races, Integer participants) {
            this.track.set(track);
            if (races != null) this.races.set(races);
            if (participants != null) this.participants.set(participants);
        }
        public String getTrack() { return track.get(); }
        public int getRaces() { return races.get(); }
        public int getParticipants() { return participants.get(); }
        public StringProperty trackProperty() { return track; }
        public IntegerProperty racesProperty() { return races; }
        public IntegerProperty participantsProperty() { return participants; }
    }

    public static class ResultRow {
        private final StringProperty horseId = new SimpleStringProperty();
        private final StringProperty place = new SimpleStringProperty();
        private final StringProperty prize = new SimpleStringProperty();

        public String getHorseId() { return horseId.get(); }
        public void setHorseId(String v) { horseId.set(v); }
        public StringProperty horseIdProperty() { return horseId; }

        public String getPlace() { return place.get(); }
        public void setPlace(String v) { place.set(v); }
        public StringProperty placeProperty() { return place; }

        public String getPrize() { return prize.get(); }
        public void setPrize(String v) { prize.set(v); }
        public StringProperty prizeProperty() { return prize; }

        public BigDecimal prizeAsNumber() {
            try {
                if (getPrize() == null || getPrize().isBlank()) return null;
                return new BigDecimal(getPrize().trim());
            } catch (Exception e) {
                return null;
            }
        }
    }

    static class Repo {

        public static List<HorseOwnerRow> horsesByOwner(String lname) throws SQLException {
            String sql = "SELECT DISTINCT h.horseName, h.age, " +
                    "CONCAT(COALESCE(t.fname,''), CASE WHEN t.fname IS NOT NULL AND t.lname IS NOT NULL AND t.lname <> '' THEN ' ' ELSE '' END, COALESCE(t.lname,'')) AS trainer " +
                    "FROM Owner o JOIN Owns ow ON o.ownerId = ow.ownerId " +
                    "JOIN Horse h ON h.horseId = ow.horseId " +
                    "LEFT JOIN Trainer t ON t.stableId = h.stableId " +
                    "WHERE o.lname = ? " +
                    "ORDER BY h.horseName, trainer";
            try (var con = DB.get();
                 var ps = con.prepareStatement(sql)) {
                ps.setString(1, lname);
                try (var rs = ps.executeQuery()) {
                    List<HorseOwnerRow> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(new HorseOwnerRow(
                                rs.getString(1),
                                (Integer) rs.getObject(2),
                                rs.getString(3)));
                    }
                    return list;
                }
            }
        }

        public static List<WinningTrainerRow> winningTrainers() throws SQLException {
            String sql = "SELECT DISTINCT CONCAT(COALESCE(tr.fname,''), CASE WHEN tr.fname IS NOT NULL AND tr.lname IS NOT NULL AND tr.lname <> '' THEN ' ' ELSE '' END, COALESCE(tr.lname,'')) AS trainer, " +
                    "h.horseName AS winningHorse, r.raceName AS winningRace " +
                    "FROM Trainer tr JOIN Horse h ON h.stableId = tr.stableId " +
                    "JOIN RaceResults rr ON rr.horseId = h.horseId AND rr.results = 'first' " +
                    "JOIN Race r ON r.raceId = rr.raceId " +
                    "ORDER BY trainer, winningRace, winningHorse";
            try (var con = DB.get();
                 var ps = con.prepareStatement(sql);
                 var rs = ps.executeQuery()) {
                List<WinningTrainerRow> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new WinningTrainerRow(rs.getString(1), rs.getString(2), rs.getString(3)));
                }
                return list;
            }
        }

        public static List<TrainerWinningsRow> trainerWinnings() throws SQLException {
            String sql = "SELECT CONCAT(COALESCE(tr.fname,''), CASE WHEN tr.fname IS NOT NULL AND tr.lname IS NOT NULL AND tr.lname <> '' THEN ' ' ELSE '' END, COALESCE(tr.lname,'')) AS trainer, " +
                    "COALESCE(SUM(rr.prize), 0) AS totalWinnings " +
                    "FROM Trainer tr JOIN Horse h ON h.stableId = tr.stableId " +
                    "LEFT JOIN RaceResults rr ON rr.horseId = h.horseId " +
                    "GROUP BY trainer " +
                    "ORDER BY totalWinnings DESC, trainer";
            try (var con = DB.get();
                 var ps = con.prepareStatement(sql);
                 var rs = ps.executeQuery()) {
                List<TrainerWinningsRow> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new TrainerWinningsRow(rs.getString(1), rs.getBigDecimal(2)));
                }
                return list;
            }
        }

        public static List<TrackStatsRow> trackStats() throws SQLException {
            String sql = "SELECT t.trackName, COUNT(DISTINCT r.raceId) AS raceCount, COUNT(rr.horseId) AS totalParticipants " +
                    "FROM Track t LEFT JOIN Race r ON r.trackName = t.trackName " +
                    "LEFT JOIN RaceResults rr ON rr.raceId = r.raceId " +
                    "GROUP BY t.trackName " +
                    "ORDER BY raceCount DESC, totalParticipants DESC, t.trackName";
            try (var con = DB.get();
                 var ps = con.prepareStatement(sql);
                 var rs = ps.executeQuery()) {
                List<TrackStatsRow> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new TrackStatsRow(
                            rs.getString(1),
                            (Integer) rs.getObject(2),
                            (Integer) rs.getObject(3)));
                }
                return list;
            }
        }

        public static void addRaceWithResults(String raceId, String raceName, String trackName,
                                              LocalDate date, LocalTime time,
                                              List<ResultRow> results) throws SQLException {
            if (raceId == null || raceId.isBlank() || trackName == null || trackName.isBlank()) {
                throw new SQLException("raceId and trackName are required");
            }
            try (var con = DB.get()) {
                con.setAutoCommit(false);
                try {
                    try (var check = con.prepareStatement("SELECT 1 FROM Track WHERE trackName=?")) {
                        check.setString(1, trackName);
                        try (var rs = check.executeQuery()) {
                            if (!rs.next()) throw new SQLException("Track does not exist: " + trackName);
                        }
                    }
                    try (var ins = con.prepareStatement(
                            "INSERT INTO Race (raceId, raceName, trackName, raceDate, raceTime) VALUES (?,?,?,?,?)"
                    )) {
                        ins.setString(1, raceId);
                        if (raceName == null || raceName.isBlank()) ins.setNull(2, Types.VARCHAR); else ins.setString(2, raceName);
                        ins.setString(3, trackName);
                        if (date == null) ins.setNull(4, Types.DATE); else ins.setDate(4, Date.valueOf(date));
                        if (time == null) ins.setNull(5, Types.TIME); else ins.setTime(5, Time.valueOf(time));
                        ins.executeUpdate();
                    }
                    if (results != null) {
                        try (var insR = con.prepareStatement(
                                "INSERT INTO RaceResults (raceId, horseId, results, prize) VALUES (?,?,?,?)"
                        )) {
                            for (var r : results) {
                                if (r.getHorseId() == null || r.getHorseId().isBlank()) continue;
                                insR.setString(1, raceId);
                                insR.setString(2, r.getHorseId().trim());
                                if (r.getPlace() == null || r.getPlace().isBlank()) insR.setNull(3, Types.VARCHAR);
                                else insR.setString(3, r.getPlace().trim());
                                var prize = r.prizeAsNumber();
                                if (prize == null) insR.setNull(4, Types.DECIMAL);
                                else insR.setBigDecimal(4, prize);
                                insR.addBatch();
                            }
                            insR.executeBatch();
                        }
                    }
                    con.commit();
                } catch (SQLException ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(true);
                }
            }
        }

        public static void moveHorse(String horseId, String toStableId) throws SQLException {
            if (horseId == null || horseId.isBlank() || toStableId == null || toStableId.isBlank()) {
                throw new SQLException("horseId and toStableId are required");
            }
            try (var con = DB.get()) {
                con.setAutoCommit(false);
                try {
                    try (var chkS = con.prepareStatement("SELECT 1 FROM Stable WHERE stableId=?")) {
                        chkS.setString(1, toStableId);
                        try (var rs = chkS.executeQuery()) { if (!rs.next()) throw new SQLException("Destination stable does not exist"); }
                    }
                    try (var chkH = con.prepareStatement("SELECT 1 FROM Horse WHERE horseId=?")) {
                        chkH.setString(1, horseId);
                        try (var rs = chkH.executeQuery()) { if (!rs.next()) throw new SQLException("Horse not found"); }
                    }
                    try (var upd = con.prepareStatement("UPDATE Horse SET stableId=? WHERE horseId=?")) {
                        upd.setString(1, toStableId);
                        upd.setString(2, horseId);
                        upd.executeUpdate();
                    }
                    con.commit();
                } catch (SQLException ex) {
                    con.rollback();
                    throw ex;
                } finally { con.setAutoCommit(true); }
            }
        }

        public static void approveTrainer(String trainerId, String lname, String fname, String stableId) throws SQLException {
            if (trainerId == null || trainerId.isBlank() || stableId == null || stableId.isBlank())
                throw new SQLException("trainerId and stableId are required");
            try (var con = DB.get();
                 var chk = con.prepareStatement("SELECT 1 FROM Stable WHERE stableId=?")) {
                chk.setString(1, stableId);
                try (var rs = chk.executeQuery()) { if (!rs.next()) throw new SQLException("Stable does not exist"); }
            }
            try (var con = DB.get();
                 var ins = con.prepareStatement("INSERT INTO Trainer (trainerId, lname, fname, stableId) VALUES (?,?,?,?)")) {
                ins.setString(1, trainerId);
                if (lname == null || lname.isBlank()) ins.setNull(2, Types.VARCHAR); else ins.setString(2, lname);
                if (fname == null || fname.isBlank()) ins.setNull(3, Types.VARCHAR); else ins.setString(3, fname);
                ins.setString(4, stableId);
                ins.executeUpdate();
            }
        }

        public static void deleteOwner(String ownerId) throws SQLException {
            if (ownerId == null || ownerId.isBlank()) throw new SQLException("ownerId is required");
            try (var con = DB.get();
                 var call = con.prepareStatement("CALL sp_delete_owner_and_related(?)")) {
                call.setString(1, ownerId);
                call.execute();
            }
        }
    }

    @Override
    public void start(Stage stage) {
        TabPane tabs = new TabPane();
        tabs.getTabs().addAll(guestTab(), adminTab());
        Scene scene = new Scene(tabs, 1100, 700);
        scene.getStylesheets().add(getClass().getResource("/app.css").toExternalForm());
        stage.setTitle("Horse Racing Database — JavaFX");
        stage.setScene(scene);
        stage.show();
    }

    private Tab guestTab() {
        Tab tab = new Tab("Guest");
        tab.setClosable(false);

        VBox root = new VBox(12);
        root.setPadding(new Insets(12));

        VBox card1 = new VBox(8); card1.getStyleClass().add("card");
        Label h1 = new Label("Horses by Owner Last Name"); h1.getStyleClass().add("section-title");
        HBox row1 = new HBox(8);
        TextField tfLname = new TextField(); tfLname.setPromptText("Last name (e.g., Saeed)");
        Button btnSearch = new Button("Search");
        Label st1 = new Label(); st1.getStyleClass().add("status");
        row1.getChildren().addAll(new Label("Last name:"), tfLname, btnSearch, st1);
        row1.setAlignment(Pos.CENTER_LEFT);

        TableView<HorseOwnerRow> t1 = new TableView<>();
        TableColumn<HorseOwnerRow, String> c1a = new TableColumn<>("Horse"); c1a.setCellValueFactory(c -> c.getValue().horseProperty());
        TableColumn<HorseOwnerRow, Number> c1b = new TableColumn<>("Age"); c1b.setCellValueFactory(c -> c.getValue().ageProperty());
        TableColumn<HorseOwnerRow, String> c1c = new TableColumn<>("Trainer"); c1c.setCellValueFactory(c -> c.getValue().trainerProperty());
        t1.getColumns().addAll(c1a, c1b, c1c);
        t1.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        btnSearch.setOnAction(e -> {
            String ln = tfLname.getText() == null ? "" : tfLname.getText().trim();
            if (ln.isEmpty()) { st1.setText("Enter a last name."); return; }
            try {
                st1.setText("Loading...");
                var data = Repo.horsesByOwner(ln);
                t1.setItems(FXCollections.observableArrayList(data));
                st1.setText("Found " + data.size() + " row(s).");
            } catch (Exception ex) {
                st1.setText("Error: " + ex.getMessage());
            }
        });

        card1.getChildren().addAll(h1, row1, t1);

        VBox card2 = new VBox(8); card2.getStyleClass().add("card");
        Label h2 = new Label("Trainers with Winners"); h2.getStyleClass().add("section-title");
        Button btn2 = new Button("Load Winners");
        Label st2 = new Label(); st2.getStyleClass().add("status");
        TableView<WinningTrainerRow> t2 = new TableView<>();
        TableColumn<WinningTrainerRow, String> c2a = new TableColumn<>("Trainer"); c2a.setCellValueFactory(c -> c.getValue().trainerProperty());
        TableColumn<WinningTrainerRow, String> c2b = new TableColumn<>("Winning Horse"); c2b.setCellValueFactory(c -> c.getValue().horseProperty());
        TableColumn<WinningTrainerRow, String> c2c = new TableColumn<>("Race"); c2c.setCellValueFactory(c -> c.getValue().raceProperty());
        t2.getColumns().addAll(c2a, c2b, c2c);
        t2.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        btn2.setOnAction(e -> {
            try {
                st2.setText("Loading...");
                var data = Repo.winningTrainers();
                t2.setItems(FXCollections.observableArrayList(data));
                st2.setText("Loaded " + data.size() + " row(s).");
            } catch (Exception ex) { st2.setText("Error: " + ex.getMessage()); }
        });
        HBox h2row = new HBox(8, btn2, st2);
        h2row.setAlignment(Pos.CENTER_LEFT);
        card2.getChildren().addAll(h2, h2row, t2);

        VBox card3 = new VBox(8); card3.getStyleClass().add("card");
        Label h3 = new Label("Trainer Winnings"); h3.getStyleClass().add("section-title");
        Button btn3 = new Button("Load Winnings");
        Label st3 = new Label(); st3.getStyleClass().add("status");
        TableView<TrainerWinningsRow> t3 = new TableView<>();
        TableColumn<TrainerWinningsRow, String> c3a = new TableColumn<>("Trainer"); c3a.setCellValueFactory(c -> c.getValue().trainerProperty());
        TableColumn<TrainerWinningsRow, BigDecimal> c3b = new TableColumn<>("Total Winnings"); c3b.setCellValueFactory(c -> c.getValue().totalProperty());
        t3.getColumns().addAll(c3a, c3b);
        t3.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        btn3.setOnAction(e -> {
            try {
                st3.setText("Loading...");
                var data = Repo.trainerWinnings();
                t3.setItems(FXCollections.observableArrayList(data));
                st3.setText("Loaded " + data.size() + " row(s).");
            } catch (Exception ex) { st3.setText("Error: " + ex.getMessage()); }
        });
        HBox h3row = new HBox(8, btn3, st3); h3row.setAlignment(Pos.CENTER_LEFT);
        card3.getChildren().addAll(h3, h3row, t3);

        VBox card4 = new VBox(8); card4.getStyleClass().add("card");
        Label h4 = new Label("Track Stats"); h4.getStyleClass().add("section-title");
        Button btn4 = new Button("Load Track Stats");
        Label st4 = new Label(); st4.getStyleClass().add("status");
        TableView<TrackStatsRow> t4 = new TableView<>();
        TableColumn<TrackStatsRow, String> c4a = new TableColumn<>("Track"); c4a.setCellValueFactory(c -> c.getValue().trackProperty());
        TableColumn<TrackStatsRow, Number> c4b = new TableColumn<>("Races"); c4b.setCellValueFactory(c -> c.getValue().racesProperty());
        TableColumn<TrackStatsRow, Number> c4c = new TableColumn<>("Total Participants"); c4c.setCellValueFactory(c -> c.getValue().participantsProperty());
        t4.getColumns().addAll(c4a, c4b, c4c);
        t4.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        btn4.setOnAction(e -> {
            try {
                st4.setText("Loading...");
                var data = Repo.trackStats();
                t4.setItems(FXCollections.observableArrayList(data));
                st4.setText("Loaded " + data.size() + " row(s).");
            } catch (Exception ex) { st4.setText("Error: " + ex.getMessage()); }
        });
        HBox h4row = new HBox(8, btn4, st4); h4row.setAlignment(Pos.CENTER_LEFT);
        card4.getChildren().addAll(h4, h4row, t4);

        root.getChildren().addAll(card1, card2, card3, card4);
        tab.setContent(root);
        return tab;
    }

    private Tab adminTab() {
        Tab tab = new Tab("Admin");
        tab.setClosable(false);
        VBox root = new VBox(12); root.setPadding(new Insets(12));

        VBox card1 = new VBox(8); card1.getStyleClass().add("card");
        Label title1 = new Label("Add a Race & Results"); title1.getStyleClass().add("section-title");

        GridPane gp = new GridPane(); gp.getStyleClass().add("form-grid");
        TextField tfRaceId = new TextField(); tfRaceId.setPromptText("race1");
        TextField tfRaceName = new TextField();
        TextField tfTrack = new TextField(); tfTrack.setPromptText("must exist in Track");
        DatePicker dpDate = new DatePicker();
        TextField tfTime = new TextField(); tfTime.setPromptText("HH:MM (24h)");

        gp.addRow(0, new Label("Race ID:"), tfRaceId, new Label("Race Name:"), tfRaceName);
        gp.addRow(1, new Label("Track Name:"), tfTrack, new Label("Race Date:"), dpDate);
        gp.addRow(2, new Label("Race Time:"), tfTime);

        TableView<ResultRow> tRes = new TableView<>();
        tRes.setEditable(true);
        TableColumn<ResultRow, String> r1 = new TableColumn<>("Horse ID");
        r1.setCellValueFactory(c -> c.getValue().horseIdProperty());
        r1.setCellFactory(TextFieldTableCell.forTableColumn());
        r1.setOnEditCommit(ev -> ev.getRowValue().setHorseId(ev.getNewValue()));

        TableColumn<ResultRow, String> r2 = new TableColumn<>("Place");
        r2.setCellValueFactory(c -> c.getValue().placeProperty());
        r2.setCellFactory(TextFieldTableCell.forTableColumn());
        r2.setOnEditCommit(ev -> ev.getRowValue().setPlace(ev.getNewValue()));

        TableColumn<ResultRow, String> r3 = new TableColumn<>("Prize");
        r3.setCellValueFactory(c -> c.getValue().prizeProperty());
        r3.setCellFactory(TextFieldTableCell.forTableColumn());
        r3.setOnEditCommit(ev -> ev.getRowValue().setPrize(ev.getNewValue()));

        tRes.getColumns().addAll(r1, r2, r3);
        tRes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        ObservableList<ResultRow> resData = FXCollections.observableArrayList();
        tRes.setItems(resData);

        Button btnAddRow = new Button("+ Add Result Row");
        Button btnRemoveRow = new Button("Remove Selected");
        HBox btns = new HBox(8, btnAddRow, btnRemoveRow); btns.setAlignment(Pos.CENTER_LEFT);
        btnAddRow.setOnAction(e -> resData.add(new ResultRow()));
        btnRemoveRow.setOnAction(e -> {
            var sel = tRes.getSelectionModel().getSelectedItem();
            if (sel != null) resData.remove(sel);
        });

        Button btnCreate = new Button("Create Race");
        Label st1 = new Label(); st1.getStyleClass().add("status");
        btnCreate.setOnAction(e -> {
            try {
                LocalDate date = dpDate.getValue();
                LocalTime time = null;
                if (tfTime.getText() != null && !tfTime.getText().isBlank()) {
                    time = LocalTime.parse(tfTime.getText().trim());
                }
                Repo.addRaceWithResults(
                        tfRaceId.getText(), tfRaceName.getText(), tfTrack.getText(), date, time,
                        new ArrayList<>(resData)
                );
                st1.setText("✓ Race created");
                tfRaceId.clear(); tfRaceName.clear(); tfTrack.clear(); dpDate.setValue(null); tfTime.clear();
                resData.clear();
            } catch (Exception ex) {
                st1.setText("Error: " + ex.getMessage());
            }
        });
        HBox action1 = new HBox(8, btnCreate, st1); action1.setAlignment(Pos.CENTER_LEFT);

        card1.getChildren().addAll(title1, gp, tRes, btns, action1);

        VBox card2 = new VBox(8); card2.getStyleClass().add("card");
        Label title2 = new Label("Move Horse to Another Stable"); title2.getStyleClass().add("section-title");
        TextField tfHorseId = new TextField(); tfHorseId.setPromptText("horse1");
        TextField tfToStable = new TextField(); tfToStable.setPromptText("stable2");
        Button btnMove = new Button("Move");
        Label st2 = new Label(); st2.getStyleClass().add("status");
        btnMove.setOnAction(e -> {
            try { Repo.moveHorse(tfHorseId.getText(), tfToStable.getText()); st2.setText("✓ Horse moved"); tfHorseId.clear(); tfToStable.clear(); }
            catch (Exception ex) { st2.setText("Error: " + ex.getMessage()); }
        });
        HBox row2 = new HBox(8, new Label("Horse ID:"), tfHorseId, new Label("To Stable ID:"), tfToStable, btnMove, st2);
        row2.setAlignment(Pos.CENTER_LEFT);
        card2.getChildren().addAll(title2, row2);

        VBox card3 = new VBox(8); card3.getStyleClass().add("card");
        Label title3 = new Label("Approve New Trainer"); title3.getStyleClass().add("section-title");
        TextField tfTId = new TextField(); tfTId.setPromptText("trainerX");
        TextField tfTF = new TextField(); tfTF.setPromptText("First name");
        TextField tfTL = new TextField(); tfTL.setPromptText("Last name");
        TextField tfTS = new TextField(); tfTS.setPromptText("stableId");
        Button btnAppr = new Button("Approve");
        Label st3 = new Label(); st3.getStyleClass().add("status");
        btnAppr.setOnAction(e -> {
            try { Repo.approveTrainer(tfTId.getText(), tfTL.getText(), tfTF.getText(), tfTS.getText()); st3.setText("✓ Trainer approved"); tfTId.clear(); tfTF.clear(); tfTL.clear(); tfTS.clear(); }
            catch (Exception ex) { st3.setText("Error: " + ex.getMessage()); }
        });
        GridPane gp3 = new GridPane(); gp3.getStyleClass().add("form-grid");
        gp3.addRow(0, new Label("Trainer ID:"), tfTId, new Label("First Name:"), tfTF);
        gp3.addRow(1, new Label("Last Name:"), tfTL, new Label("Stable ID:"), tfTS);
        HBox row3 = new HBox(8, btnAppr, st3); row3.setAlignment(Pos.CENTER_LEFT);
        card3.getChildren().addAll(title3, gp3, row3);

        VBox card4 = new VBox(8); card4.getStyleClass().add("card");
        Label title4 = new Label("Delete Owner (and related info)"); title4.getStyleClass().add("section-title");
        TextField tfOwner = new TextField(); tfOwner.setPromptText("owner1");
        Button btnDel = new Button("Delete"); btnDel.getStyleClass().add("danger");
        Label st4 = new Label(); st4.getStyleClass().add("status");
        btnDel.setOnAction(e -> {
            try { Repo.deleteOwner(tfOwner.getText()); st4.setText("✓ Owner deleted and related info handled"); tfOwner.clear(); }
            catch (Exception ex) { st4.setText("Error: " + ex.getMessage()); }
        });
        HBox row4 = new HBox(8, new Label("Owner ID:"), tfOwner, btnDel, st4); row4.setAlignment(Pos.CENTER_LEFT);
        card4.getChildren().addAll(title4, row4, new Label("Uses a stored procedure and a delete trigger that archives horses into old_info."));

        root.getChildren().addAll(card1, card2, card3, card4);
        tab.setContent(root);
        return tab;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
