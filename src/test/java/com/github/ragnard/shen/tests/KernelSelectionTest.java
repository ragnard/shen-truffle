package com.github.ragnard.shen.tests;

import com.github.ragnard.shen.Kernels;
import com.github.ragnard.shen.ShenRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kernel selection, and the behaviour that must hold on every supported kernel. */
class KernelSelectionTest {
    private static final List<String> KEYS =
            List.of("alpha", "beta", "gamma", "delta", "epsilon", "zeta", "eta", "theta");

    static List<String> kernels() { return Kernels.SUPPORTED; }

    @Test
    void unknownKernelNamesTheSupportedOnes() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> ShenRuntime.builder().kernel("43.0").build());
        for (String k : Kernels.SUPPORTED) assertTrue(error.getMessage().contains(k), error.getMessage());
    }

    @ParameterizedTest
    @MethodSource("kernels")
    void bootsTheSelectedKernelAndItsStandardLibrary(String kernel) {
        try (ShenRuntime runtime = ShenRuntime.builder().kernel(kernel).build()) {
            assertEquals(kernel, runtime.kernel());
            assertEquals(kernel, runtime.eval("(version)").asString());
            assertEquals(120L, runtime.eval("(factorial 5)").asLong());
        }
    }

    /** The port overrides {@code hash}; the kernel's own dictionary code picks buckets from it. */
    @ParameterizedTest
    @MethodSource("kernels")
    void dictionaryAgreesWithTheHashOverride(String kernel) {
        // 43.4's own dictionary cannot be accessed at size 1 (fixed in 43.5).
        int[] sizes = kernel.equals("43.4") ? new int[]{2, 5, 64} : new int[]{1, 2, 5, 64};
        try (ShenRuntime runtime = ShenRuntime.builder().kernel(kernel).standardLibrary(false).build()) {
            for (int size : sizes) {
                runtime.eval("(set dict-test.*d* (shen.dict " + size + "))");
                for (String key : KEYS)
                    runtime.eval("(shen.dict-> (value dict-test.*d*) " + key + " " + key + ")");
                for (String key : KEYS)
                    assertEquals(key, runtime.evalToString("(shen.<-dict (value dict-test.*d*) " + key + ")"));
                assertEquals(KEYS.size(), runtime.eval("(shen.dict-count (value dict-test.*d*))").asLong());
                assertEquals(KEYS.size(), runtime.eval("(length (shen.dict-keys (value dict-test.*d*)))").asLong());
                // = holds between 1 and 1.0, so either spelling must find the other's entry.
                runtime.eval("(shen.dict-> (value dict-test.*d*) 1 one)");
                assertEquals("one", runtime.evalToString("(shen.<-dict (value dict-test.*d*) 1.0)"));
                runtime.eval("(shen.dict-> (value dict-test.*d*) 2.0 two)");
                assertEquals("two", runtime.evalToString("(shen.<-dict (value dict-test.*d*) 2)"));
                runtime.eval("(shen.dict-rm (value dict-test.*d*) 1.0)");
                assertEquals("missing", runtime.evalToString(
                        "(trap-error (shen.<-dict (value dict-test.*d*) 1) (/. E missing))"));
            }
            // put/get and a direct dictionary read see one another's entries.
            for (String key : KEYS) {
                runtime.eval("(put " + key + " dict-test.colour " + key + ")");
                assertEquals(key, runtime.evalToString("(get " + key + " dict-test.colour)"));
                assertTrue(runtime.eval("(cons? (shen.<-dict (value *property-vector*) " + key + "))").asBoolean());
                runtime.eval("(unput " + key + " dict-test.colour)");
                assertEquals("missing", runtime.evalToString(
                        "(trap-error (get " + key + " dict-test.colour) (/. E missing))"));
            }
        }
    }

    @ParameterizedTest
    @MethodSource("kernels")
    void shakenSliceBuilderAcceptsCertifiedKernels(String kernel, @TempDir Path dir) throws Exception {
        assertEquals("", YggdrasilBuilderTest.build(dir, "4", kernel));
        assertEquals("", YggdrasilBuilderTest.build(dir, "3", kernel + "-s1"));
        assertTrue(Files.isRegularFile(dir.resolve("out/bin/shen-truffle")));
    }
}
