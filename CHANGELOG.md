# Changelog

All notable changes to this project will be documented in this file.

This project adheres to [Semantic Versioning](https://semver.org/).

---

## [1.6.2] - Unreleased

### Fixed

- Office and EPUB conversion now aborts failed ZIP writes without retrying entry or
  directory finalization. File and memory output validation checks entry CRCs,
  sizes, the central directory and its end record.
- `OfficeHelper.zip()` validates a sibling temporary archive before replacement,
  rejects source aliases and excludes its own output from directory walks.
  Replacement falls back only when atomic moves are unsupported.
- Font protection preserves literal placeholder text and reports altered, missing,
  reordered or duplicated font markers.

### Changed

- Undated dictionary data.
- Consolidated external dictionaries and their license into the repository-root `dicts/` directory,
  removing the duplicate module-level copy. Updated library tests and the Gradle benchmark task to use
  the root directory. Bundled dictionaries under `src/main/resources/dicts/` are preserved.

---

## [1.6.1] - 2026-12-18

- Update dictionary data
- Count Unicode code points incrementally in the WASM web editors and reuse those counts in conversion statistics.
- Start fresh undo histories when opening, re-decoding, or clearing input. Opening and re-decoding files preserve focus.
- Support UTF-32 LE and BE in the editor and Drop Zone, alongside CP932-compatible Shift-JIS.

### Performance

- Added a lazy 128 KiB second-scalar prefix filter for `STPhrases` and deferred phrase candidate substring
  creation until a dictionary lookup is needed. In local JDK 21 literary benchmarks, S2T, S2TW, and S2TWP
  took 10.7–25.4% less time and allocated 29.3–40.9% fewer bytes per conversion across serial and parallel runs.
  Java 8 compatibility is preserved. See the [experiment report](dev-docs/second-scalar-gate-experiment.md)
  for short-input and initialization trade-offs.
- Introduced streaming JSON dictionary parsing to eliminate full-document
  buffering and reduce temporary memory allocations.
- Optimized TeaVM JavaScript embedded resource loading with streaming
  Base64 decoding, eliminating full-size intermediate byte arrays.
- Added build-generated dictionary entry counts to pre-size bundled
  dictionary maps, eliminating all 139 slot-map resize operations.
- Reduced JavaScript dictionary initialization time by approximately 24%
  and sampled initialization heap high by approximately 27% in desktop
  Chrome benchmarks.
- Improved bundled dictionary initialization on both the JVM and
  WebAssembly GC backends.

### Fixed

- Addressed the previously observed JavaScript backend initialization
  failure on iPhone Safari over HTTPS through dictionary-loading
  optimizations. Verified successful initialization and all 11 smoke-test
  conversions on iPhone Safari.

---

## [1.6.0] - 2026-11-17

### Fixed

- Hardened dependency-free JSON snapshot parsing to reject unescaped control characters, non-ASCII integer digits,
  and integer overflow while preserving leading-zero compatibility and existing dictionary metadata semantics.
- Fixed long-only dictionary starters being skipped during phrase conversion for keys of 64 or more UTF-16 units.
  Starter unions now derive per-starter maximum lengths at runtime, preserving exact short-length masks,
  dictionary precedence, and existing dictionary files/schema without imposing a 255-unit limit.

### Changed

- Refined public API documentation for v1.6.0: versioned Seal APIs and slots, documented Seal conversion
  contracts and legacy dictionary behavior, corrected custom-dictionary ownership guidance, and updated
  dependency examples and Java 8 application entry points.
- Optimized `MiniDictJson` with a substring fast path for unescaped strings, lazy escape-decoding buffers,
  direct integer accumulation, and a smaller initial stream buffer. Preserved UTF-16 code units, dictionary
  insertion order, duplicate-key behavior, UTF-8 decoding, stream ownership, and Java 8 compatibility;
  clarified parser Javadocs.
- Reduced median warm snapshot parsing time from 18.600 to 10.506 ms for strings and from 22.438 to 16.682 ms for
  streams
  in local seven-fork JDK 21 benchmarks on the bundled 90,146-mapping snapshot. Allocated bytes per parse fell
  from 41.76 to 18.69 MB and 52.56 to 30.52 MB, respectively; results vary by workload and JVM.
- Replaced dictionary-loop iterators in the conversion hot path with indexed access, preserving dictionary order.
- Added cached single-code-point lookup indexes to conversion partitions, avoiding temporary substrings for
  character fallback while preserving phrase priority, dictionary precedence, and supplementary/isolated-surrogate
  handling. Indexes are built once per prepared partition; public APIs and Java 8 compatibility are unchanged.
- Measured approximately 19% higher direct `s2t` throughput and 18% lower allocation on the full 1.13-million-character
  sample in local JDK 21 benchmarks. Complete `s2t` plan preparation increased by approximately 93 microseconds,
  with about 265 KiB of additional retained index memory per plan; results vary by workload and JVM.

### Added

- Added focused JSON parser regression tests for escapes, UTF-16 strings, integer boundaries, schema validation,
  duplicate keys, serialization order, stream closing, and large snapshots, plus a dependency-free before/after
  benchmark harness and verification report under `openccjava/bench`.
- Added Small Seal Script configs `s2seal`, `t2seal`, `seal2s`, and `seal2t`, ported from stable OpenccNet 1.8.0,
  with direct `OpenCC.s2seal`, `t2seal`, `seal2s`, and `seal2t` APIs and directional punctuation support.
- Added `SealCharacters`, `SealCharactersRev`, `SealVariants`, and `SealVariantsRev` slots throughout text/JSON
  loading, serialization, dictionary cloning, custom append/override operations, and cached conversion plans/unions.
- Regenerated all three built-in JSON dictionary copies with Seal data. Older folders and JSON snapshots remain
  loadable, with missing Seal slots initialized as empty dictionaries.
- Added Seal config/slot support to CLI help/completion, conversion, and dictionary generation/downloads, plus
  regression tests covering stable-release outputs, round order, supplementary starters, cache isolation, JSON
  round trips, custom dictionaries, legacy artifacts, and CLI UTF-8 file conversion.
- Added real-corpus JMH benchmarks for direct `s2t` conversion and separate partition preparation, full plan
  preparation, and cached-plan lookup measurements.
- Added regression tests for indexed character lookup, including dictionary precedence, empty replacements,
  supplementary characters, isolated surrogates, and phrase-first matching.

---

## [1.5.0] - 2026-09-30

### Fixed

- Preserved filesystem providers and path spelling in typed custom-dictionary factories, including ZIP filesystem
  paths and filenames with leading spaces. Textual specification parsing still trims surrounding whitespace.
- Fixed direct/config-based API consistency: explicit punctuation conversion is now honored across all
  configurations, including Traditional↔Japanese. Default conversion behavior is unchanged.
- Fixed UTF-8 BOM handling in text dictionary parsing so BOM-prefixed comment/header lines are recognized correctly
  instead of producing a malformed-line warning. This is a parser robustness fix; custom dictionary behavior is
  unchanged.

### Added

- Added `TextConverter`, a Java 8 functional interface for caller-supplied text transformation inside Office and
  EPUB packages.
- Added `OfficeHelper` overloads accepting `TextConverter`, preserving existing `OpenCC` convenience overloads.
- Added CLI `office` options `-n` / `--norm-compat`, `-E` / `--norm-compat-extended`, `--detofu`, and `--detofu-file`.
- Added extended Unicode compatibility normalization with:
    - `OpenCC.normalizeUnicodeCompat(...)` for additional Unicode CJK compatibility/allograph mappings.
    - `OpenCC.normalizeCompatExtended(...)` for combined Unicode compatibility and CJK Compatibility Ideograph
      normalization.
- Added `Unicode_Compatibility.txt` as the built-in extended Unicode compatibility mapping table.
- Added CLI `convert` option `-E` / `--norm-compat-extended` for extended compatibility normalization before conversion.
- Added canonical custom-dictionary slot completion and supported-slot display to CLI `-D` / `--custom-dict` help.

### Changed

- Added package-level API guidance and clarified Java 8 Javadoc contracts for dictionary ownership, shared caches,
  initialization errors, and Office/EPUB callbacks. Javadoc now checks Java 8 API references with full doclint,
  uses UTF-8 output, and is built alongside source archives in the library test workflow.
- **Breaking change (direct conversion methods):** `t2tw`, `t2twp`, `tw2t`, `tw2tp`, `t2hk`, `t2hkp`,
  `hk2t`, `hk2tp`, `t2jp`, and `jp2t` now require `(String input, boolean punctuation)` instead of `(String input)`.
  Pass `false` to preserve the previous behavior, or `true` to enable punctuation conversion. Recompile direct-API
  callers against 1.5.0. The `convert(...)` signatures and default behavior are unchanged; dispatch now forwards the
  punctuation flag uniformly to all directional methods.
- Refactored `OfficeHelper` so package handling is independent of `OpenCC` conversion policy.
- Shared CLI text-pipeline construction through `CliUtils` so `convert` and `office` use the same transformation order
  and option semantics: compatibility normalization → `OpenCC` conversion/punctuation → optional DeTofu.
- **Breaking change (compatibility normalization):** internalized the previously public `CompatIdeographs` class
  and removed its public nested map/customization API. Use `OpenCC.normalizeCompat(...)` for built-in normalization;
  there is no direct replacement for custom compatibility maps. See `MIGRATION.md`.
- Optimized `OfficeHelper` in-memory document conversion to process ZIP-based Office/EPUB packages directly in memory
  while streaming unchanged entries.
- Improved custom dictionary file parsing and validation.
- Updated `OpenCC` dictionary data and regenerated bundled `dictionary_maxlength.json`.
- Refreshed native-image metadata generation workflows/configuration.

---

## [1.4.2] - 2026-08-11

### Added

- Added the `:openccjavacli:generateNativeImageJson` Gradle task and a GitHub Actions workflow for generating GraalVM
  native-image reachability metadata; refreshed the checked-in Linux, macOS, and Windows metadata.
- Added a GitHub Actions workflow that builds and tests the Java 8-compatible `openccjava` library on Ubuntu with
  `JDK 21`.

### Changed

- Updated dictionary data.
- Refactored Java custom dictionaries around a shared portable `<slot>:<append|override>:<path>` parser: `DictSlot`
  now owns active canonical slot metadata and strict parsing, the CLI delegates to `CustomDictSpec.parse(...)`, retired
  compatibility slots are rejected during application, and deprecated `withCustomDictFiles(...)` forwards to
  `withCustomDicts(...)`.
- Improved the Unix and Windows CLI launch scripts with platform-correct classpaths, runnable-JAR selection, UTF-8
  Windows execution, and reliable process exit-code propagation.
- Improved CLI input validation and error reporting for missing files, non-file paths, malformed custom dictionary
  specifications, invalid modes, and unsupported dictionary slots.
- Improved PDF reflow title detection to recognize `目录` / `目錄` headings and allow commas in short heading prefixes
  while continuing to reject likely narrative lines.
- Updated PDFBox to 3.0.8 and Commons Logging to 1.4.0.
- Deprecated the low-level `OpenCC.segmentReplace(...)` API. Standard configured conversions should use
  `convert(...)`; callers with custom mappings should migrate them to `DictionaryMaxlength` or `CustomDictSpec`.
- Clarified Javadoc for caller-supplied dictionary immutability, cached conversion plans, configuration fallback
  diagnostics, and low-level conversion APIs.

### Fixed

- Hardened compatibility-ideograph mapping parsing to require exactly two tab-separated scalar values and reject
  isolated UTF-16 surrogates.
- Made `OfficeHelper.convert(File, File, ...)` reject a `null` output target before reading or converting the input.

---

## [1.4.1] - 2026-07-21

### Added

- Added CJK Compatibility Ideograph normalization support.
    - New `CompatIdeographs.normalize(...)` utility API.
    - New `OpenCC.normalizeCompat(...)` convenience API for normalizing compatibility ideographs before `OpenCC`
      conversion.
    - New built-in mapping data embedded in `dicts/CJK_Compatibility_Ideographs.txt`.
    - Compatibility ideograph normalization is an optional pre-processing pass; DeTofu remains the optional
      post-processing display fallback.
- Added thread-safe static convenience conversion methods:
    - `OpenCC.convert(String, OpenccConfig)`
    - `OpenCC.convert(String, String)`
- Added construction-time custom dictionary convenience constructors:
    - `OpenCC(String, List<CustomDictSpec>)`
    - `OpenCC(OpenccConfig, List<CustomDictSpec>)`
- Added direct Hong Kong phrase-level conversion configs and APIs:
    - `OpenccConfig.T2HKP` / config key `t2hkp` with `OpenCC.t2hkp(String)`.
    - `OpenccConfig.HK2TP` / config key `hk2tp` with `OpenCC.hk2tp(String)`.
    - Both configs are available through the CLI and use the shared single-round HK phrase/variant unions.
- CLI: Added custom dictionary feature `--custom-dict` for subcommand `convert`, `office`, `pdf` and `dictgen`.

### Changed

- Optimized Reflow standalone line finalizer when buffer text is empty.
- Flattened direct `t2twp()` and `tw2tp()` conversion plans from two rounds to one shared Taiwan phrase/variant round.
- Generalized internal Taiwan and Hong Kong triple union keys so their cached unions can be reused across conversion
  plans.
- Hardened `OfficeHelper` public result values: `OFFICE_FORMATS` is unmodifiable, result messages reject `null`, and
  `MemoryResult` defensively copies input bytes.
- Handling standalone dialog closer in line.
- Update conversion dictionary data.

---

## [1.4.0] - 2026-06-19

### Added

- Added optional DeTofu display-compatibility fallback support for rare non-BMP CJK extension characters.
- Added built-in DeTofu fallback mappings embedded in `dicts/TSCharactersTofu.txt`.
- Added `DeTofu` utility API for applying display-compatible fallback substitutions after `OpenCC` conversion.
- Added `DeTofu.Level` extension threshold levels:

    - `ExtB`
    - `ExtC`
    - `ExtD`
    - `ExtE`
    - `ExtF`
    - `ExtG`
    - `ExtH`
    - `ExtI`
- Added `OpenCC.deTofu(...)` convenience API.
- Added `OpenCC.deTofuWithCustomFile(...)` convenience API.
- Added support for custom UTF-8 DeTofu fallback files that extend or override built-in mappings.
- Added DeTofu regression tests covering:

    - Built-in fallback mappings.
    - `OpenCC` conversion + DeTofu integration.
    - Custom fallback file overrides.
    - Preservation of unmapped extension characters.
- Added direct Hong Kong phrase-level conversion configs and APIs:

    - `OpenccConfig.S2HKP` / config key `s2hkp`.
    - `OpenccConfig.HK2SP` / config key `hk2sp`.
    - `OpenCC.s2hkp(String, boolean)` for Simplified → Hong Kong Traditional with HK phrase normalization.
    - `OpenCC.hk2sp(String, boolean)` for Hong Kong Traditional phrase/variant normalization → Simplified.
- Added Hong Kong phrase dictionary slots:

    - `DictSlot.HKPhrases` backed by `HKPhrases.txt`.
    - `DictSlot.HKPhrasesRev` backed by `HKPhrasesRev.txt`.

### Changed

- Update and optimize dictionary data to reduce conversion ambiguity.
- Added forward regional variant phrase dictionary slots:

    - `DictSlot.TWVariantsPhrases` backed by `TWVariantsPhrases.txt`.
    - `DictSlot.HKVariantsPhrases` backed by `HKVariantsPhrases.txt`.
- Updated TW/HK forward regional variant conversion to apply phrase-level variant dictionaries before character-level
  variants:

    - `tw_variants_phrases` before `tw_variants`.
    - `hk_variants_phrases` before `hk_variants`.
- Updated `DictionaryMaxlength` JSON hydration, serialization, copying, strict text-dictionary loading, and custom
  dictionary patching for `tw_variants_phrases` and `hk_variants_phrases`.
- Updated `DictionaryMaxlength` text loading and JSON hydration so missing `HKPhrases.txt`, `HKPhrasesRev.txt`, or older
  JSON snapshots without `hk_phrases` / `hk_phrases_rev` initialize those slots as empty dictionaries.
- Refactored JP conversion to follow the upstream `OpenCC` Shinjitai dictionary layout from commit `93ee7f78`.
- Updated `t2jp` to use required `JPShinjitaiCharactersRev.txt` data only.
- Updated `jp2t` to use `JPShinjitaiPhrases.txt` before `JPShinjitaiCharacters.txt`.
- Deprecated legacy custom dictionary slots `DictSlot.JPVariants` and `DictSlot.JPVariantsRev`; they remain as
  compatibility aliases until version 2.0.
- Added custom dictionary slot `DictSlot.JPSCharactersRev` backed by `JPShinjitaiCharactersRev.txt`.
- Users who maintain custom dictionary folders or generated `dictionary_maxlength.json` snapshots must regenerate them
  after upgrading to the new JP dictionary layout. Required JP files are `JPShinjitaiCharacters.txt`,
  `JPShinjitaiCharactersRev.txt`, and `JPShinjitaiPhrases.txt`.
- Renamed internal forward TW/HK variant union keys from `TwVariantsOnly` / `HkVariantsOnly` to `TwVariantsPair` /
  `HkVariantsPair`.
- Preserved reverse TW/HK variant ordering through existing reverse phrase + character dictionaries.
- Added flexible JSON serialization overloads with configurable pretty-printing and deterministic key sorting.
- Added deterministic lexical key sorting support for JSON dictionary serialization.
- Improved no-dependency JSON serialization API organization while preserving backward compatibility.
- Refactored existing `serializeToJson*NoDeps()` APIs to delegate to the new configurable serialization overloads.
- Improved JSON serialization documentation and README usage examples.

### CLI

- Added `--detofu <level>` option to `convert` for applying DeTofu display-compatible fallback mappings after `OpenCC`
  conversion.
- Added `--detofu-file <file>` option to `convert` for loading additional UTF-8 DeTofu fallback mappings. Custom
  mappings override built-in mappings.
- Supported DeTofu levels:

    - `all`
    - `ext-b`
    - `ext-c`
    - `ext-d`
    - `ext-e`
    - `ext-f`
    - `ext-g`
    - `ext-h`
    - `ext-i`
- Added `-s` / `--sort` option to `dictgen` for deterministic lexical JSON key ordering.
- Added support for combining `--compact` and `--sort` in `dictgen`.
- Updated `dictgen` dictionary download list to include `TWVariantsPhrases.txt` and `HKVariantsPhrases.txt`.
- Preserved previous default `dictgen` behavior (`pretty + sorted`) for backward compatibility.

---

## [1.3.0] - 2026-05-24

### Added

- Added user custom dictionary support for `openccjava`.
- Added construction-time custom dictionary injection via:

    - `DictionaryMaxlength.fromDicts(...)`
    - `OpenCC.fromDicts(...)`
- Added post-load custom dictionary customization via:

    - `DictionaryMaxlength.withCustomDicts(...)`
    - `DictionaryMaxlength.withCustomDictFiles(...)`
- Added `CustomDictSpec` for immutable custom dictionary patch specifications.
- Added `CustomDictSpec.fromFile(...)` and `CustomDictSpec.fromFiles(...)` for UTF-8 `OpenCC` text dictionary loading.
- Added `CustomDictSpec.fromPairs(...)` for in-memory custom dictionary mappings.
- Added `DictSlot` enum for type-safe dictionary slot selection.
- Added `CustomDictMode` with:

    - `Append`
    - `Override`
- Added support for applying multiple custom dictionary specs in order.
- Added support for file-level and in-memory pair-level custom dictionary merging.
- Added defensive immutable handling for custom dictionary paths and pairs.
- Added unit tests covering:

    - append mode
    - override mode
    - construction-time customization
    - post-load customization
    - file-based custom dictionaries
    - in-memory pair-based custom dictionaries

### Changed

- Updated dictionary data.
- Refactored dictionary customization pipeline to support reusable custom dictionary spec application.
- Unified file-based and pair-based custom dictionary handling under shared internal application logic.
- Improved dictionary entry rebuilding after custom dictionary application.
- Improved Javadoc documentation for custom dictionary APIs and behaviors.
- Updated `README.md` with comprehensive user custom dictionary documentation and examples.

---

## [1.2.3] - 2026-05-11

### Changed

- Refreshed dictionary data
- Synced latest phrase mappings and conversion tables
- Improved conversion accuracy and consistency

### Notes

- No API changes
- No behavioral breaking changes
- Fully compatible with previous 1.2.x releases

---

## [1.2.2] - 2026-04-18

### Changed

- Update conversion dictionary data.
- optimized `OfficeHelper` for handling `XLSX` `inline-string`.
- CLI: Optimized `Reflow`.
- `OfficeHelper.convert(File, File, ...)` now rejects `null` output targets instead of returning a misleading success
  result.
- Keep `UnionCache` internal/package-private so it is not exposed as part of the supported public API surface.
- `MiniDictJson` now accepts legacy two-element dictionary snapshot arrays (`[map, maxLength]`) while continuing to
  support the current three-element form with `minLength`.
- Refined Javadoc across `OpenCC`, `DictionaryMaxlength`, and `MiniDictJson` to match current runtime behavior and JSON
  schema.
- Refactored `DictionaryMaxlength.toString()` to remove repetitive counting logic while preserving output.

---

## [1.2.1] - 2026-04-03

### Changed

- Update dictionary data.
- Optimized `UnionCache`.
- Optimized core conversion.
- Optimized OfficeHelper.
- Corrected sample code for `MemoryResult` in README.
- Removed legacy deprecated `getDictRefs()`.
- Optimized `openccjavacli` Reflow to handle unclosed dialog text.

---

## [1.2.0] - 2026-02-21

### Added

- Added support for the PDF file type as input in `openccjavacli` subcommand `pdf`

### Changed

- `OpenccConfig` as single source of truth for conversion configuration while compatible with legacy config.
- Update dictionary to v1.2.0

---

## [1.1.1] - 2025-11-25

### Changed

- Refactored `OfficeHelper` to include a core `byte[]`-based `convert()` API for in-memory document processing.
- Updated conversion result handling: introduced unified abstract `Result` base class with concrete `FileResult` and
  `MemoryResult` subtypes.
- Ensured backward compatibility: legacy `Result` return type remains valid and unchanged for existing users.

---

## [1.1.0] - 2025-10-10

### Added

- Introduced `StarterIndex` and `UnionCache` to speed up conversion.
- Added `OpenCC.setVerboseLogging(boolean)` to enable or disable runtime logging.
    - When enabled, informational messages about dictionary loading, fallbacks, and diagnostics are printed to the
      console.
    - By default, logging is disabled to keep GUI and CLI outputs clean.

### Changed

- **Static dictionary implementation**:  
  Dictionaries are now loaded once per JVM (lazy-loaded via `DictionaryHolder`) and shared by all `OpenCC` instances.
    - Improves startup performance and reduces memory usage for GUI apps (e.g. JavaFX) and helper classes (e.g.
      `OfficeHelper`).
    - Log messages are emitted on first load:
        - **INFO** when loaded from file system or embedded resource.
        - **WARNING** when falling back to plain-text dictionary sources.

- `OpenCC.zhoCheck(String)` is now a **static method** for clarity and consistency.  
  Existing instance calls `myOpenCC.zhoCheck(text)` will no longer compile.  
  Use one of:
    - `OpenCC.zhoCheck(text)` – preferred static usage.
    - `myOpenCC.zhoCheckInstance(text)` – for backward-compatible instance style.

- Added **Starter Length Mask** for faster dictionary lookup and reduced branching.

### Migration Notes

#### Before (v1.0.3)

```java
OpenCC cc = new OpenCC("s2t");
int result = cc.zhoCheck("汉字");
```

### After (v1.1.0)

```java
// Preferred static usage
int result = OpenCC.zhoCheck("汉字");

// Or for compatibility with old instance style
OpenCC cc = new OpenCC("s2t");
int result = cc.zhoCheckInstance("汉字");

```

> ⚠️ Note: The dictionary is now shared across all `OpenCC` instances.  
> Any modification to the dictionary object will affect all instances in the JVM.

---

## [1.0.3] - 2025-09-30

### Changed

- Update dictionaries
- DictionaryMaxlength: computes and stores `minLength`.
- JSON writer now emits `[map,max,min]`
- Performance: bitset `isDelimiter()`; faster `getSplitRanges()`.
- No public API breaks.

### Announced

- New JSON blocks: `st_punctuations`, `ts_punctuations` (`[ {dict}, maxLength, minLength ]`).
- These are reserved for the next major and not used by runtime conversion yet.
- `translatePunctuation()` is deprecated and will be removed in v1.1.0.
- `zhoCheck()` will be changed from instance to static function in next major version (v1.1.0).

---

## [1.0.2] - 2025-08-31

### Changed

- Refactored all code to be **Java 8+** compatible

### Fixed

- Artifacts compiled as Java 17+ in GitHub Action (should be Java 11+)

---

## [1.0.1] - 2025-08-16

### Changed

- Dropped all Jackson JSON dependencies to reduce JAR size and improve startup time.
- Implemented `MiniDictJson`, a minimal, schema-specific JSON parser and serializer for `DictionaryMaxlength`.
- `DictionaryMaxlength.fromJsonNoDeps()` and related methods now use `MiniDictJson` internally.
- `serializeToJsonNoDeps()` and `serializeToJsonStringNoDeps()` added for Jackson-free JSON export.
- Code refactored for **JDK 11+ compatibility** (removed enhanced `switch` syntax and newer language constructs).
- All CLI and library functions verified to work without Jackson present on the classpath.
- Resulting JARs (`openccjava` and `openccjavacli`) are now fully self-contained and **module-info friendly**.

---

## [1.0.0] - 2025-07-30

### Added

- 🎉 First official release of `OpenccJava` to [JitPack.io](https://jitpack.io/#laisuk/OpenccJava)
- ✅ Core `openccjava` module: pure Java implementation of `OpenCC-compatible converter`
- ✅ Support for `OpenCC` configuration strings (e.g., `"s2t"`, `"tw2sp"`)
- ✅ Dictionary loader from default or custom `dicts/` folder
- ✅ Optional punctuation conversion (`convert(text, true)`)
- ✅ CLI support via `openccjavacli` module (e.g., `OpenccJava.bat`)
- ✅ Office and EPUB document conversion (DOCX, XLSX, PPTX, ODT, EPUB)
- ✅ Optional font-name preservation in converted Office files
- ✅ Compatible with JDK 17+ (tested with OpenJDK 17 and 21)
- ✅ Published example usage, CLI docs, and integration notes in README

---

