package io.eroshenkoam.xcresults.broken;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.TestResult;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class BrokenPostProcessorTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void matchesTracePatternAgainstTrace() throws IOException {
        assertStatus(Status.BROKEN, new StatusDetails().setMessage("Failure").setTrace("Runner.swift:42"));
    }

    @Test
    public void ignoresTracePatternInMessage() throws IOException {
        assertStatus(Status.FAILED, new StatusDetails().setMessage("Runner.swift:42").setTrace("Test.swift:10"));
    }

    @Test
    public void matchesMessagePatternWithoutTrace() throws IOException {
        assertStatus(Status.BROKEN, new StatusDetails().setMessage("Timeout after 30s"));
    }

    @Test
    public void keepsFailureWithoutStatusDetails() throws IOException {
        assertStatus(Status.FAILED, null);
    }

    private void assertStatus(Status expected, StatusDetails details) throws IOException {
        Path output = temp.getRoot().toPath();
        Path config = output.resolve("broken.json");
        Files.writeString(config, "{\"matchers\":[{\"messageRegexp\":\"Timeout.*\",\"traceRegexp\":\"Runner.*\"}]}");
        TestResult result = new TestResult().setStatus(Status.FAILED).setStatusDetails(details);
        Path file = output.resolve("test-result.json");
        ObjectMapper mapper = new ObjectMapper();
        mapper.writeValue(file.toFile(), result);

        new BrokenPostProcessor(config.toString()).processTestResults(output, Map.of(file, result));

        assertEquals(expected, result.getStatus());
        assertEquals(expected, mapper.readValue(file.toFile(), TestResult.class).getStatus());
    }
}
