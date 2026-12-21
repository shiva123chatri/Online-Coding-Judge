package com.example.backend.judge;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.problem.Problem;
import com.example.backend.problem.ProblemRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
public class SubmitController {

    public record Submission(@NotBlank @Size(max = 20_000) String code) {
    }

    public record Verdict(String status, String output) {
    }

    private final ProblemRepository problems;
    private final CodeRunner runner;

    public SubmitController(ProblemRepository problems, CodeRunner runner) {
        this.problems = problems;
        this.runner = runner;
    }

    @PostMapping("/problems/{slug}/submit")
    public Verdict submit(@PathVariable String slug,
                          @Valid @RequestBody Submission submission) throws Exception {
        Problem problem = problems.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        var result = runner.runPython(submission.code(), problem.sampleInput());
        return new Verdict(judge(result, problem.sampleOutput()), result.output());
    }

    // Turns what happened into a verdict
    private String judge(CodeRunner.Result result, String expected) {
        if (result.timedOut()) return "Time Limit Exceeded";
        if (result.exitCode() == 125) return "Judge Error";        // Docker itself failed
        if (result.exitCode() == 137) return "Memory Limit Exceeded"; // process was killed
        if (result.exitCode() != 0) return "Runtime Error";

        boolean correct = result.output().strip().equals(expected.strip());
        return correct ? "Accepted" : "Wrong Answer";
    }
}