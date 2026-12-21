package com.example.backend.judge;

import com.example.backend.problem.Problem;
import com.example.backend.problem.ProblemRepository;
import com.example.backend.problem.TestCaseRepository;
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

// Takes submissions from the queue and judges them
@Configuration
@EnableScheduling
public class JudgeWorker {

    public static final String QUEUE = "judge-queue";

    private record Verdict(String status, String output) {
    }

    private final ProblemRepository problems;
    private final TestCaseRepository testCases;
    private final SubmissionRepository submissions;
    private final CodeRunner runner;
    private final StringRedisTemplate redis;

    public JudgeWorker(ProblemRepository problems, TestCaseRepository testCases,
                       SubmissionRepository submissions, CodeRunner runner,
                       StringRedisTemplate redis) {
        this.problems = problems;
        this.testCases = testCases;
        this.submissions = submissions;
        this.runner = runner;
        this.redis = redis;
    }

    @Scheduled(fixedDelay = 100)
    public void processNext() {
        // Waits up to one second for a submission
        String id = redis.opsForList().rightPop(QUEUE, Duration.ofSeconds(1));
        if (id == null) return;

        submissions.findById(id).ifPresent(submission -> {
            submissions.save(submission.withResult("Running", ""));
            try {
                Problem problem = problems.findBySlug(submission.problemSlug()).orElseThrow();
                Verdict verdict = evaluate(problem, submission);
                submissions.save(submission.withResult(verdict.status(), verdict.output()));
            } catch (Exception e) {
                submissions.save(submission.withResult("Judge Error", ""));
            }
        });
    }

    // Runs the sample first, then the hidden tests
    private Verdict evaluate(Problem problem, Submission s) throws Exception {
        var sample = runner.run(s.language(), s.code(), problem.sampleInput());
        String status = judge(sample, problem.sampleOutput());
        if (!status.equals("Accepted")) {
            return new Verdict(status, sample.output());
        }

        int number = 1;
        for (var test : testCases.findByProblemSlug(problem.slug())) {
            status = judge(runner.run(s.language(), s.code(), test.input()), test.output());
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