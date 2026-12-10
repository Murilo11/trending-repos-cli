package dev.murilo.trending;

import picocli.CommandLine;

import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

@CommandLine.Command(name = "trending-repos",version = "1.0.0",description = "Lista os repositórios em alta do GitHub por período",mixinStandardHelpOptions = true)
public class TrendingCommand implements Callable<Integer> {

    @CommandLine.Option(names = {"-d", "--duration"},defaultValue = "WEEK", description = "Período a considerar: ${COMPLETION-CANDIDATES} (padrão: ${DEFAULT-VALUE})")
    private TimeRange duration;

    @CommandLine.Option(names = {"-l", "--limit"}, defaultValue = "10", description = "Quantidade de repositórios a exibir (1 a 100, padrão: ${DEFAULT-VALUE})")
    private int limit;

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec spec;

    private final GithubClient githubClient;

    public TrendingCommand() {
        this(new GithubClient());
    }

    public TrendingCommand(GithubClient githubClient) {
        this.githubClient = githubClient;
    }

    @Override
    public Integer call() {
        PrintWriter out = spec.commandLine().getOut();
        PrintWriter err = spec.commandLine().getErr();

        try {
            if (limit < 1 || limit > 100) {
                throw new CommandLine.ParameterException(spec.commandLine(), "O limite deve estar entre 1 e 100");
            }

            LocalDate cutoff = duration.cutoffDate(LocalDate.now());
            List<Repository> repos = githubClient.searchTrending(cutoff, limit);

            for (int i = 0; i < repos.size(); i++) {
                if (i > 0) {
                    out.println();
                }
                out.println(repos.get(i).format());
            }
            out.flush();

            return 0;
        } catch (TrendingException e) {
            err.println("Erro: " + e.getMessage());
            err.flush();
            return e.getExitCode();
        }
    }
}
