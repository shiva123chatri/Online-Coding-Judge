package com.example.backend.judge;

import com.example.backend.problem.Problem;
import com.example.backend.problem.ProblemRepository;
import com.example.backend.problem.TestCaseRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SubmitController {

    public record CodeRequest(
            @NotNull @Pattern(regexp = "python|cpp|java") String language,
            @NotBlank @Size(max = 20_000) String code) {
    }

    public record Verdict(String status, String output) {
    }

    private final ProblemRepository problems;
    private final TestCaseRepository testCases;
    private final SubmissionRepository submissions;
    private final CodeRunner runner;

    public SubmitController(ProblemRepository problems, TestCaseRepository testCases,
                            SubmissionRepository submissions, CodeRunner runner) {
        this.problems = problems;
        this.testCases = testCases;
        this.submissions = submissions;
        this.runner = runner;
    }

    @PostMapping("/problems/{slug}/submit")
    public Verdict submit(@PathVariable String slug,
                          @Valid @RequestBody CodeRequest request,
                          @AuthenticationPrincipal Jwt jwt) throws Exception {
        Problem problem = problems.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        Verdict verdict = evaluate(problem, request);

        submissions.save(new Submission(null, jwt.getSubject(), slug, request.language(),
                request.code(), verdict.status(), Instant.now()));
        return verdict;
    }

    @GetMapping("/problems/{slug}/submissions")
    public List<Submission> history(@PathVariable String slug, @AuthenticationPrincipal Jwt jwt) {
        return submissions.findByUserIdAndProblemSlugOrderByCreatedAtDesc(jwt.getSubject(), slug);
    }

    // Runs the sample first, then the hidden tests
    private Verdict evaluate(Problem problem, CodeRequest request) throws Exception {
        var sample = runner.run(request.language(), request.code(), problem.sampleInput());
        String status = judge(sample, problem.sampleOutput());
        if (!status.equals("Accepted")) {
            return new Verdict(status, sample.output());
        }

        int number = 1;
        for (var test : testCases.findByProblemSlug(problem.slug())) {
            var result = runner.run(request.language(), request.code(), test.input());
            status = judge(result, test.output());
            if (!status.equals("Accepted")) {
                return new Verdict(status + " on hidden test " + number, "");
            }
            number++;
        }
        return new Verdict("Accepted", sample.output());
    }

    private String judge(CodeRunner.Result result, String expected) {
        if (result.timedOut()) return "Time Limit Exceeded";
        if (result.exitCode() == CodeRunner.COMPILE_ERROR) return "Compilation Error";
        if (result.exitCode() == 125) return "Judge Error";
        if (result.exitCode() == 137) return "Memory Limit Exceeded";
        if (result.exitCode() != 0) return "Runtime Error";
        return result.output().strip().equals(expected.strip()) ? "Accepted" : "Wrong Answer";
    }
}