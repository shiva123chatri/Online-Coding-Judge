package com.example.backend.judge;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

@Component
public class CodeRunner {

    private static final int TIME_LIMIT_SECONDS = 10;     // includes container startup
    private static final int OUTPUT_LIMIT_BYTES = 65_536;

    // What happened when the code ran
    public record Result(String output, int exitCode, boolean timedOut) {
    }

    public Result runPython(String code, String input) throws Exception {
        // Put the code and input in a temporary folder
        Path folder = Files.createTempDirectory("judge");
        Path codeFile = Files.writeString(folder.resolve("main.py"), code);
        Path inputFile = Files.writeString(folder.resolve("input.txt"), input);
        folder.toFile().setReadable(true, false);     // lets the container user read it
        folder.toFile().setExecutable(true, false);

        String name = "judge-" + UUID.randomUUID();

        try {
            Process process = new ProcessBuilder(
                    "docker", "run", "--rm", "-i", "--name", name,
                    "--network", "none",                          // no internet
                    "--memory", "128m", "--memory-swap", "128m",  // memory limit
                    "--cpus", "1",
                    "--pids-limit", "32",                         // stops fork bombs
                    "--read-only",                                // cannot write files
                    "--user", "65534:65534",                      // not the admin user
                    "--cap-drop", "ALL",
                    "--security-opt", "no-new-privileges",
                    "-v", folder.toAbsolutePath() + ":/code:ro",
                    "python:3.13-alpine", "python", "/code/main.py")
                    .redirectInput(inputFile.toFile())
                    .redirectErrorStream(true)                    // errors with output
                    .start();

            // Read the output while the program runs
            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(process));

            boolean finished = process.waitFor(TIME_LIMIT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                // Remove the container itself, not only the docker command
                new ProcessBuilder("docker", "rm", "-f", name).start().waitFor();
                process.destroyForcibly();
            }

            int exitCode = process.waitFor();
            return new Result(output.get(), exitCode, !finished);
        } finally {
            Files.deleteIfExists(codeFile);
            Files.deleteIfExists(inputFile);
            Files.deleteIfExists(folder);
        }
    }

    // Keeps the first 64 KB and throws away the rest
    private String read(Process process) {
        try (var stream = process.getInputStream()) {
            String text = new String(stream.readNBytes(OUTPUT_LIMIT_BYTES));
            stream.transferTo(OutputStream.nullOutputStream());
            return text;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}