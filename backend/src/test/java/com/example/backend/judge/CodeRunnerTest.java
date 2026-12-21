package com.example.backend.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

// Each test runs real code in a real container
class CodeRunnerTest {

    private final CodeRunner runner = new CodeRunner();

    @Test
    void addsTwoNumbers() throws Exception {
        var result = runner.runPython("print(sum(map(int, input().split())))", "2 3");
        assertEquals("5", result.output().strip());
    }

    @Test
    void stopsAnInfiniteLoop() throws Exception {
        var result = runner.runPython("while True: pass", "");
        assertTrue(result.timedOut());
    }

    @Test
    void blocksNetworkAccess() throws Exception {
        var result = runner.runPython("""
                import socket
                try:
                    socket.create_connection(("1.1.1.1", 53), timeout=3)
                    print("allowed")
                except OSError:
                    print("blocked")
                """, "");
        assertEquals("blocked", result.output().strip());
    }

    @Test
    void blocksWritingToTheCodeFolder() throws Exception {
        var result = runner.runPython("""
                try:
                    open("/code/hack.txt", "w")
                    print("allowed")
                except OSError:
                    print("blocked")
                """, "");
        assertEquals("blocked", result.output().strip());
    }

    // Tries to start 200 processes, which is above the limit of 64
    @Test
    void limitsTheNumberOfProcesses() throws Exception {
        var result = runner.runPython("""
                import os, time
                try:
                    for _ in range(200):
                        if os.fork() == 0:
                            time.sleep(2)
                            os._exit(0)
                    print("allowed")
                except OSError:
                    print("blocked")
                """, "");
        assertEquals("blocked", result.output().strip());
    }

    // Asks for 500 MB when the limit is 128 MB
    @Test
    void limitsMemory() throws Exception {
        var result = runner.runPython("data = bytearray(500 * 1024 * 1024)", "");
        boolean stopped = result.exitCode() == 137 || result.output().contains("MemoryError");
        assertTrue(stopped);
    }

    @Test
    void cutsOffHugeOutput() throws Exception {
        var result = runner.runPython("print('x' * 1_000_000)", "");
        assertEquals(65_536, result.output().length());
    }
}