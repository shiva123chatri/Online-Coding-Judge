package com.example.backend.problem;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProblemRepository extends MongoRepository<Problem, String> {

    Optional<Problem> findBySlug(String slug);
}