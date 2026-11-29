# Provenance

Each `<version>/` directory holds the KLambda files of one community
ShenOSKernel release (`Shen-Language/shen-sources`), vendored byte-for-byte by
`scripts/fetch-kernel.sh`, which verifies the release archive's SHA-256 first
(`--check` compares the tree with the release).

| Version | Tag | Tag object | Commit | Archive SHA-256 |
|---|---|---|---|---|
| 43.4 | `shen-43.4` | `40fd335893cf` | `f34b307b490880eedcfe1f5e5d3cc24ca3d2602e` | `15e7972e6bf0cd65d37c2eba85750b8839d2dbadda41027eae0c88e5017a2756` |
| 43.7 (default) | `shen-43.7` | `4112f674b3d22a962324564b512bfcc2f9ee90ae` | `7b1d1305a4acab575cffda344c6048b14b0e37c7` | `55911dd95b719aa0eaeff8fbd926fcbbb9cfafab04dc01f6e283750b9461e487` |

The port loads the selected release's runtime kernel modules, then calls
`shen.initialise`; the standard library is that release's precompiled
`stlib.kl`. The public character stream functions are implemented by the host
(`char-stream?`, `read-unit-string`, and `write-string`).
