package com.example.backend.judge;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// One attempt by one user
@Document("submissions")
public record Submission(@Id String id, String userId, String problemSlug,
                         String code, String status, Instant createdAt) {
}