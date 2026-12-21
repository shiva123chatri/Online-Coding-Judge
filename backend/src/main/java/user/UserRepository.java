package com.example.backend.user;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

// Spring writes the database code for these methods for us
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);   // used at login

    boolean existsByEmail(String email);        // used at registration
}