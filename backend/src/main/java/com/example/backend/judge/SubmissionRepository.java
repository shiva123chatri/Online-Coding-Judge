package com.example.backend.judge;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SubmissionRepository extends MongoRepository<Submission, String> {

    // One user's attempts at one problem, newest first
    List<Submission> findByUserIdAndProblemSlugOrderByCreatedAtDesc(String userId, String problemSlug);
}