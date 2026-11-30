package com.github.ragnard.shen.tests;

import com.github.ragnard.shen.Kernels;
import com.github.ragnard.shen.ShenRuntime;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Gate for each vendored ShenOSKernel test suite.  Every supported kernel is
 * covered unless {@code SHEN_KERNEL} or {@code -Dshen.kernel} names one.
 */
class KernelCertificationTest {

    static List<String> kernels() {
        String property = System.getProperty("shen.kernel", "");
        String environment = System.getenv().getOrDefault("SHEN_KERNEL", "");
        return property.isEmpty() && environment.isEmpty() ? Kernels.SUPPORTED : List.of(Kernels.selected());
    }

    /** Every kernel in {@link #kernels()}, booted without and with the standard library. */
    static Stream<Arguments> certifications() {
        return kernels().stream().flatMap(k -> Stream.of(Arguments.of(k, false), Arguments.of(k, true)));
    }

    private static String last(String report, String label) {
        var matcher = Pattern.compile("(?m)^" + label + " \\.\\.\\. (\\S+)").matcher(report);
        String value = null;
        while (matcher.find()) value = matcher.group(1);
        return value;
    }

    private static Path corpus(String kernel) throws URISyntaxException {
        var url = KernelCertificationTest.class.getClassLoader().getResource("kernel-tests/" + kernel);
        assertTrue(url != null, "src/test/resources/kernel-tests/" + kernel + " must be packaged");
        assertEquals("file", url.getProtocol(), "certification corpus must be filesystem-backed");
        return Path.of(url.toURI());
    }

    @ParameterizedTest
    @MethodSource("kernels")
    void certificationCorpusIsVersioned(String kernel) throws IOException, URISyntaxException {
        Path root = corpus(kernel);
        try (Stream<Path> files = Files.walk(root)) {
            assertTrue(files.filter(Files::isRegularFile).count() >= 50, kernel + " corpus appears incomplete");
        }
        assertTrue(Files.exists(root.resolve("runme.shen")), "core Shen certification suite missing");
        assertTrue(Files.exists(root.resolve("prolog.shen")), "Prolog certification fixture missing");
        assertTrue(Files.exists(root.resolve("calculator.shen")), "calculator certification fixture missing");
        assertEquals(kernel, Files.readString(root.resolve("VERSION"), StandardCharsets.UTF_8).trim());
    }

    @ParameterizedTest(name = "{0} standardLibrary={1}")
    @MethodSource("certifications")
    @Timeout(value = 20, unit = TimeUnit.MINUTES)
    @EnabledIfSystemProperty(named = "shen.certify", matches = "true")
    void canonicalKernelSuitePasses(String kernel, boolean standardLibrary) throws Exception {
        Path root = corpus(kernel);
        // Some corpora add tests that run only when the standard library is loaded.
        String counts = standardLibrary ? "EXPECTED_PASSES" : "EXPECTED_PASSES_BARE";
        String expected = Files.readString(root.resolve(counts), StandardCharsets.UTF_8).trim();
        String mode = standardLibrary ? "with StLib" : "without StLib";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] continueOnFailure = "y\n".repeat(256).getBytes(StandardCharsets.UTF_8);
        try (ShenRuntime runtime = ShenRuntime.builder()
                .kernel(kernel)
                .workingDirectory(root)
                .standardLibrary(standardLibrary)
                .in(new ByteArrayInputStream(continueOnFailure))
                .out(output)
                .err(output)
                .build()) {
            runtime.load(root.resolve("runme.shen"));
        }
        String report = output.toString(StandardCharsets.UTF_8);
        // The harness prints running totals, so only the last of each counts.
        assertEquals("0", last(report, "failed"), () -> "kernel failures:\n" + report);
        assertEquals("100%", last(report, "pass rate"), () -> "incomplete certification:\n" + report);
        assertEquals(expected, last(report, "passed"),
                () -> "expected " + expected + " ShenOSKernel " + kernel + " tests " + mode + ":\n" + report);
        System.out.println("ShenOSKernel " + kernel + " certification " + mode + ": passed " + expected + ", failed 0");
    }
}
