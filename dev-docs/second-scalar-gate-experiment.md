# STPhrases second-scalar prefix filter

OpenccJava retains V1 with lazy candidate substring materialization. On the literary corpus, the combined change reduced
mean S2T-family conversion time by 10.7–25.4% and allocation by 29.3–40.9%. The main costs were slower short ASCII
conversion and additional work on first use.

## Implementation and cache lifecycle

The filter ports the 128 KiB bitmap and mixing from Rust `opencc-fmmseg` commit
`00d89aa678acdee261d260209d818796c2ecb063`. A first scalar selects one of 16,384 `long` buckets and the second selects
one of 64 bits. Both use wrapping 32-bit multiplication by `0x9E3779B9`, followed by unsigned shifts of 18 and 26
respectively. Collisions allow extra lookups. The existing `Map<String, String>` lookup decides whether a candidate
matches.

After the existing starter and length checks, the conversion loop evaluates the prefix at the first eligible `STPhrases`
probe that extends past the starter. It reuses the decoded first code point and its width and caches an unboxed verdict
for that input cursor. A candidate substring is created only when the first eligible dictionary lookup needs it, then
shared by any subsequent lookups at the same length. FMM lengths remain UTF-16 code units. Longest-match order,
dictionary precedence, phrase/single partitioning, and the single-code-point index are preserved.

The UTF-16 safeguards follow OpenccNet commit `401ef94f1ba3e87028ae79d5aa16202c4faf375e`. A lone surrogate in the input
prefix admits the lookup. A malformed prefix in a dictionary key disables the bitmap for that dictionary, including a
key ending in a lone high surrogate that can match a candidate slice ending inside an input surrogate pair. The builder
accepts only exact `HashMap` and `LinkedHashMap` classes. Plan partitioning binds the filter only when the first round
entry is also the first phrase dictionary and both its entry and backing map match by reference.

`UnionCache` owns one immutable bitmap per generation, shared by `S2T` and `S2T_PUNCT`. Its synchronized lazy slot
records disabled results and prevents duplicate construction in concurrent first use. Cache clearing replaces the
generation, and previously returned plans remain usable under the existing fixed-dictionary contract. Custom append and
override create isolated dictionary and cache instances. The direct `st()` and `ts()` paths, public APIs, and dictionary
serialization and assets are untouched.

## Method

Three isolated Java source and class directories used the same bundled dictionaries and JMH 1.37 harness.

| Build | Source                                                      |
|-------|-------------------------------------------------------------|
| A     | Original master, `7f41e811ba7f83b822a2a1ca202b60d18df74baf` |
| B     | A with lazy candidate substring creation                    |
| C     | B with the validated V1 filter                              |

All runs used Oracle HotSpot 21.0.13.1, G1, a fixed 512 MiB heap, and one JMH driver thread. The warm benchmarks used
three independent forks per case, rotated in build orders ABC, BCA, and CAB, with three 500 ms warmup and five 500 ms
measurement iterations per fork. Cold first S2T used nine fresh single-shot JVM forks per build with zero warmup. Warm
conversion setup prepared the plan before measurement.

The literary input was the bundled benchmark corpus `SanWenHansSeal.txt`. T2S used the Traditional text generated once
by A's S2T conversion. Each input measured 7,212 UTF-16 units and produced 1,022 segments. Preflight checked the
library's path-selection predicate. One active processor selected serial conversion, and four selected parallel
conversion with a common-pool parallelism of three. The four short fixtures ran serially. The JMH GC profiler recorded
normalized allocation, collection counts, and collection time.

## Warm literary conversion

Times and allocation are arithmetic means of the fork means. Negative changes mean less time per operation. Throughput
is derived as the reciprocal of mean time for the single JMH driver. MB denotes 1,000,000 bytes.

| Configuration  |       A / B / C ms/op |       A / B / C ops/s | A → B time | B → C time | A → C time |       A / B / C MB/op |
|----------------|----------------------:|----------------------:|-----------:|-----------:|-----------:|----------------------:|
| S2T serial     | 0.680 / 0.645 / 0.507 | 1,471 / 1,550 / 1,973 |      −5.1% |     −21.4% |     −25.4% | 1.382 / 1.382 / 0.817 |
| S2TW serial    | 0.784 / 0.791 / 0.654 | 1,275 / 1,265 / 1,529 |      +0.8% |     −17.3% |     −16.6% | 1.685 / 1.685 / 1.121 |
| S2TWP serial   | 1.049 / 0.985 / 0.912 |   953 / 1,015 / 1,097 |      −6.1% |      −7.4% |     −13.1% | 1.919 / 1.919 / 1.354 |
| T2S serial     | 0.189 / 0.190 / 0.185 | 5,278 / 5,272 / 5,404 |      +0.1% |      −2.5% |      −2.3% | 0.384 / 0.384 / 0.384 |
| S2T parallel   | 0.265 / 0.255 / 0.207 | 3,772 / 3,917 / 4,828 |      −3.7% |     −18.9% |     −21.9% | 1.387 / 1.387 / 0.823 |
| S2TW parallel  | 0.356 / 0.351 / 0.305 | 2,812 / 2,850 / 3,283 |      −1.3% |     −13.2% |     −14.3% | 1.696 / 1.696 / 1.132 |
| S2TWP parallel | 0.418 / 0.416 / 0.374 | 2,390 / 2,402 / 2,676 |      −0.5% |     −10.2% |     −10.7% | 1.929 / 1.929 / 1.365 |
| T2S parallel   | 0.111 / 0.111 / 0.112 | 8,990 / 9,029 / 8,894 |      −0.4% |      +1.5% |      +1.1% | 0.389 / 0.389 / 0.389 |

