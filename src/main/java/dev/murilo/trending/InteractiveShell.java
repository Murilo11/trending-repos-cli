package dev.murilo.trending;

import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.util.function.Supplier;

public class InteractiveShell {

    static final String PROMPT = "trending> ";

    private final BufferedReader in;
    private final PrintStream out;
    private final PrintStream err;
    private final Supplier<TrendingCommand> commandFactory;

    public InteractiveShell(BufferedReader in, PrintStream out, PrintStream err) {
        this(in, out, err, TrendingCommand::new);
    }

    InteractiveShell(BufferedReader in, PrintStream out, PrintStream err, Supplier<TrendingCommand> commandFactory) {
        this.in = in;
        this.out = out;
        this.err = err;
        this.commandFactory = commandFactory;
    }

    public int run() {
        while (true) {
            out.print(PROMPT);
            out.flush();

            String line;
            try {
                line = in.readLine();
            } catch (IOException e) {
                err.println("Erro ao ler a entrada: " + e.getMessage());
                err.flush();
                return 1;
            }

            if (line == null) {
                out.println();
                out.flush();
                return 0;
            }

            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }

            if (isExitCommand(line)) {
                return 0;
            }

            if (line.equalsIgnoreCase("help")) {
                printHelp();
                continue;
            }

            execute(line.split("\\s+"));
        }
    }

    private boolean isExitCommand(String line) {
        return line.equalsIgnoreCase("exit") || line.equalsIgnoreCase("quit");
    }

    private void printHelp() {
        execute(new String[]{"--help"});

        out.println();
        out.println("Comandos:");
        out.println("  -d, --duration  período da busca (DAY, WEEK, MONTH, YEAR)");
        out.println("  -l, --limit     quantidade de repositórios (1 a 100)");
        out.println("  help            mostra esta ajuda");
        out.println("  exit, quit      encerra o modo interativo");
        out.flush();
    }

    private void execute(String[] args) {
        CommandLine commandLine = new CommandLine(commandFactory.get());
        commandLine.setCaseInsensitiveEnumValuesAllowed(true);
        commandLine.setOut(new PrintWriter(out, true));
        commandLine.setErr(new PrintWriter(err, true));

        try {
            commandLine.execute(args);
        } catch (Exception e) {
            err.println("Erro: " + e.getMessage());
            err.flush();
        }
    }
}
