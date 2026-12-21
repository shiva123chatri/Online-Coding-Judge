package com.example.backend.problem;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/problems")
public class ProblemController {

    public record Test(@NotBlank String input, @NotBlank String output) {
    }

    public record NewProblem(
            @NotBlank @Pattern(regexp = "[a-z0-9-]+") String slug,
            @NotBlank String title,
            @NotBlank String difficulty,
            @NotBlank String statement,
            @NotBlank String sampleInput,
            @NotBlank String sampleOutput,
            @NotEmpty List<@Valid Test> tests) {
    }

    private final ProblemRepository problems;
    private final TestCaseRepository testCases;

    public ProblemController(ProblemRepository problems, TestCaseRepository testCases) {
        this.problems = problems;
        this.testCases = testCases;
    }

    @GetMapping
    public List<Problem> list() {
        return problems.findAll();
    }

    @GetMapping("/{slug}")
    public Problem get(@PathVariable String slug) {
        return problems.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // Admin only (enforced in SecurityConfig)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Problem create(@Valid @RequestBody NewProblem p) {
        if (problems.findBySlug(p.slug()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug already used");
        }

        Problem saved = problems.save(new Problem(null, p.slug(), p.title(), p.difficulty(),
                p.statement(), p.sampleInput(), p.sampleOutput()));
        testCases.saveAll(p.tests().stream()
                .map(t -> new TestCase(null, p.slug(), t.input(), t.output()))
                .toList());
        return saved;
    }
}