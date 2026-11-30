# ShenOSKernel kernel tests

Each `<version>/` directory is vendored byte-for-byte from the `tests/`
directory of that ShenOSKernel release by `scripts/fetch-kernel.sh` (tags,
commits and archive hashes: `src/main/resources/klambda/PROVENANCE.md`).
`runme.shen` is the canonical kernel certification corpus. `VERSION`,
`EXPECTED_PASSES` and `EXPECTED_PASSES_BARE` (the number of tests the corpus
reports with and without the standard library) belong to the port.
