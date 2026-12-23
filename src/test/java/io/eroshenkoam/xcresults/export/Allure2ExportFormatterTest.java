package io.eroshenkoam.xcresults.export;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

public class Allure2ExportFormatterTest {

    private final ObjectNode summary = JsonNodeFactory.instance.objectNode();
    private final ArrayNode activities = summary.putObject("activitySummaries").putArray("_values");

    @Test
    public void ordersFailureBeforeBetweenAndAfterActivities() {
        addStep("First", 2, 3);
        addStep("Last", 5, 6);

        assertEquals(List.of("Failure", "First", "Last"), names(format(time(1))));
        assertEquals(List.of("First", "Failure", "Last"), names(format(time(4))));
        final TestResult result = format(time(7));
        assertEquals(List.of("First", "Last", "Failure"), names(result));
        assertEquals(Long.valueOf(2000), result.getStart());
        assertEquals(Long.valueOf(7000), result.getStop());
    }

    @Test
    public void keepsUntimedActivitiesAndTestBounds() {
        addStep("Untimed", null, null);
        addStep("Last", 5, null);

        final TestResult result = format(time(4));
        assertEquals(List.of("Untimed", "Failure", "Last"), names(result));
        assertEquals(Long.valueOf(0), result.getStart());
        assertEquals(Long.valueOf(8000), result.getStop());
    }

    @Test
    public void measuresDurationFromTheActualStartWhenFinishIsMissing() {
        addStep("First", 5, null);
        summary.putObject("duration").put("_value", 1);
        final TestResult result = new Allure2ExportFormatter().format(new ExportMeta().setStart(0L), summary);
        assertEquals(Long.valueOf(5000), result.getStart());
        assertEquals(Long.valueOf(6000), result.getStop());
    }

    @Test
    public void failureDuringLastActivityDoesNotShortenTheTest() {
        addStep("First", 2, 6);
        final TestResult result = format(time(4));
        assertEquals(List.of("First", "Failure"), names(result));
        assertEquals(Long.valueOf(6000), result.getStop());
    }

    @Test
    public void keepsFailureWhenTimestampIsMissingOrInvalid() {
        addStep("First", 2, 3);
        for (String timestamp : new String[]{null, "invalid"}) {
            final TestResult result = format(timestamp);
            assertEquals(Status.FAILED, result.getStatus());
            assertEquals(List.of("Failure", "First"), names(result));
            assertEquals(Long.valueOf(0), result.getStart());
        }
    }

    private void addStep(String title, Integer start, Integer finish) {
        final ObjectNode step = activities.addObject();
        step.putObject("title").put("_value", title);
        if (start != null) {
            step.putObject("start").put("_value", time(start));
        }
        if (finish != null) {
            step.putObject("finish").put("_value", time(finish));
        }
    }

    private TestResult format(String timestamp) {
        final ObjectNode failure = summary.putObject("failureSummaries").putArray("_values").addObject();
        summary.putObject("duration").put("_value", 8);
        failure.putObject("uuid").put("_value", "failure-id");
        failure.putObject("isTopLevelFailure").put("_value", true);
        failure.putObject("message").put("_value", "Failure");
        if (timestamp != null) {
            failure.putObject("timestamp").put("_value", timestamp);
        }
        return new Allure2ExportFormatter().format(new ExportMeta().setStart(0L), summary);
    }

    private static String time(int seconds) {
        return "1970-01-01T00:00:0" + seconds + ".000+0000";
    }

    private static List<String> names(TestResult result) {
        return result.getSteps().stream().map(StepResult::getName).collect(Collectors.toList());
    }
}
