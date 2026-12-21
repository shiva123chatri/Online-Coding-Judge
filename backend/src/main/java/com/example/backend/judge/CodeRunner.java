package com.example.backend.judge;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

@Component
public class CodeRunner {

    private static final int OUTPUT_LIMIT_BYTES = 65_536;
    public static final int COMPILE_ERROR = 100;   // our own exit code

    public record Result(String output, int exitCode, boolean timedOut) {
    }

    // How to run each language. Time limits include startup and compiling.
    private record Language(String file, String image, String memory, int seconds, String command) {
    }

    private Language settings(String language) {
        return switch (language) {
            case "python" -> new Language("main.py", "python:3.13-alpine", "128m", 10,
                    "python /code/main.py");
            case "cpp" -> new Language("main.cpp", "gcc:14", "256m", 20,
                    "g++ -O2 /code/main.cpp -o /tmp/main || exit 100; /tmp/main");
            case "java" -> new Language("Main.java", "eclipse-temurin:21-jdk-alpine", "256m", 20,
                    "javac -d /tmp /code/Main.java || exit 100; java -cp /tmp Main");
            default -> throw new IllegalArgumentException("Unknown language");
        };
    }

    // Kept so the earlier tests still work
    public Result runPython(String code, String input) throws Exception {
        return run("python", code, input);
    }

    public Result run(String language, String code, String input) throws Exception {
        Language lang = settings(language);

        Path folder = Files.createTempDirectory("judge");
        Path codeFile = Files.writeString(folder.resolve(lang.file()), code);
        Path inputFile = Files.writeString(folder.resolve("input.txt"), input);
        folder.toFile().setReadable(true, false);
        folder.toFile().setExecutable(true, false);

        String name = "judge-" + UUID.randomUUID();

        try {
            List<String> command = new ArrayList<>(List.of(
                    "docker", "run", "--rm", "-i", "--name", name,
                    "--network", "none",
                    "--memory", lang.memory(), "--memory-swap", lang.memory(),
                    "--cpus", "1",
                    "--pids-limit", "64",
                    "--read-only",
                    "--tmpfs", "/tmp:exec,size=64m",   // space for compiled files
                    "--user", "65534:65534",
                    "--cap-drop", "ALL",
                    "--security-opt", "no-new-privileges",
                    "-v", folder.toAbsolutePath() + ":/code:ro"));
            command.addAll(List.of(lang.image(), "sh", "-c", lang.command()));

            Process process = new ProcessBuilder(command)
                    .redirectInput(inputFile.toFile())
                    .redirectErrorStream(true)
                    .start();

            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(process));

            boolean finished = process.waitFor(lang.seconds(), TimeUnit.SECONDS);
            if (!finished) {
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

     // Reads the output, keeping only the first 64 KB.
    // If the process is killed (a timeout), the stream closes, and we keep what we have.
    private String read(Process process) {
        var buffer = new ByteArrayOutputStream();

        try (var stream = process.getInputStream()) {
            byte[] chunk = new byte[8192];
            int count;

            // Keep reading even after the limit, so the program is never blocked
            while ((count = stream.read(chunk)) != -1) {
                int room = OUTPUT_LIMIT_BYTES - buffer.size();
                if (room > 0) {
                    buffer.write(chunk, 0, Math.min(count, room));
                }
            }
        } catch (IOException e) {
            // The stream was closed because the process was stopped: use what we read
        }

        return buffer.toString();
    }
}