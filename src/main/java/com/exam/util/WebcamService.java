package com.exam.util;

import com.github.sarxos.webcam.Webcam;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

public class WebcamService {

    private Webcam webcam;
    private volatile boolean running = false;
    private Thread captureThread;
    private volatile Consumer<Image> frameConsumer;

    private volatile boolean recording = false;
    private Path recordingDir;
    private int frameCount = 0;

    /**
     * Opens the default webcam and starts capturing frames at ~10 fps.
     * Each frame is converted to a JavaFX Image and delivered to {@code onFrame}
     * on the JavaFX Application Thread.
     *
     * @return true if the webcam opened successfully, false if none found or error.
     */
    public boolean start(Consumer<Image> onFrame) {
        this.frameConsumer = onFrame;
        try {
            webcam = Webcam.getDefault();
            if (webcam == null) return false;
            webcam.setViewSize(new Dimension(320, 240));
            webcam.open();
            running = true;
            startCaptureThread();
            return true;
        } catch (Exception e) {
            System.err.println("[WebcamService] Failed to start: " + e.getMessage());
            running = false;
            webcam  = null;
            return false;
        }
    }

    private void startCaptureThread() {
        captureThread = new Thread(() -> {
            while (running && !Thread.currentThread().isInterrupted()) {
                try {
                    if (webcam != null && webcam.isOpen()) {
                        BufferedImage img = webcam.getImage();
                        if (img != null) {
                            if (recording && recordingDir != null) {
                                saveFrameToDisk(img);
                            }
                            WritableImage fxImage = SwingFXUtils.toFXImage(img, null);
                            Consumer<Image> consumer = frameConsumer;
                            if (consumer != null) {
                                Platform.runLater(() -> consumer.accept(fxImage));
                            }
                        }
                    }
                    Thread.sleep(100); // ~10 fps
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.err.println("[WebcamService] Capture error: " + e.getMessage());
                }
            }
        }, "webcam-capture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    /**
     * Starts saving every captured frame as a JPEG to a timestamped directory
     * under {@code uploads/webcam_recordings/}.
     */
    public void startRecording(String examTitle) {
        if (!isRunning()) return;
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String safeName  = examTitle.replaceAll("[^a-zA-Z0-9]", "_");
        recordingDir     = Paths.get("uploads/webcam_recordings/" + safeName + "_" + timestamp);
        try {
            Files.createDirectories(recordingDir);
            frameCount = 0;
            recording  = true;
        } catch (IOException e) {
            System.err.println("[WebcamService] Could not create recording directory: " + e.getMessage());
        }
    }

    public void stopRecording() {
        recording = false;
    }

    public boolean isRecording() {
        return recording;
    }

    public boolean isRunning() {
        return running && webcam != null && webcam.isOpen();
    }

    public void stop() {
        running       = false;
        recording     = false;
        frameConsumer = null; // nulled so any queued Platform.runLater() calls become no-ops
        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
        // Close webcam hardware on a background thread — avoids blocking the FX thread.
        Webcam w = webcam;
        webcam = null;
        if (w != null) {
            Thread closer = new Thread(() -> {
                try { w.close(); } catch (Exception ignored) {}
            }, "webcam-close");
            closer.setDaemon(true);
            closer.start();
        }
    }

    private void saveFrameToDisk(BufferedImage img) {
        try {
            Path framePath = recordingDir.resolve(String.format("frame_%05d.jpg", frameCount++));
            ImageIO.write(img, "JPEG", framePath.toFile());
        } catch (IOException e) {
            // Non-fatal: skip this frame if disk write fails.
        }
    }
}
