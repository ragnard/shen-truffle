# ShenOSKernel kernel tests

Each `<version>/` directory is vendored byte-for-byte from the `tests/`
directory of that ShenOSKernel release by `scripts/fetch-kernel.sh` (tags,
commits and archive hashes: `src/main/resources/klambda/PROVENANCE.md`).
`runme.shen` is the canonical kernel certification corpus. `VERSION` and
`EXPECTED_PASSES` (the number of tests the corpus reports) belong to the port.
