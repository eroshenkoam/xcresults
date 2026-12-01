package io.eroshenkoam.xcresults.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class ProcessUtil {

    private ProcessUtil() {
    }

    public static String readProcessOutputAsString(final ProcessBuilder builder) {
        return readProcessOutput(builder, input -> IOUtils.toString(input, StandardCharsets.UTF_8));
    }

    public static JsonNode readProcessOutputAsJson(final ProcessBuilder builder,
                                                   final ObjectMapper mapper) {
        return readProcessOutput(builder, mapper::readTree);
    }

    public static <T> T readProcessOutput(final ProcessBuilder builder,
                                          final ThrowableFunction<InputStream, T> reader) {
        try {
            final Process process = builder.redirectError(ProcessBuilder.Redirect.INHERIT).start();
            try (InputStream input = process.getInputStream()) {
                final T result = reader.apply(input);
                final int status = process.waitFor();
                if (status != 0) {
                    throw new IOException(String.join(" ", builder.command()) + " exited with status " + status);
                }
                return result;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while running " + builder.command(), e);
            } finally {
                process.destroy();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @FunctionalInterface
    public interface ThrowableFunction<T, R> {
        R apply(T t) throws IOException;
    }

}
