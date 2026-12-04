package sk.demo.ui.core;

import io.qameta.allure.Allure;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Attaches files to the Allure report (screenshots, traces, videos). */
final class Artifacts {
    private Artifacts() {}

    static void attach(String name, String mime, String ext, Path file) {
        if (file == null || !Files.exists(file)) return;
        try (InputStream in = Files.newInputStream(file)) {
            Allure.addAttachment(name, mime, in, ext);
        } catch (IOException e) {
            System.err.println("Cannot attach " + file + ": " + e.getMessage());
        }
    }
}
