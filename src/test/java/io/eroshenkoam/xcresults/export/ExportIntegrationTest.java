package io.eroshenkoam.xcresults.export;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.*;

public class ExportIntegrationTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private final ObjectMapper mapper = new ObjectMapper();
    private Path bin;
    private Path bundle;
    private Path output;
    private String log;

    @Before
    public void setUp() throws IOException {
        bin = temp.newFolder("bin").toPath();
        bundle = temp.newFolder("Input.xcresult").toPath();
        output = temp.getRoot().toPath().resolve("results");

        for (String file : List.of("root.json", "plan.json", "summary.json")) {
            copyFixture(file, bundle.resolve(file));
        }
        Files.writeString(bundle.resolve("payload"), "test log");
        copyFixture("xcrun", bin.resolve("xcrun"));
        Files.writeString(bin.resolve("xcodebuild"), "#!/bin/sh\necho 'Xcode 27.0'\n");
        assertTrue(bin.resolve("xcrun").toFile().setExecutable(true));
        assertTrue(bin.resolve("xcodebuild").toFile().setExecutable(true));
    }

    private void copyFixture(String name, Path destination) throws IOException {
        try (InputStream resource = getClass().getResourceAsStream("/export/" + name)) {
            assertNotNull(name, resource);
            Files.copy(resource, destination);
        }
    }

    @Test
    public void exportsXcode27ArraysWithoutValues() throws Exception {
        verifyExport();
    }

    @Test
    public void exportsLegacyEmptyArrays() throws Exception {
        Path file = bundle.resolve("summary.json");
        JsonNode summary = mapper.readTree(file.toFile());
        for (JsonNode node : summary.findParents("_type")) {
            ((ObjectNode) node).putArray("_values");
        }
        mapper.writeValue(file.toFile(), summary);
        verifyExport();
    }

    @Test
    public void visitsSiblingAfterEmptySubtests() throws Exception {
        Path file = bundle.resolve("plan.json");
        JsonNode plan = mapper.readTree(file.toFile());
        ArrayNode tests = (ArrayNode) plan.findValue("tests").get("_values");
        tests.insertObject(0).putObject("subtests").putObject("_type").put("_name", "Array");
        mapper.writeValue(file.toFile(), plan);
        verifyExport();
    }

    @Test
    public void acceptsEmptyActions() throws Exception {
        Files.writeString(bundle.resolve("root.json"), "{\"actions\":{\"_type\":{\"_name\":\"Array\"}}}");
        int status = export();
        assertEquals(log, 0, status);
        assertTrue(log, log.contains("Export information about 0 test summaries"));
    }

    @Test
    public void reportsMissingActions() throws Exception {
        Files.writeString(bundle.resolve("root.json"), "{}");
        int status = export();
        assertNotEquals(log, 0, status);
        assertTrue(log, log.contains("actions"));
    }

    @Test
    public void reportsFailedReferenceRead() throws Exception {
        Files.delete(bundle.resolve("plan.json"));
        int status = export();
        assertNotEquals(log, 0, status);
        assertTrue(log, log.contains("plan.json"));
    }

    private int export() throws Exception {
        ProcessBuilder command = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("xcresults.testClasspath"),
                "io.eroshenkoam.xcresults.XCResults", "export", bundle.toString(), "-o", output.toString());
        command.environment().put("PATH", bin + ":" + command.environment().get("PATH"));
        Path logFile = temp.getRoot().toPath().resolve("export.log");
        Process process = command.redirectErrorStream(true).redirectOutput(logFile.toFile()).start();
        int status = process.waitFor();
        log = Files.readString(logFile);
        return status;
    }

    private void verifyExport() throws Exception {
        int status = export();
        assertEquals(log, 0, status);
        List<Path> results;
        try (Stream<Path> files = Files.list(output)) {
            results = files.filter(p -> p.toString().endsWith("-result.json")).collect(Collectors.toList());
        }
        assertEquals(log, 1, results.size());
        JsonNode result = mapper.readTree(results.get(0).toFile());
        assertEquals("testExample", result.get("name").asText());
        assertEquals("passed", result.get("status").asText());
        JsonNode step = result.get("steps").get(0);
        assertEquals("Tap button", step.get("name").asText());
        JsonNode attachment = step.get("steps").get(0).get("attachments").get(0);
        assertEquals("log.txt", attachment.get("name").asText());
        assertEquals("test log", Files.readString(output.resolve(attachment.get("source").asText())));
    }
}
