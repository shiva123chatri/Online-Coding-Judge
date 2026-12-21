package com.example.backend.judge;

import com.example.backend.problem.ProblemRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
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

    private final ProblemRepository problems;
    private final SubmissionRepository submissions;
    private final StringRedisTemplate redis;

    public SubmitController(ProblemRepository problems, SubmissionRepository submissions,
                            StringRedisTemplate redis) {
        this.problems = problems;
        this.submissions = submissions;
        this.redis = redis;
    }

    // Saves the code, adds it to the queue and replies at once
    @PostMapping("/problems/{slug}/submit")
    public Submission submit(@PathVariable String slug,
                             @Valid @RequestBody CodeRequest request,
                             @AuthenticationPrincipal Jwt jwt) {
        if (problems.findBySlug(slug).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        Submission saved = submissions.save(new Submission(null, jwt.getSubject(), slug,
                request.language(), request.code(), "Queued", "", Instant.now()));
        redis.opsForList().leftPush(JudgeWorker.QUEUE, saved.id());
        return saved;
    }

    // The browser calls this to check progress
    @GetMapping("/submissions/{id}")
    public Submission get(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        return submissions.findById(id)
                .filter(s -> s.userId().equals(jwt.getSubject()))   // owner only
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/problems/{slug}/submissions")
    public List<Submission> history(@PathVariable String slug, @AuthenticationPrincipal Jwt jwt) {
        return submissions.findByUserIdAndProblemSlugOrderByCreatedAtDesc(jwt.getSubject(), slug);
    }
}