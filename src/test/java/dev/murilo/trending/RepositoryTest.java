package dev.murilo.trending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositoryTest {

    private static Repository repository(String description, String language, int stars) {
        return new Repository("owner/repo", description, stars, language, "https://github.com/owner/repo");
    }

    @Test
    void nullDescriptionUsesFallback() {
        String formatted = repository(null, "Java", 1).format();

        assertTrue(formatted.contains("Sem descrição"));
    }

    @Test
    void blankDescriptionUsesFallback() {
        String formatted = repository("   ", "Java", 1).format();

        assertTrue(formatted.contains("Sem descrição"));
    }

    @Test
    void descriptionWithLineFeedIsCollapsedIntoOneLine() {
        String formatted = repository("primeira linha\nsegunda linha", "Java", 1).format();

        assertTrue(formatted.contains("primeira linha segunda linha"));
    }

    @Test
    void descriptionWithCarriageReturnIsCollapsedIntoOneLine() {
        String formatted = repository("primeira linha\rsegunda linha", "Java", 1).format();

        assertTrue(formatted.contains("primeira linha segunda linha"));
    }

    @Test
    void descriptionWithExactly100CharactersIsNotTruncated() {
        String description = "a".repeat(100);

        String formatted = repository(description, "Java", 1).format();

        assertTrue(formatted.contains(description));
        assertFalse(formatted.contains(description + "..."));
    }

    @Test
    void descriptionWith101CharactersIsTruncated() {
        String description = "a".repeat(101);

        String formatted = repository(description, "Java", 1).format();

        assertTrue(formatted.contains("a".repeat(100) + "..."));
        assertFalse(formatted.contains(description));
    }

    @Test
    void nullLanguageUsesNotAvailable() {
        String formatted = repository("descrição", null, 1).format();

        assertTrue(formatted.contains("(N/A)"));
    }

    @Test
    void blankLanguageUsesNotAvailable() {
        String formatted = repository("descrição", "   ", 1).format();

        assertTrue(formatted.contains("(N/A)"));
    }

    @Test
    void starsWithThousandsUseGroupingIndependentOfDefaultLocale() {
        String formatted = repository("descrição", "Java", 1234).format();

        assertTrue(formatted.contains("1,234"));
    }

    @Test
    void formatWithAnsiColorEnabledIncludesEscapeCodes() {
        String formatted = repository("descrição", "Java", 10).format(true);

        assertTrue(formatted.contains("\u001B[33m★\u001B[0m"));
    }

    @Test
    void formatWithAnsiColorDisabledOmitsEscapeCodes() {
        String formatted = repository("descrição", "Java", 10).format(false);

        assertFalse(formatted.contains("\u001B["));
        assertTrue(formatted.startsWith("★ 10"));
    }
}
