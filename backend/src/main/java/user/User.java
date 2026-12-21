package com.example.backend.user;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

// Each User object is saved as one record in the "users" collection
@Document("users")
public class User {

    @Id
    private String id;              // MongoDB fills this in

    private String name;

    @Indexed(unique = true)         // no two accounts can share an email
    private String email;

    private String passwordHash;    // never store the real password
    private String role;            // "USER" or "ADMIN"

    public User(String name, String email, String passwordHash, String role) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    // Getters let other classes read the values
    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
}
