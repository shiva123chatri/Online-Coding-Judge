package com.example.backend.judge;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.example.backend.problem.TestCaseRepository;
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
    private final TestCaseRepository testCases;
    private final CodeRunner runner;

    public SubmitController(ProblemRepository problems, TestCaseRepository testCases,
                            CodeRunner runner) {
        this.problems = problems;
        this.testCases = testCases;
        this.runner = runner;
    }

    @PostMapping("/problems/{slug}/submit")
    public Verdict submit(@PathVariable String slug,
                          @Valid @RequestBody Submission submission) throws Exception {
        Problem problem = problems.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

               // First the sample, whose output the user may see
        var sample = runner.runPython(submission.code(), problem.sampleInput());
        String status = judge(sample, problem.sampleOutput());
        if (!status.equals("Accepted")) {
            return new Verdict(status, sample.output());
        }

        // Then the secret tests. Stop at the first failure.
        int number = 1;
        for (var test : testCases.findByProblemSlug(slug)) {
            var result = runner.runPython(submission.code(), test.input());
            status = judge(result, test.output());
            if (!status.equals("Accepted")) {
                // Send no output, so hidden data cannot leak
                return new Verdict(status + " on hidden test " + number, "");
            }
            number++;
        }
        return new Verdict("Accepted", sample.output());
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