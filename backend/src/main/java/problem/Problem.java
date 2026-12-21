package com.example.backend.problem;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

// One coding question, saved in the "problems" collection
@Document("problems")
public record Problem(
        @Id String id,
        @Indexed(unique = true) String slug,   // used in the URL, e.g. "sum-two-numbers"
        String title,
        String difficulty,
        String statement,
        String sampleInput,
        String sampleOutput) {
}