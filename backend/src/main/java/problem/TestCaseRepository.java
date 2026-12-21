package com.example.backend.problem;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TestCaseRepository extends MongoRepository<TestCase, String> {

    List<TestCase> findByProblemSlug(String problemSlug);
}