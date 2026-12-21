# Online Coding Judge

A web app for solving programming problems in Python, C++, and Java. Submit code to receive a verdict against sample and hidden test cases.

## Features

- User registration and login with JWT authentication
- Code execution in Docker containers with network access disabled and time and memory limits
- Sample and hidden test cases
- Redis-backed submission queue and background judge worker
- Submission history and per-user rate limiting
- Monaco code editor and an admin page for adding problems

## Tech stack

- **Backend:** Java 21, Spring Boot
- **Data and queue:** MongoDB, Redis
- **Execution:** Docker
- **Frontend:** React, Vite, Monaco Editor

## How it works

The browser sends submissions to the Spring Boot API. The API queues them in Redis, and the judge worker runs the submitted code in a Docker container before returning the verdict.

## Run locally

Prerequisites: Java 21, Node.js/npm, and Docker Desktop.

1. Start MongoDB and Redis:

   ```powershell
   docker compose up -d
   ```

2. Download the language images used by the judge:

   ```powershell
   docker pull python:3.13-alpine
   docker pull gcc:14
   docker pull eclipse-temurin:21-jdk-alpine
   ```

3. Create `backend/secrets.properties` with a private JWT signing secret of at least 32 characters:

   ```properties
   jwt.secret=replace-with-a-private-random-string-of-at-least-32-characters
   ```

   Do not commit this file or share the secret.

4. Start the backend from the `backend` directory:

   ```powershell
   .\mvnw spring-boot:run
   ```

5. In another terminal, start the frontend from the `frontend` directory:

   ```powershell
   npm install
   npm run dev
   ```

6. Open [http://localhost:5173](http://localhost:5173).

## Limitations and security

- Only one submission is judged at a time.
- A queued job may be lost if the app stops while it is being judged.
- Containers share the host kernel. This setup is not suitable for running untrusted code in a public production service; Docker containers alone are not a complete security boundary.
