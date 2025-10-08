Duplicate Word Counter (JavaFX)

Desktop app that scans sentences/paragraphs to detect duplicate words regardless of case or punctuation. Features a JavaFX UI (TableView results + summary), file input, results export, and normalized text export. Implemented regex-based tokenization and frequency counting with clean, modular Java and the javafx-maven-plugin for easy runs.

Resume-ready description:
Built a JavaFX desktop app that analyzes text to find duplicate words (case-insensitive, punctuation-agnostic) with a clean UI, file open/save, and exportable results; implemented with Java 21, JavaFX (TableView, FileChooser), and Maven.

✨ Features

Case-insensitive, punctuation-agnostic duplicate detection

JavaFX UI: TextArea input, Analyze/Clear buttons, sortable TableView, status summary

File → Open…: load .txt content

File → Save Results…: export timestamped report (summary + duplicates table)

File → Save Clean Text…: export normalized, lowercase, punctuation-stripped text

Helpful errors and ready status messages

🔧 Tech Stack

Language: Java 21 (works with Java 17 as well)

UI: JavaFX (controls, graphics)

Build/Run: Maven + javafx-maven-plugin

I/O: java.nio.file, UTF-8