A → B allocation was effectively flat. B → C saved about 564 kB per literary S2T-family conversion, or 29.3–40.9%.
Serial S2T recorded 48 / 51 / 38 collections for A / B / C across measured iterations. Parallel S2T recorded 124 /
128 / 94. These fixed-window totals reflect both allocation and the number of conversions completed. The T2S control ran
with no gate, flat normalized allocation, and timing differences within observed variability.

Serial S2T fork means ranged from 0.661 to 0.712 ms for A, 0.627 to 0.669 ms for B, and 0.501 to 0.510 ms for C.
Exploratory 95% t intervals for block-matched A → C changes favored C in all six S2T-family cases. Most A → B intervals
included zero, as did B → C for serial S2TWP. These intervals use three matched blocks.

## Short inputs and initialization

| Short S2T input     |       A / B / C ns/op | A → C time |        A / B / C B/op |
|---------------------|----------------------:|-----------:|----------------------:|
| Chinese             | 839.8 / 814.4 / 774.6 |      −7.8% | 3,544 / 3,544 / 2,880 |
| Mixed Chinese/Latin | 669.2 / 661.5 / 673.3 |      +0.6% | 2,808 / 2,808 / 2,664 |
| ASCII               | 500.9 / 501.3 / 553.1 |     +10.4% | 2,248 / 2,248 / 2,248 |
| Supplementary-rich  | 478.7 / 481.4 / 430.6 |     −10.0% | 2,056 / 2,056 / 1,544 |

The short ASCII regression was consistent across forks. B ran at 499.9–503.6 ns/op and C at 551.3–555.5 ns/op, with
unchanged allocation. The mixed input allocated 5.1% fewer bytes for C versus A, and the total timing change remained
within variability.

| Initialization                                          |          A / B / C ms/op |                       A / B / C B/op |
|---------------------------------------------------------|-------------------------:|-------------------------------------:|
| Fresh S2T plan, preloaded dictionary                    |    0.757 / 0.779 / 1.082 |    2,420,827 / 2,420,827 / 2,551,967 |
| Fresh plain and punctuation plans, preloaded dictionary |    1.521 / 1.559 / 1.901 |    4,841,109 / 4,841,110 / 4,972,267 |
| Subsequent punctuation plan, estimated                  |    0.764 / 0.780 / 0.818 |    2,420,283 / 2,420,283 / 2,420,299 |
| Cold first S2T conversion                               | 92.602 / 92.755 / 99.320 | 21,604,228 / 21,604,429 / 21,753,011 |

The subsequent punctuation row subtracts the fresh plain-plan result from the independently measured two-plan result
within each block. Its timing ranges overlapped across all three builds. C's first plan allocated approximately 128 KiB
more than B, and the estimated second-plan allocation showed no further bitmap-sized increase. Preflight directly
confirmed that C's plain and punctuation S2T plans carried the same gate by reference.

Cold first S2T took 6.6 ms longer and allocated about 149 kB more for C than for B. Cold fork ranges were 90.0–95.1 ms
for A, 88.2–96.6 ms for B, and 96.9–102.2 ms for C. The cold measurement includes dictionary loading, plan preparation,
first conversion, and JVM class loading and JIT activity.

## Correctness and scope

- All 12 SHA-256 output checks matched across A, B, and C and both processor settings. These covered literary
  configurations with punctuation on and off and the four short fixtures. The preflight also confirmed that T2S carried
  no bitmap.
- The full Gradle test run passed with 218 tests passed and one skipped. The nine focused regressions cover exact output
  parity, supplementary and malformed UTF-16, split-pair candidates, bitmap collisions, long keys across the 64-unit
  boundary, dictionary ordering and identity, unsupported map implementations, custom append and override, concurrent
  initialization, and cache clearing.
- The existing Gradle `--release 8` configuration verified Java 8 source and API compatibility. The compiled gate had
  classfile major version 52.

The performance results cover one Windows host, one JDK, one literary corpus, and four short fixtures. The short-input
and initialization costs matter most for workloads dominated by ASCII calls or fresh converters. The warmed literary
allocation reductions and repeatable S2T-family timing gains support retaining V1 with lazy substrings. The local Phase
3 evidence bundle contains 36 JMH JSON files, their console logs, fork summaries, output hashes, and the temporary
harness and runner.
