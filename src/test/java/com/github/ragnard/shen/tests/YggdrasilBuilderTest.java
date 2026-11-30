package com.github.ragnard.shen.tests;

import com.github.ragnard.shen.tools.YggdrasilBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stage-2 gate: unknown manifest layouts fail, uncertified kernels only warn. */
class YggdrasilBuilderTest {

    /** Packages a minimal slice and returns what the builder wrote to stderr. */
    static String build(Path dir, String manifestVersion, String kernelVersion) throws Exception {
        Path shaken = Files.createDirectories(dir.resolve("shaken"));
        Files.writeString(shaken.resolve("yggdrasil.manifest.txt"), "manifest-version=" + manifestVersion
                + "\nkernel-version=" + kernelVersion + "\nkernel=kernel.kl\n");
        Files.writeString(shaken.resolve("kernel.kl"), "(defun f () 1)\n");
        Path runtime = Files.writeString(dir.resolve("runtime.jar"), "");
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        synchronized (CliContractTest.class) {
            PrintStream previous = System.err;
            System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
            try {
                YggdrasilBuilder.main(new String[]{"--runtime", runtime.toString(),
                        shaken.toString(), dir.resolve("out").toString()});
            } finally {
                System.setErr(previous);
            }
        }
        return errors.toString(StandardCharsets.UTF_8);
    }

    @Test
    void legacyKernelStringStaysAccepted(@TempDir Path dir) throws Exception {
        assertEquals("", build(dir, "3", "42-s42.20260825"));
    }

    @Test
    void uncertifiedKernelOnlyWarns(@TempDir Path dir) throws Exception {
        for (String kernel : new String[]{"43.8", "43.70", "99.0"}) {
            String errors = build(dir, "4", kernel);
            assertTrue(errors.contains("warning") && errors.contains(kernel), errors);
            assertTrue(Files.isRegularFile(dir.resolve("out/bin/shen-truffle")));
        }
    }

    @Test
    void unknownManifestVersionFails(@TempDir Path dir) {
        var error = assertThrows(IOException.class, () -> build(dir, "5", "43.7"));
        assertTrue(error.getMessage().contains("manifest-version"), error.getMessage());
    }
}
