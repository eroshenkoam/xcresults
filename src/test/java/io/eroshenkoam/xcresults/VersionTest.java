package io.eroshenkoam.xcresults;

import org.junit.Test;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.Assert.assertEquals;

public class VersionTest {

    @Test
    public void reportsBuildVersionForBothCommands() {
        assertVersion("--version");
        assertVersion("-V");
        assertVersion("export", "--version");
        assertVersion("export", "-V");
    }

    private void assertVersion(String... args) {
        StringWriter output = new StringWriter();
        CommandLine cli = new CommandLine(new MainCommand()).setOut(new PrintWriter(output, true));
        assertEquals(0, cli.execute(args));
        assertEquals(System.getProperty("xcresults.version"), output.toString().trim());
    }
}
