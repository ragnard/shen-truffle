# Standard-library provenance

Each `<version>/` directory is vendored byte-for-byte from `lib/stlib/` (plus
`lib/LICENSE` and `lib/README.txt`) of that ShenOSKernel release by
`scripts/fetch-kernel.sh` (hashes: `../klambda/PROVENANCE.md`).

They are distributed for reference. At runtime the port boots the
precompiled `klambda/<version>/stlib.kl` from the same release and calls
`stlib.initialise`.
