package io.eroshenkoam.xcresults.export;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.TestResult;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class Allure2ExportFormatterTest {

    @Test
    public void formatsEmptyArraysWithoutValues() throws Exception {
        final String summaryJson = "{"
                + "\"testStatus\":{\"_value\":\"Success\"},"
                + "\"failureSummaries\":{\"_type\":{\"_name\":\"Array\"}},"
                + "\"activitySummaries\":{\"_type\":{\"_name\":\"Array\"}}}";
        final JsonNode summary = new ObjectMapper().readTree(summaryJson);

        final TestResult result = new Allure2ExportFormatter().format(new ExportMeta(), summary);

        assertEquals(Status.PASSED, result.getStatus());
        assertTrue(result.getSteps().isEmpty());
    }

    @Test
    public void formatsNestedActivityWithEmptyArraysWithoutValues() throws Exception {
        final String summaryJson = "{"
                + "\"testStatus\":{\"_value\":\"Skipped\"},"
                + "\"activitySummaries\":{\"_values\":[{"
                + "\"title\":{\"_value\":\"Parent step\"},"
                + "\"subactivities\":{\"_values\":[{"
                + "\"title\":{\"_value\":\"Test skipped\"},"
                + "\"attachments\":{\"_type\":{\"_name\":\"Array\"}},"
                + "\"subactivities\":{\"_type\":{\"_name\":\"Array\"}},"
                + "\"failureSummaryIDs\":{\"_type\":{\"_name\":\"Array\"}}"
                + "}]}"
                + "}]}}";
        final JsonNode summary = new ObjectMapper().readTree(summaryJson);

        final TestResult result = new Allure2ExportFormatter().format(new ExportMeta(), summary);

        assertEquals(Status.SKIPPED, result.getStatus());
        assertEquals(Status.SKIPPED, result.getSteps().get(0).getStatus());
        assertEquals("Test skipped", result.getSteps().get(0).getSteps().get(0).getName());
        assertTrue(result.getSteps().get(0).getSteps().get(0).getAttachments().isEmpty());
    }

    @Test
    public void formatsLinkedFailureWithEmptyAttachmentsAndCallStack() throws Exception {
        final String summaryJson = "{"
                + "\"testStatus\":{\"_value\":\"Failure\"},"
                + "\"activitySummaries\":{\"_values\":[{"
                + "\"title\":{\"_value\":\"Failed step\"},"
                + "\"failureSummaryIDs\":{\"_values\":[{\"_value\":\"failure-id\"}]}"
                + "}]},"
                + "\"failureSummaries\":{\"_values\":[{"
                + "\"uuid\":{\"_value\":\"failure-id\"},"
                + "\"timestamp\":{\"_value\":\"2020-01-01T00:00:00.000+0000\"},"
                + "\"message\":{\"_value\":\"failure\"},"
                + "\"attachments\":{\"_type\":{\"_name\":\"Array\"}},"
                + "\"sourceCodeContext\":{\"callStack\":{\"_type\":{\"_name\":\"Array\"}}}"
                + "}]}}";
        final JsonNode summary = new ObjectMapper().readTree(summaryJson);

        final TestResult result = new Allure2ExportFormatter().format(new ExportMeta(), summary);

        assertEquals(Status.FAILED, result.getStatus());
        assertEquals("failure", result.getStatusDetails().getMessage());
        assertEquals("", result.getStatusDetails().getTrace());
        assertEquals("failure", result.getSteps().get(0).getSteps().get(0).getName());
        assertTrue(result.getSteps().get(0).getSteps().get(0).getAttachments().isEmpty());
    }

    @Test
    public void formatsTopLevelFailureWhenActivityHasNoTimestamps() throws Exception {
        final String summaryJson = "{"
                + "\"activitySummaries\":{\"_values\":[{\"title\":{\"_value\":\"Untimed step\"}}]},"
                + "\"failureSummaries\":{\"_values\":[{"
                + "\"uuid\":{\"_value\":\"failure-id\"},"
                + "\"isTopLevelFailure\":{\"_value\":true},"
                + "\"timestamp\":{\"_value\":\"2020-01-01T00:00:00.000+0000\"},"
                + "\"message\":{\"_value\":\"failure\"}"
                + "}]}}";
        final JsonNode summary = new ObjectMapper().readTree(summaryJson);

        final TestResult result = new Allure2ExportFormatter().format(new ExportMeta(), summary);

        assertEquals(Status.FAILED, result.getStatus());
        assertEquals("failure", result.getSteps().get(0).getName());
    }
}