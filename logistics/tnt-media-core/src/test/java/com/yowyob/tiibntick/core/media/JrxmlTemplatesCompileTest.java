package com.yowyob.tiibntick.core.media;

import net.sf.jasperreports.engine.JasperCompileManager;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every bundled JRXML template must compile with the JasperReports version in use.
 * The templates use the JasperReports 6 format; JasperReports 7 cannot load it, so this
 * test also guards against an accidental major upgrade of the library.
 */
class JrxmlTemplatesCompileTest {

    private static final Path TEMPLATES = Path.of("src/main/resources/templates");

    @Test
    void everyBundledTemplateCompiles() throws Exception {
        List<Path> templates;
        try (Stream<Path> files = Files.list(TEMPLATES)) {
            templates = files.filter(p -> p.toString().endsWith(".jrxml")).sorted().toList();
        }
        assertThat(templates).as("bundled JRXML templates").isNotEmpty();
        for (Path template : templates) {
            try (InputStream in = Files.newInputStream(template)) {
                assertThat(JasperCompileManager.compileReport(in))
                        .as("template %s", template.getFileName())
                        .isNotNull();
            } catch (IOException e) {
                throw new AssertionError("Cannot read " + template, e);
            }
        }
    }
}
