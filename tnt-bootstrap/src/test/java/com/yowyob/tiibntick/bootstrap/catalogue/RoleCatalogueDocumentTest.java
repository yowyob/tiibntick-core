package com.yowyob.tiibntick.bootstrap.catalogue;

import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-218: the role catalogue document is generated from the code and must match it. The test fails when
 * {@code docs/architecture/catalogue-des-roles.md} differs; run it with {@code -Dcatalogue.update=true} to rewrite it.
 */
class RoleCatalogueDocumentTest {

    private static final Path DOCUMENT = Path.of("..", "docs", "architecture", "catalogue-des-roles.md");

    @Test
    @DisplayName("the catalogue lists the 16 TiiBnTick roles, and the document matches the code")
    void documentMatchesTheCode() throws IOException {
        String generated = RoleCatalogueGenerator.generate();

        assertThat(TntRole.values()).as("D-218 + roles chantier: sixteen TiiBnTick roles").hasSize(16);
        for (TntRole role : TntRole.values()) {
            assertThat(generated).contains("### " + role.code() + " — ");
        }

        if (Boolean.getBoolean("catalogue.update")) {
            Files.writeString(DOCUMENT, generated, StandardCharsets.UTF_8);
        }
        assertThat(DOCUMENT).as("run with -Dcatalogue.update=true to create the document").exists();
        assertThat(Files.readString(DOCUMENT, StandardCharsets.UTF_8))
                .as("docs/architecture/catalogue-des-roles.md is out of date: regenerate it (-Dcatalogue.update=true)")
                .isEqualTo(generated);
    }

    @Test
    @DisplayName("no permission is declared without being enforced, none is required without being declared")
    void noUnresolvedGap() {
        assertThat(RoleCatalogueGenerator.unresolvedGaps()).isEmpty();
    }

    @Test
    @DisplayName("the generation is deterministic")
    void generationIsDeterministic() {
        assertThat(RoleCatalogueGenerator.generate()).isEqualTo(RoleCatalogueGenerator.generate());
    }
}
