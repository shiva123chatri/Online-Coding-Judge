package com.example.backend.judge;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("submissions")
public record Submission(@Id String id, String userId, String problemSlug, String language,
                         String code, String status, String output, Instant createdAt) {

    // A copy of this submission with its result filled in
    public Submission withResult(String newStatus, String newOutput) {
        return new Submission(id, userId, problemSlug, language, code,
                newStatus, newOutput, createdAt);
    }
}