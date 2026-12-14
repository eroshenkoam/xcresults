package io.eroshenkoam.xcresults.export;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class Allure2ExportFormatterTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void formatsTopLevelFailureWithoutParsableTimestamp() throws Exception {
        final TestResult result = format(summary("not a date", "2026-11-24T10:00:01.000+0100"));

        assertEquals(Status.FAILED, result.getStatus());
        assertEquals(List.of("Failed", "Step"), stepNames(result));
    }

    @Test
    public void formatsTopLevelFailureNextToStepWithoutFinishTime() throws Exception {
        final TestResult result = format(summary("2026-11-24T10:00:05.000+0100", null));

        assertEquals(Status.FAILED, result.getStatus());
        assertEquals(List.of("Failed", "Step"), stepNames(result));
    }

    @Test
    public void placesFailureBetweenStepsByTime() throws Exception {
        final String json = "{"
                + "\"identifier\":{\"_value\":\"Suite/testExample()\"},"
                + "\"testStatus\":{\"_value\":\"Failure\"},"
                + "\"activitySummaries\":{\"_values\":["
                + step("First", "2026-11-24T10:00:00.000+0100", "2026-11-24T10:00:01.000+0100") + ","
                + step("Second", "2026-11-24T10:00:03.000+0100", "2026-11-24T10:00:04.000+0100")
                + "]},"
                + failures("2026-11-24T10:00:02.000+0100")
                + "}";

        assertEquals(List.of("First", "Failed", "Second"), stepNames(format(json)));
    }

    private TestResult format(final String json) throws Exception {
        final JsonNode node = mapper.readTree(json);
        return new Allure2ExportFormatter().format(new ExportMeta(), node);
    }

    private static List<String> stepNames(final TestResult result) {
        return result.getSteps().stream().map(StepResult::getName).collect(java.util.stream.Collectors.toList());
    }

    private static String summary(final String failureTimestamp, final String stepFinish) {
        return "{"
                + "\"identifier\":{\"_value\":\"Suite/testExample()\"},"
                + "\"testStatus\":{\"_value\":\"Failure\"},"
                + "\"activitySummaries\":{\"_values\":["
                + step("Step", "2026-11-24T10:00:00.000+0100", stepFinish)
                + "]},"
                + failures(failureTimestamp)
                + "}";
    }

    private static String step(final String title, final String start, final String finish) {
        return "{"
                + "\"title\":{\"_value\":\"" + title + "\"},"
                + "\"uuid\":{\"_value\":\"" + title + "-uuid\"},"
                + "\"start\":{\"_value\":\"" + start + "\"}"
                + (finish == null ? "" : ",\"finish\":{\"_value\":\"" + finish + "\"}")
                + "}";
    }

    private static String failures(final String timestamp) {
        return "\"failureSummaries\":{\"_values\":[{"
                + "\"uuid\":{\"_value\":\"failure-uuid\"},"
                + "\"message\":{\"_value\":\"Failed\"},"
                + "\"isTopLevelFailure\":{\"_value\":\"true\"},"
                + "\"timestamp\":{\"_value\":\"" + timestamp + "\"}"
                + "}]}";
    }
}
