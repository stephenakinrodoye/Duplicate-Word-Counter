package com.example.duplicatewordcounter;

import javafx.application.Application;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class DuplicateWordCounterApp extends Application {

    private TextArea inputArea;
    private Label summaryLabel;
    private TableView<WordCount> table;
    private final ObservableList<WordCount> duplicatesData = FXCollections.observableArrayList();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Duplicate Word Counter");

        // --- Menu Bar ---
        MenuBar menuBar = new MenuBar();
        Menu fileMenu = new Menu("File");
        MenuItem openItem = new MenuItem("Open…");
        MenuItem saveResultsItem = new MenuItem("Save Results…");
        MenuItem saveCleanTextItem = new MenuItem("Save Clean Text…");
        MenuItem exitItem = new MenuItem("Exit");

        fileMenu.getItems().addAll(openItem, saveResultsItem, saveCleanTextItem, new SeparatorMenuItem(), exitItem);
        menuBar.getMenus().add(fileMenu);

        // --- Input Area ---
        inputArea = new TextArea();
        inputArea.setPromptText("Type or paste your sentence(s) here…");
        inputArea.setWrapText(true);

        // --- Buttons ---
        Button analyzeBtn = new Button("Analyze");
        Button clearBtn = new Button("Clear");

        analyzeBtn.setOnAction(e -> analyzeText());
        clearBtn.setOnAction(e -> {
            inputArea.clear();
            duplicatesData.clear();
            summaryLabel.setText("Ready.");
        });

        HBox buttonBar = new HBox(8, analyzeBtn, clearBtn);
        buttonBar.setPadding(new Insets(8));

        // --- Summary label ---
        summaryLabel = new Label("Ready.");

        // --- Table of duplicates ---
        table = new TableView<>();
        table.setPlaceholder(new Label("No duplicates yet."));
        TableColumn<WordCount, String> wordCol = new TableColumn<>("Word");
        wordCol.setCellValueFactory(new PropertyValueFactory<>("word"));
        wordCol.setPrefWidth(220);

        TableColumn<WordCount, Integer> countCol = new TableColumn<>("Count");
        countCol.setCellValueFactory(new PropertyValueFactory<>("count"));
        countCol.setPrefWidth(100);

        table.getColumns().addAll(wordCol, countCol);
        table.setItems(duplicatesData);

        // --- Layout ---
        VBox centerBox = new VBox(8, inputArea, buttonBar, new Label("Duplicate words:"), table, summaryLabel);
        centerBox.setPadding(new Insets(10));
        VBox.setVgrow(inputArea, Priority.ALWAYS);
        VBox.setVgrow(table, Priority.ALWAYS);

        BorderPane root = new BorderPane(centerBox);
        root.setTop(menuBar);

        // --- File actions ---
        openItem.setOnAction(e -> openFromFile(stage));
        saveResultsItem.setOnAction(e -> saveResultsToFile(stage));
        saveCleanTextItem.setOnAction(e -> saveCleanTextToFile(stage));
        exitItem.setOnAction(e -> stage.close());

        stage.setScene(new Scene(root, 720, 560));
        stage.show();
    }

    // Core analysis: normalize, count, and populate the table + summary
    private void analyzeText() {
        String text = inputArea.getText();
        if (text == null) text = "";

        // Normalize: lowercase and replace all non letters/digits with spaces.
        String clean = normalize(text);
        String[] words = Arrays.stream(clean.split("\\s+"))
                .filter(s -> !s.isBlank())
                .toArray(String[]::new);

        if (words.length == 0) {
            duplicatesData.clear();
            summaryLabel.setText("No words found.");
            return;
        }

        Map<String, Integer> freq = new HashMap<>();
        for (String w : words) {
            freq.merge(w, 1, Integer::sum);
        }

        // Only duplicates (count > 1), sorted by descending count then alphabetically
        List<WordCount> dups = freq.entrySet().stream()
                .filter(e -> e.getValue() > 1)
                .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .map(e -> new WordCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        duplicatesData.setAll(dups);

        int distinctDuplicates = dups.size();                  // number of distinct repeated words
        int totalDuplicateOccurrences = dups.stream()          // total repeated occurrences (sum of counts)
                .mapToInt(WordCount::getCount)
                .sum();

        summaryLabel.setText(String.format(
                "Words: %d | Distinct duplicates: %d | Sum of duplicate occurrences: %d",
                words.length, distinctDuplicates, totalDuplicateOccurrences));
    }

    private String normalize(String text) {
        // Lowercase and keep letters/digits/apostrophes inside words, but drop punctuation as separators.
        // First replace all non letter/digit/apostrophe with space:
        String lowered = text.toLowerCase(Locale.ROOT);
        String withSpaces = lowered.replaceAll("[^\\p{L}\\p{N}']", " ");
        // Collapse multiple spaces:
        return withSpaces.trim().replaceAll("\\s+", " ");
    }

    private void openFromFile(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Open Text File");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Text Files", "*.txt"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        File f = fc.showOpenDialog(stage);
        if (f != null) {
            try {
                String content = Files.readString(f.toPath(), StandardCharsets.UTF_8);
                inputArea.setText(content);
                summaryLabel.setText("Loaded: " + f.getName());
            } catch (IOException ex) {
                showError("Failed to open file:\n" + ex.getMessage());
            }
        }
    }

    private void saveResultsToFile(Stage stage) {
        // Make sure results are current
        analyzeText();

        FileChooser fc = new FileChooser();
        fc.setTitle("Save Results");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        fc.setInitialFileName("duplicate_results_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
        File f = fc.showSaveDialog(stage);
        if (f != null) {
            try {
                List<String> lines = new ArrayList<>();
                lines.add("Duplicate Word Counter Results");
                lines.add("Generated: " + LocalDateTime.now());
                lines.add("");
                lines.add(summaryLabel.getText());
                lines.add("");
                lines.add(String.format("%-30s %s", "Word", "Count"));
                lines.add(String.format("%-30s %s", "----", "-----"));
                for (WordCount wc : duplicatesData) {
                    lines.add(String.format("%-30s %d", wc.getWord(), wc.getCount()));
                }
                Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
                summaryLabel.setText("Results saved to: " + f.getName());
            } catch (IOException ex) {
                showError("Failed to save results:\n" + ex.getMessage());
            }
        }
    }

    private void saveCleanTextToFile(Stage stage) {
        String clean = normalize(inputArea.getText() == null ? "" : inputArea.getText());

        FileChooser fc = new FileChooser();
        fc.setTitle("Save Clean Text");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        fc.setInitialFileName("clean_text_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
        File f = fc.showSaveDialog(stage);
        if (f != null) {
            try {
                Files.writeString(f.toPath(), clean + System.lineSeparator(), StandardCharsets.UTF_8);
                summaryLabel.setText("Clean text saved to: " + f.getName());
            } catch (IOException ex) {
                showError("Failed to save clean text:\n" + ex.getMessage());
            }
        }
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Error");
        a.showAndWait();
    }

    // --- Data holder for the table ---
    public static class WordCount {
        private final SimpleStringProperty word = new SimpleStringProperty();
        private final SimpleIntegerProperty count = new SimpleIntegerProperty();

        public WordCount(String word, int count) {
            this.word.set(word);
            this.count.set(count);
        }

        public String getWord() { return word.get(); }
        public int getCount() { return count.get(); }
        public void setWord(String w) { word.set(w); }
        public void setCount(int c) { count.set(c); }
    }
}

