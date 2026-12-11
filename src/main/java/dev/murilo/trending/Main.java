package dev.murilo.trending;

import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.InputStreamReader;


public class Main {
    public static void main(String[] args) {

        int exitCode;

        if (args.length == 0) {
            exitCode = new InteractiveShell(
                    new BufferedReader(new InputStreamReader(System.in)),
                    System.out,
                    System.err
            ).run();
        } else {
            CommandLine commandLine = new CommandLine(new TrendingCommand());

            commandLine.setCaseInsensitiveEnumValuesAllowed(true);

            exitCode = commandLine.execute(args);
        }

        System.exit(exitCode);


    }
}
