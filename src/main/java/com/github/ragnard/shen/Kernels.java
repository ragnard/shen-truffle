package com.github.ragnard.shen;

import java.util.List;

/**
 * The ShenOSKernel releases this port can boot, one resource directory
 * ({@code klambda/<version>/}) each.  The selection is made when a runtime is
 * built, never in a static initializer, so a Native Image honours the
 * environment it runs in.
 */
public final class Kernels {
    private Kernels() {}

    /** Supported versions, oldest first. */
    public static final List<String> SUPPORTED = List.of("43.4", "43.7");
    public static final String DEFAULT = "43.7";

    /** The {@code shen.kernel} system property, else {@code SHEN_KERNEL}, else {@link #DEFAULT}. */
    public static String selected() {
        String v = System.getProperty("shen.kernel");
        if (v == null || v.isEmpty()) v = System.getenv("SHEN_KERNEL");
        return resolve(v == null || v.isEmpty() ? DEFAULT : v);
    }

    /** Returns {@code version} if it is supported, otherwise fails naming the supported ones. */
    public static String resolve(String version) {
        if (SUPPORTED.contains(version)) return version;
        throw new IllegalArgumentException("unsupported Shen kernel '" + version + "'; supported: "
                + String.join(", ", SUPPORTED));
    }
}
