package com.example.backend.judge;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CodeRunnerTest {

    private final CodeRunner runner = new CodeRunner();

    @Test
    void addsTwoNumbers() throws Exception {
        var result = runner.runPython("print(sum(map(int, input().split())))", "2 3");
        assertEquals("5", result.output().trim());
    }

    @Test
    void stopsAnInfiniteLoop() throws Exception {
        var result = runner.runPython("while True: pass", "");
        assertTrue(result.timedOut());
    }
}