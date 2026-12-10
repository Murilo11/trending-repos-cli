package dev.murilo.trending;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrendingCommandTest {

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @Test
    void limitZeroReturnsExitCode2() {
        int exitCode = execute(commandReturning(List.of()), "--limit", "0");

        assertEquals(2, exitCode);
        assertTrue(err.toString().contains("entre 1 e 100"));
    }

    @Test
    void limitAbove100ReturnsExitCode2() {
        int exitCode = execute(commandReturning(List.of()), "--limit", "101");

        assertEquals(2, exitCode);
        assertTrue(err.toString().contains("entre 1 e 100"));
    }

    @Test
    void invalidDurationReturnsExitCode2() {
        int exitCode = execute(commandReturning(List.of()), "--duration", "INVALID");

        assertEquals(2, exitCode);
        assertFalse(err.toString().isBlank());
    }

    @Test
    void helpReturnsExitCode0AndShowsDurationOption() {
        int exitCode = execute(commandReturning(List.of()), "--help");

        assertEquals(0, exitCode);
        assertTrue(out.toString().contains("--duration"));
    }

    @Test
    void successfulSearchPrintsRepositoriesAndReturnsExitCode0() {
        Repository repository = new Repository(
                "owner/repo",
                "descrição",
                42,
                "Java",
                "https://github.com/owner/repo"
        );

        int exitCode = execute(commandReturning(List.of(repository)));

        assertEquals(0, exitCode);
        assertTrue(out.toString().contains("owner/repo"));
        assertTrue(out.toString().contains("42"));
        assertTrue(err.toString().isBlank());
    }

    @Test
    void multipleRepositoriesHaveBlankLineOnlyBetweenItems() {
        Repository first = new Repository("owner/first", "um", 10, "Java", "https://github.com/owner/first");
        Repository second = new Repository("owner/second", "dois", 5, "Java", "https://github.com/owner/second");

        int exitCode = execute(commandReturning(List.of(first, second)));
        String sep = System.lineSeparator();

        assertEquals(0, exitCode);
        assertEquals(first.format() + sep + sep + second.format() + sep, out.toString());
    }

    private int execute(TrendingCommand command, String... args) {
        CommandLine commandLine = new CommandLine(command);
        commandLine.setOut(new PrintWriter(out, true));
        commandLine.setErr(new PrintWriter(err, true));
        return commandLine.execute(args);
    }

    private static TrendingCommand commandReturning(List<Repository> repositories) {
        return new TrendingCommand(new StubGithubClient(repositories));
    }

    private static final class StubGithubClient extends GithubClient {

        private final List<Repository> repositories;

        private StubGithubClient(List<Repository> repositories) {
            this.repositories = repositories;
        }

        @Override
        public List<Repository> searchTrending(LocalDate cutoff, int limit) {
            return repositories;
        }
    }
}
