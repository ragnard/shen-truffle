# shen-truffle

`shen-truffle` is a Shen implementation (ShenOSKernel 43.7 and 43.4) built on the GraalVM Truffle
language framework. It is an embeddable Polyglot language and a small command
line program, suitable for use directly or as a Bifrost/Yggdrasil backend.

The runtime targets GraalVM 25 (Java 25) and keeps Shen's KLambda evaluator,
closures, currying, tail calls, Prolog, and standard library semantics. The
kernel and standard-library sources of every supported ShenOSKernel are packaged
with the assembled distribution, so an installed launcher does not depend on a checkout.

## Quick start

Install [GraalVM for JDK 25](https://www.graalvm.org/jdk25/) and
[Maven](https://maven.apache.org/), then:

```sh
mvn -B package
scripts/shen-truffle --version
scripts/shen-truffle                 # interactive REPL
scripts/shen-truffle eval -e '(+ 2 3)'
scripts/shen-truffle script path/to/program.shen
```

`JAVA_HOME` (or `JAVACMD`) selects the JVM. A Windows equivalent is
`scripts\shen-truffle.cmd`. The launcher prefers `target/shen-truffle/` from
the Maven assembly and falls back to `target/classes` for development.

The standard library is loaded by default. Embedders can select kernel-only
operation with `ShenRuntime.builder().standardLibrary(false)`.

## CLI

The stable command surface is:

```text
shen-truffle [repl]
shen-truffle eval [-q] [-e EXPR] [-l FILE]
shen-truffle script FILE [ARGS...]
shen-truffle --help | --version
```

Top-level `-e` and `-l` remain accepted for compatibility with older scripts.
`--version` reports the Shen kernel, port, Java, and GraalVM versions.

## Kernel versions

The distribution carries ShenOSKernel **43.7** (default) and **43.4**. Select
one at run time with the `SHEN_KERNEL` environment variable (or the
`shen.kernel` system property, which takes precedence); this works for the
Native Image too. `(version)` and `--version` report the selection, and an
unknown version is an error that lists the supported ones.

```sh
SHEN_KERNEL=43.4 scripts/shen-truffle eval -e '(version)'
```

Yggdrasil slices bring their own `kernel.kl`, so the selection does not apply
to them. The builder is certified for 43.4 and 43.7, warns for any other
`kernel-version`, and fails on a `manifest-version` it does not know.

### Adding a kernel

1. Record the release archive's SHA-256 in `scripts/fetch-kernel.sh` and run
   `scripts/fetch-kernel.sh <version>`. This creates the `klambda/`, `stlib/`
   and `kernel-tests/` directories for it.
2. Add the version to `SUPPORTED` in `Kernels.java` (and `DEFAULT` if it
   becomes the default), to the builder's `CERTIFIED` list once its slices are
   tested, and to the CI matrix.
3. Diff its `klambda/` against the previous release and check every function
   the port overrides (`pr`, `symbol?`, `hash` and the REPL reader in
   `ShenRuntime`).
4. Write the corpus's pass counts with and without the standard library to
   `EXPECTED_PASSES` and `EXPECTED_PASSES_BARE` in
   `src/test/resources/kernel-tests/<version>/`, update the provenance table,
   and run `mvn -Pshen verify`.

## Embedding

Java applications can use `com.github.ragnard.shen.ShenRuntime`:

```java
try (var shen = ShenRuntime.builder().build()) {
    var value = shen.eval("(+ 2 3)");
    System.out.println(value.asInt());
}
```

The API returns `org.graalvm.polyglot.Value`, exposes executable functions and
proper lists through Polyglot interop, and keeps bindings context-local.
Contexts are single-thread confined; create one runtime per concurrent thread.

## Building and testing

There is no hosted CI. Run the checks below before merging, with GraalVM 25.2
(`nix develop` provides it); a GraalVM older than the Truffle dependencies fails
the Native Image version check.

```sh
mvn -B verify                         # compile, unit tests, package checks
mvn -B -Pshen verify                  # also run every supported kernel's own suite
SHEN_KERNEL=43.4 mvn -B -Pshen verify # run the port tests and suite on one kernel
mvn -B -Pnative package               # optional Native Image distribution
scripts/shen-truffle --version
```

The `shen` Maven profile runs each vendored ShenOSKernel test suite (or only the
one `SHEN_KERNEL` names), both without and with the standard library, and
requires a zero-failure report with the exact pass count. Bifrost exercises the CLI, arithmetic,
recursion, errors, quiet mode, and file behavior. Yggdrasil exposes `truffle`
(a relocatable JVM app directory) and `truffle-native` (a standalone Native
Image executable) targets.

## Project layout

* `src/main/java` — Truffle AST, parser, runtime, and Polyglot entry point.
* `src/main/resources/klambda/<version>` — each ShenOSKernel's KLambda (kernel,
  `stlib.kl`, extensions); see `PROVENANCE.md` for sources and checksums.
* `src/main/resources/stlib/<version>` — bundled standard-library sources (the
  runtime boots the precompiled `klambda/<version>/stlib.kl`).
* `src/test/resources/kernel-tests/<version>` — vendored kernel tests.
* `scripts/` — portable POSIX and Windows launchers.

## License and acknowledgements

The implementation is released under the BSD 3-Clause License; see
[`LICENSE`](LICENSE). Shen is the work of [Dr Mark Tarver](http://marktarver.com).
Kernel and standard-library files retain their upstream notices and licenses;
the assembled distribution includes those notices and provenance metadata.

References: [Shen](https://www.shenlanguage.org/), [GraalVM Truffle](https://www.graalvm.org/jdk25/graalvm-as-a-platform/language-implementation-framework/),
[shen-go](https://github.com/pyrex41/shen-go), and
[shen-lua](https://github.com/pyrex41/shen-lua).
## Optional Nix environment

Nix is optional; the normal shen-truffle build and launcher commands continue to work
with tools installed by any method. For a pinned Maven and GraalVM 25.2 toolchain
that matches the Truffle dependencies:

```sh
nix develop
```

The shell supports both the JVM build (`mvn verify`) and the native build
(`mvn -Pnative package`).

The flake also exports `packages.toolchain` for composition by
[Bifrost](https://github.com/pyrex41/bifrost):

```sh
nix shell .#toolchain
```

If direnv is installed, `direnv allow` opts this checkout into the same dev
shell automatically. Nothing activates until that explicit authorization, and
Nix is never required at runtime.
