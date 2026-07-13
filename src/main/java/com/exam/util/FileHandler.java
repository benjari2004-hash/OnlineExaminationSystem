package com.exam.util;

import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

public class FileHandler {

    private static final String UPLOAD_DIR          = "uploads/";
    private static final String QUESTIONS_DIR       = UPLOAD_DIR + "questions/";
    private static final String ANSWERS_DIR         = UPLOAD_DIR + "answers/";
    private static final String QUESTION_IMAGES_DIR = UPLOAD_DIR + "question_images/";

    private static final long        MAX_FILE_BYTES   = 20 * 1024 * 1024L; // 20 MB
    private static final Set<String> ALLOWED_IMG_EXTS =
            Set.of("png", "jpg", "jpeg", "gif", "bmp");

    private FileHandler() {}

    public static void initDirectories() {
        createDir(QUESTIONS_DIR);
        createDir(ANSWERS_DIR);
        createDir(QUESTION_IMAGES_DIR);
    }

    private static void createDir(String path) {
        File dir = new File(path);
        if (!dir.exists()) dir.mkdirs();
    }

    public static File chooseQuestionFile(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Question File");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Supported Files", "*.pdf", "*.docx", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                new FileChooser.ExtensionFilter("Word Documents", "*.docx"),
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        return chooser.showOpenDialog(stage);
    }

    public static File chooseAnswerImage(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Answer Image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        return chooser.showOpenDialog(stage);
    }

    /** Opens a file picker for per-question images (PNG, JPG, GIF, BMP). */
    public static File chooseQuestionImage(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Question Image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        return chooser.showOpenDialog(stage);
    }

    public static String saveQuestionFile(File source) throws IOException {
        validateExists(source);
        validateSize(source);
        return copyFile(source, QUESTIONS_DIR);
    }

    public static String saveAnswerFile(File source) throws IOException {
        validateExists(source);
        validateSize(source);
        validateImageExtension(source);
        return copyFile(source, ANSWERS_DIR);
    }

    public static String saveQuestionImage(File source) throws IOException {
        validateExists(source);
        validateSize(source);
        validateImageExtension(source);
        return copyFile(source, QUESTION_IMAGES_DIR);
    }

    private static void validateExists(File f) throws IOException {
        if (!f.exists() || !f.isFile())
            throw new IOException("File not found: " + f.getName());
    }

    private static void validateSize(File f) throws IOException {
        if (f.length() > MAX_FILE_BYTES)
            throw new IOException("File is too large (max 20 MB): " + f.getName());
    }

    private static void validateImageExtension(File f) throws IOException {
        String ext = extension(f.getName());
        if (!ALLOWED_IMG_EXTS.contains(ext))
            throw new IOException(
                    "Unsupported file type \"." + ext + "\". Allowed: PNG, JPG, JPEG, GIF, BMP.");
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1).toLowerCase() : "";
    }

    private static String copyFile(File source, String targetDir) throws IOException {
        createDir(targetDir);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        // Strip any path separators from the original filename before storing.
        String safeName = Paths.get(source.getName()).getFileName().toString()
                .replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = Paths.get(targetDir, timestamp + "_" + safeName);
        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString();
    }

    public static boolean fileExists(String filePath) {
        if (filePath == null || filePath.isBlank()) return false;
        return new File(filePath).exists();
    }

    public static String getFileName(String filePath) {
        if (filePath == null || filePath.isBlank()) return "";
        return Paths.get(filePath).getFileName().toString();
    }
}
