package dev.murilo.trending;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InteractiveShellTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();
    private final StubGithubClient githubClient = new StubGithubClient();

    @Test
    void exitsWithCode0OnEndOfInput() {
        assertEquals(0, runWithInput(""));
    }

    @Test
    void exitsWithCode0OnExitCommand() {
        assertEquals(0, runWithInput("exit\n"));
    }

    @Test
    void exitsWithCode0OnQuitCommand() {
        assertEquals(0, runWithInput("quit\n"));
    }

    @Test
    void ignoresBlankLines() {
        assertEquals(0, runWithInput("\n\n   \nexit\n"));

        assertTrue(githubClient.limits.isEmpty());
    }

    @Test
    void helpShowsDurationOption() {
        assertEquals(0, runWithInput("help\nexit\n"));

        assertTrue(outText().contains("--duration"));
    }

    @Test
    void invalidOptionShowsErrorAndKeepsRunning() {
        githubClient.repositories = List.of(repository());

        int exitCode = runWithInput("--invalida\n-l 1\nexit\n");

        assertEquals(0, exitCode);
        assertFalse(errText().isBlank());
        assertTrue(outText().contains("owner/repo"));
    }

    @Test
    void invalidDurationShowsErrorAndKeepsRunning() {
        int exitCode = runWithInput("-d INVALID\nexit\n");

        assertEquals(0, exitCode);
        assertFalse(errText().isBlank());
        assertTrue(githubClient.limits.isEmpty());
    }

    @Test
    void invalidLimitShowsErrorAndKeepsRunning() {
        githubClient.repositories = List.of(repository());

        int exitCode = runWithInput("-l 0\n-l 1\nexit\n");

        assertEquals(0, exitCode);
        assertTrue(errText().contains("entre 1 e 100"));
        assertTrue(outText().contains("owner/repo"));
        assertEquals(List.of(1), githubClient.limits);
    }

    @Test
    void successfulSearchPrintsRepositories() {
        githubClient.repositories = List.of(repository());

        int exitCode = runWithInput("-l 1\nexit\n");

        assertEquals(0, exitCode);
        assertTrue(outText().contains("owner/repo"));
        assertTrue(errText().isBlank());
    }

    @Test
    void optionsDoNotLeakBetweenCommands() {
        runWithInput("-l 5\n-d MONTH\nexit\n");

        assertEquals(List.of(5, 10), githubClient.limits);
    }

    private int runWithInput(String input) {
        InteractiveShell shell = new InteractiveShell(
                new BufferedReader(new StringReader(input)),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                () -> new TrendingCommand(githubClient)
        );

        return shell.run();
    }

    private String outText() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String errText() {
        return err.toString(StandardCharsets.UTF_8);
    }

    private static Repository repository() {
        return new Repository("owner/repo", "descrição", 42, "Java", "https://github.com/owner/repo");
    }

    private static final class StubGithubClient extends GithubClient {

        private final List<Integer> limits = new ArrayList<>();
        private List<Repository> repositories = List.of();

        @Override
        public List<Repository> searchTrending(LocalDate cutoff, int limit) {
            limits.add(limit);
            return repositories;
        }
    }
}
