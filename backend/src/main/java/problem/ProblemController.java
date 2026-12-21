package com.example.backend.problem;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/problems")
public class ProblemController {

    private final ProblemRepository problems;

    public ProblemController(ProblemRepository problems) {
        this.problems = problems;
    }

    // All problems
    @GetMapping
    public List<Problem> list() {
        return problems.findAll();
    }

    // A single problem, or 404 if the slug doesn't exist
    @GetMapping("/{slug}")
    public Problem get(@PathVariable String slug) {
        return problems.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}