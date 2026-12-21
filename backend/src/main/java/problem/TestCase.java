package com.example.backend.problem;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// A secret test, never sent to the browser
@Document("testcases")
public record TestCase(@Id String id, String problemSlug, String input, String output) {
}