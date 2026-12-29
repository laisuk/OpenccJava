<!--suppress UnnecessaryModifier -->

# OpenccJava

[![Maven Central](https://img.shields.io/maven-central/v/io.github.laisuk/openccjava.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.laisuk/openccjava)
[![javadoc](https://javadoc.io/badge2/io.github.laisuk/openccjava/javadoc.svg)](https://javadoc.io/doc/io.github.laisuk/openccjava)
[![Total Downloads](https://img.shields.io/github/downloads/laisuk/openccjava/total.svg)](https://github.com/laisuk/openccjava/releases)
[![Latest Downloads](https://img.shields.io/github/downloads/laisuk/openccjava/latest/total.svg)](https://github.com/laisuk/openccjava/releases/latest)
[![](https://jitpack.io/v/laisuk/OpenccJava.svg)](https://jitpack.io/#laisuk/OpenccJava)

**Pure Java**, **self-contained** implementation of **`OpenCC`** for **Traditional ↔ Simplified Chinese**
text conversion, with full **Office/EPUB** document support and a lightweight **CLI**.

## ✨ Features

- ✅ **High performance** – implements advanced optimization techniques for near-native speed:
    - **Static dictionaries** preloaded into memory for zero-overhead lookups.
    - **Starter index tables** accelerate segmentation by jumping directly to valid first characters.
    - **Starter masks** and **union masks** (bitwise-optimized) for constant-time gating of valid phrase starts.
    - **Starter unions** merge multiple dictionary sources efficiently, eliminating redundant scans.
    - **Length-aware segmentation** using per-starter `minLen` / `maxLen` limits to reduce iteration overhead.
    - **Zero-copy scanning** and **surrogate-safe UTF-16 iteration** to handle all BMP and non-BMP characters
      accurately.
    - **Pre-allocated buffers** and **minimal** `String` / `char[]` **allocations** to avoid GC overhead during large
      conversions.
    - **Fully parallelized dictionary initialization**, ensuring instant startup after first load.

  > Result: performance **on par with native `OpenCC` implementations (C++/Rust)**,
  > verified with multi-million-character benchmarks.

- ✅ **Accurate with non-BMP CJK** – correctly handles astral Chinese characters (CJK Ext. B–G, U+20000+), using
  surrogate-safe scanning and max-match across code points.
- ✅ **Pure Java, no JNI** – easy to use on any JVM (JDK 1.8+), no native libraries required.
- ✅ **Thread-safe convenience conversion** – use `OpenCC.convert(...)` for one-off conversions with shared, lazy-loaded
  dictionaries that are loaded only once per defining class loader.
- ✅ **Wide format support** – convert plain text and Office documents: `.docx`, `.xlsx`, `.pptx`, `.odt`, `.epub`, etc.
- ✅ **Optional font name preservation** – keep original fonts when processing Office documents.
- ✅ **CLI tool included** (`OpenccJavaCli.bat`) – convert files or stdin with flexible encoding options.
- ✅ **Cross-platform** – runs on Windows, Linux, and macOS without extra dependencies.
- ✅ **Self-contained** – no third-party dependencies, just the JDK.
- ✅ **Small Seal Script** – convert Simplified/Traditional Chinese with `s2seal`, `t2seal`, `seal2s`, and `seal2t`.
- ✅ **Drop-in replacement for `OpenCC` configs** – supports the same dictionary structure and configs.

---

## 📦 Distribution

- Available on [Maven Central](https://central.sonatype.com/artifact/io.github.laisuk/openccjava)
  and [JitPack](https://jitpack.io/#laisuk/OpenccJava).
- Works with build tools like **Maven** and **Gradle**.
- CLI binaries included in GitHub releases.

---

## 🌐 OpenccJava CJK Conversion Tool Demo

Try **OpenccJava** directly in your browser—no installation required!

Powered by the Java conversion engine compiled with **TeaVM**, the demo supports both **WebAssembly GC** and
**JavaScript** backends. All text and document conversions run locally in your browser.

Both backends benefit from optimized dictionary initialization, including streaming JSON parsing and
pre-sized dictionary maps. The JavaScript backend additionally uses streaming decoding of embedded
dictionary resources to reduce temporary memory allocations during startup.

- 🚀 **[Launch Online Demo](https://laisuk.github.io/OpenccJava/)** — Convert Simplified and Traditional Chinese,
  regional variants, Japanese Shinjitai, and more.
- ⚡ **[WebAssembly GC Backend](https://laisuk.github.io/OpenccJava/?backend=wasm)** — Preferred browser runtime for
  Chinese text conversion.
- 🌐 **[JavaScript Backend](https://laisuk.github.io/OpenccJava/?backend=js)** — Alternative runtime for browsers
  without WebAssembly GC support.
- 📚 **Custom Dictionaries** — Add, append, or override dictionary entries with multiple configurable slots, without
  modifying the built-in dictionaries.
- 📄 **Office & EPUB Conversion** — Convert DOCX, XLSX, PPTX, ODT, ODS, ODP, and EPUB files, with optional font
  preservation.
- 🔤 **Text Encoding Detection** — Automatically detect common Chinese and Japanese text encodings when converting TXT/MD
  files through the Drop Zone.
- 🛠️ **Unicode Utilities** — Unicode compatibility normalization, DeTofu character recovery, and GB mojibake repair.
- 🎨 **Modern Responsive Interface** — Light, Dark, and System themes, dual text editors, character counts, and
  conversion statistics.

**Privacy-friendly:** Text, documents, and custom dictionary entries are processed locally in your browser. No
server-side conversion service is required.

---

## Modules

### `openccjava`

Reusable Java library for programmatic conversion.

## 🚀 Installation / Setup

### Option 1: Use from [Maven Central](https://central.sonatype.com/)

**Gradle (Kotlin DSL):**

```kotlin
dependencies {
    implementation("io.github.laisuk:openccjava:1.6.1")
}
```

**Gradle (Groovy):**

```groovy
dependencies {
    implementation 'io.github.laisuk:openccjava:1.6.1'
}
```

**Maven:**

```xml

<dependency>
    <groupId>io.github.laisuk</groupId>
    <artifactId>openccjava</artifactId>
    <version>1.6.1</version>
</dependency>
```

### Option 2: Use with [JitPack](https://jitpack.io)

(Alternative if you want to build directly from GitHub tags)

**Gradle:**

```groovy
repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}
dependencies {
    implementation 'com.github.laisuk:OpenccJava:v1.6.1' // replace with latest tag
}
```

**Maven:**

```xml

<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
<groupId>com.github.laisuk</groupId>
<artifactId>OpenccJava</artifactId>
<version>v1.6.1</version>
</dependency>
```

### Option 3: Clone and Build Locally

```bash
git clone https://github.com/laisuk/OpenccJava.git
cd OpenccJava
./gradlew build
```

- Built `.jar` will be in `openccjava/build/libs/`.
- CLI tools are built in `openccjavacli/build/libs/`.

### Option 4: Local Drop-In Module

If you don’t want to rely on `mavenCentral` or `JitPack`:

1. Copy the `openccjava/` folder into your own project.
2. Edit settings.gradle:

```groovy
include("openccjava")
```

3. Add to your dependencies:

```groovy
implementation project(":openccjava")
```

That’s it! No Internet required, no JARs to manage.

---

### 🧩 Required Dependencies

- `openccjava` (the core library) has **no external runtime dependencies**.
- `openccjavacli` (the command-line tool) bundles [picocli](https://picocli.info) automatically when built with
  `./gradlew distZip`.

👉 If you only use the library in your project (`io.github.laisuk:openccjava`), you don’t need to add anything else to
your classpath.

---

## 📖 OpenccJava API Usage

`OpenCC` provides conversion between Simplified and Traditional Chinese (and variants) using configurable dictionaries.
Examples below use `openccjava.OpenCC` and `openccjava.OpenccConfig`; import these types as needed.

Use one `OpenCC` instance per thread, or synchronize access to its mutable configuration and diagnostics.
Static `OpenCC.convert(...)` calls create separate instances and share the default dictionary. Treat shared
or attached dictionaries and cached conversion plans as immutable.

`convert(null)` and `convert("")` return `"Input text is null or empty"` and record it in `getLastError()`.
Successful conversions do not clear a previous diagnostic; call `clearLastError()` explicitly. Direct directional
methods such as `s2t(text, false)` preserve null and empty input and select their own mode independently of
`getConfig()`. Punctuation conversion is disabled by default; the `p` suffix in a config name selects regional
phrase mappings, not punctuation conversion. Static convenience overloads do not accept a punctuation flag;
use `converter.convert(text, true)` when needed.

Configuration parsing ignores case and surrounding whitespace. Null, blank, or unknown configurations fall back
to `s2t`; use `OpenccConfig.tryParse(value)` to validate first (it returns null for invalid input). Because the
configuration overloads accept both `String` and `OpenccConfig`, an untyped null argument is ambiguous in Java.

### 🔧 Constructor Overloads

```java
java.util.List<CustomDictSpec> customSpecs = java.util.Collections.emptyList();

OpenCC fromStringConfig = OpenCC.fromConfig("s2t");
OpenCC fromTypedConfig = OpenCC.fromConfig(OpenccConfig.TW2SP);
OpenCC defaultConverter = new OpenCC();
OpenCC stringConverter = new OpenCC("tw2sp");
OpenCC typedConverter = new OpenCC(OpenccConfig.S2HK);
OpenCC stringCustomConverter = new OpenCC("s2t", customSpecs);
OpenCC typedCustomConverter = new OpenCC(OpenccConfig.S2T, customSpecs);
// @deprecated
OpenCC legacyPathConverter = new OpenCC("s2t", java.nio.file.Paths.get("dicts"));
```

### 🔤 Basic Conversion

```java
import openccjava.OpenCC;

public class Example {
    public static void main(String[] args) {
        OpenCC converter = new OpenCC("s2t");
        String result = converter.convert("汉字转换");
        System.err.println(result); // → 漢字轉換

        String withPunctuation = converter.convert("“春眠不觉晓”", true);
        System.err.println(withPunctuation); // → 「春眠不覺曉」
    }
}
```

### ⚡ Static Convenience Conversion

For thread-safe, one-off conversions, use either static convenience API:

- `OpenCC.convert(String text, OpenccConfig config)`
- `OpenCC.convert(String text, String config)`

```java
String result = OpenCC.convert(
        "欢迎使用OpenCC",
        OpenccConfig.S2T);
```

```java
String result = OpenCC.convert(
        "软件工程",
        "s2t");
```

These methods share a lazy-loaded dictionary, loaded once per defining class loader. For repeated conversions,
custom dictionaries, or advanced usage, create and reuse an `OpenCC` instance as shown above.

### ⚙️ Configuration & Error Handling

```java
import openccjava.OpenCC;
import openccjava.OpenccConfig;

public class Example {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();

        cc.setConfig("t2s");
        String cfg = cc.getConfig();           // → "t2s"
        OpenccConfig cfgId = cc.getConfigId(); // → OpenccConfig.T2S

        cc.setConfig("invalid_config");
        String fallback = cc.getConfig();      // → "s2t" (default fallback)
        String err = cc.getLastError();        // → explains the fallback
        boolean hasErr = cc.hasLastError();    // → true
        cc.clearLastError();
    }
}
```

### 🧠 Auto Variant Detection

```java
import openccjava.OpenCC;

public class Example {
    public static void main(String[] args) {
        int code = OpenCC.zhoCheck("漢字");  // 1 = Traditional, 2 = Simplified, 0 = Unknown/Mixed

        // Deprecated compatibility instance method still exists:
        OpenCC cc = new OpenCC("s2t");
        int legacyCode = cc.zhoCheckInstance("汉字");
    }
}
```

### 🔄 Direct Conversion APIs (Optional Use)

For every supported configuration, `cc.convert(text, true)` enables punctuation conversion;
`false` preserves punctuation. Traditional/Taiwan/Hong Kong and Traditional↔Japanese configurations
apply punctuation after the main conversion in a separate Round 2. Although Japanese text rarely
uses the affected Chinese punctuation forms, the explicit flag is honored consistently.
The single-argument `convert(text)` behavior is unchanged; existing callers need no changes.

```java
import openccjava.OpenCC;

public class Example {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();
        cc.s2t("汉字", false);       // 漢字 - Simplified → Traditional
        cc.t2s("漢字", false);       // 汉字 - Traditional → Simplified
        cc.s2tw("汉字", false);      // 漢字 - Simplified → Taiwan Traditional
        cc.tw2sp("臺灣計程車", false); // 台湾出租车 - Taiwan Traditional → Simplified with idioms
        cc.s2hkp("香港鼠标", false); // 香港滑鼠 - Simplified → Hong Kong Traditional with phrases
        cc.hk2sp("香港滑鼠", false); // 香港鼠标 - Hong Kong Traditional with phrases → Simplified
        cc.t2hkp("光標", false);          // 游標 - Traditional → Hong Kong Traditional with phrases
        cc.hk2tp("游標", false);          // 光標 - Hong Kong Traditional with phrases → Traditional
        cc.t2jp("傳統", false);             // 伝統 - Traditional → Japanese Kanji
        cc.t2jp("“廣國”", true); // 「広国」 - explicit punctuation conversion
    }
}
```

All directional conversion methods take a boolean punctuation flag as the second parameter. Starting with 1.5.0,
callers of the formerly single-argument methods must pass `false` to retain their previous behavior, or `true` to
enable punctuation conversion. Use `s2hkp` / `hk2sp` for phrase-aware Hong Kong conversions to or from Simplified
Chinese.
Use `t2hkp` / `hk2tp` when `HKPhrases.txt` / `HKPhrasesRev.txt` should be applied directly between general Traditional
and Hong Kong Traditional Chinese.

## Unicode compatibility normalization

`OpenCC` Java provides optional Unicode compatibility pre-processing through the `OpenCC` API. These helpers normalize
CJK compatibility and variant forms before `OpenCC` segmentation and dictionary conversion.

Normalization is separate from normal `OpenCC` dictionary conversion. It does not modify dictionary data, regional
conversion rules, punctuation handling, script detection, or conversion configuration.

Three normalization modes are available:

* `normalizeCompat(...)` — normalizes Unicode CJK Compatibility Ideographs.
* `normalizeUnicodeCompat(...)` — normalizes additional Unicode CJK compatibility and allograph mappings.
* `normalizeCompatExtended(...)` — applies the additional Unicode compatibility mappings first, then CJK Compatibility
  Ideograph normalization.

For text that may contain mixed compatibility or variant forms, `normalizeCompatExtended(...)` is the recommended
pre-processing option.

For converted text, the recommended order is:

1. Normalize the input with `normalizeCompat(...)`, `normalizeUnicodeCompat(...)`, or `normalizeCompatExtended(...)`.
2. Run normal `OpenCC` conversion with `convert(...)`.
3. Optionally run DeTofu on the converted result for display fallback.

### Java API usage

Normalize CJK Compatibility Ideographs:

```java
import openccjava.OpenCC;

public class CompatIdeographsExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();

        System.out.println(
                cc.normalizeCompat("天龍八部書裡的喬峰是契丹人")
        );
        // 天龍八部書裡的喬峰是契丹人

        System.out.println(
                cc.normalizeCompat("abc天龍八部書裡的喬峰是契丹人123")
        );
        // abc天龍八部書裡的喬峰是契丹人123

        System.out.println(
                cc.normalizeCompat("鼖鼻𪘀")
        );
        // 鼖鼻𪘀
    }
}
```

Normalize additional Unicode compatibility and allograph forms:

```java
import openccjava.OpenCC;

public class UnicodeCompatExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();

        String input = "聼聼竒羙䂖甁噐";

        System.out.println(cc.normalizeUnicodeCompat(input));
        // 聽聽奇美石瓶器
    }
}
```

Apply extended compatibility normalization:

```java
import openccjava.OpenCC;

public class CompatExtendedExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();

        String input = "聼聼竒羙⽟䂖甁噐⾳";

        System.out.println(cc.normalizeCompatExtended(input));
        // 聽聽奇美玉石瓶器音
    }
}
```

`normalizeCompatExtended(...)` applies normalization in this order:

1. Additional Unicode compatibility/allograph mappings.
2. CJK Compatibility Ideograph mappings.

This allows input containing both forms to be normalized in one operation.

### Normalize before conversion

```java
import openccjava.OpenCC;
import openccjava.OpenccConfig;

public class CompatBeforeConvertExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC(OpenccConfig.T2S);

        String input = "天龍八部書裡的聼眾";

        String normalized = cc.normalizeCompatExtended(input);
        String converted = cc.convert(normalized);

        System.err.println(normalized);
        // 天龍八部書裡的聽眾

        System.err.println(converted);
        // 天龙八部书里的听众
    }
}
```

### Unicode compatibility API

- `OpenCC.normalizeCompat(...)`
- `OpenCC.normalizeUnicodeCompat(...)`
- `OpenCC.normalizeCompatExtended(...)`

Built-in normalization data is embedded under:

- `dicts/CJK_Compatibility_Ideographs.txt`
- `dicts/Unicode_Compatibility.txt`

Characters without a matching normalization entry are preserved unchanged. Normalization is opt-in and is not performed
automatically by `convert(...)`.

## DeTofu display-compatible fallback

DeTofu is an optional post-conversion display compatibility pass. It replaces only mapped tofu-risk rare CJK extension
characters with display-compatible fallback characters. It is useful after conversions such as `t2s`, where some rare
Traditional characters may convert to non-BMP Simplified extension characters that render as boxes on some systems,
browsers, document viewers, e-book readers, or mobile platforms.

For example, `驂騑` converted by `t2s` may become `骖𬴂`. Applying DeTofu can turn it into `骖騑` for safer display.
Unknown or unmapped characters are preserved unchanged.

If input may contain CJK Compatibility Ideographs, normalize them before conversion. DeTofu remains the opposite side of
the pipeline and runs after conversion.

DeTofu is not part of `OpenCC` dictionary conversion logic. It does not affect phrase matching, regional variants,
punctuation conversion, script detection, or dictionary data. Apply it after normal `OpenCC` conversion when display
compatibility is more important than preserving every converted rare extension character.

Built-in mappings are embedded under `dicts/CharactersTofu.txt`. Users do not need to manage this file for normal usage.

### Java API usage

```java
import openccjava.OpenCC;
import openccjava.OpenccConfig;
import openccjava.DeTofu;

public class DeTofuApiExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC(OpenccConfig.T2S);

        String converted = cc.convert("儼驂騑於上路，訪風景於崇阿，𱁬");
        String safe = cc.deTofu(converted, DeTofu.Level.ExtB);

        System.err.println(safe);
        // 俨骖騑于上路，访风景于崇阿，𱁬
    }
}
```

You can also use the DeTofu utility directly:

```java
import openccjava.DeTofu;

public class DeTofuDirectExample {
    public static void main(String[] args) {
        String safe = DeTofu.convert("骖𬴂", DeTofu.Level.ExtB);
        System.err.println(safe);
        // 骖騑
    }
}
```

### DeTofu API

- `DeTofu.convert(...)`
- `OpenCC.deTofu(...)`
- `OpenCC.deTofuWithCustomFile(...)`
- `OpenCC.deTofuWithCustomPairs(...)`
- `DeTofu.builtinMap(...)`
- `DeTofu.Map.withCustomFile(...)`
- `DeTofu.Map.withCustomPairs(...)`

### Custom fallback file

OpenccJava supports both file-based and in-memory custom DeTofu mappings. File-based mappings are convenient for CLI and
external configuration. In-memory mappings are useful for applications that generate or manage fallback mappings
programmatically.

- `deTofuWithCustomFile(...)`
- `deTofuWithCustomPairs(...)`

```java
import openccjava.OpenCC;
import openccjava.DeTofu;

public class DeTofuCustomFileExample {
    public static void main(String[] args) throws Exception {
        OpenCC cc = new OpenCC();

        String safe = cc.deTofuWithCustomFile(
                "𣭲毛",
                DeTofu.Level.ExtB,
                "custom-tofu.txt"
        );

        System.err.println(safe);
        // 氂毛
    }
}
```

Custom DeTofu fallback files use UTF-8 text with one mapping per line:

```text
# Format: tofu_char<TAB>fallback_char<TAB>extension
𣭲	氂	B
𬴂	騑	ExtC
```

Blank lines and lines beginning with `#` are ignored. The extension column accepts compact `B`-`I` or legacy
`ExtB`-`ExtI`. Custom mappings are applied after built-in mappings and override built-in mappings for the same tofu-risk
character.

### Custom in-memory fallback mappings

```java
public String deTofuWithCustomPairs(
        String text,
        DeTofu.Level level,
        Map<String, String> pairs
);
```

Use `deTofuWithCustomPairs(...)` when fallback mappings are generated dynamically or loaded from a database,
configuration file, network source, or GUI settings:

```java
import openccjava.OpenCC;
import openccjava.DeTofu;

import java.util.HashMap;
import java.util.Map;

public class DeTofuCustomPairsExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC();

        Map<String, String> pairs = new HashMap<>();
        pairs.put("𣭲", "氂");
        pairs.put("𬴂", "騑");

        String safe = cc.deTofuWithCustomPairs(
                "𣭲毛 骖𬴂",
                DeTofu.Level.ExtB,
                pairs
        );

        System.err.println(safe);
        // 氂毛 骖騑
    }
}
```

Keys are tofu-risk characters. Values are display-compatible fallback characters. Custom mappings are applied after
built-in mappings and override built-in mappings for the same tofu-risk character.

### Level behavior

DeTofu levels are threshold-based:

- `ExtB` means ExtB and above.
- `ExtC` means ExtC and above.
- `ExtD` means ExtD and above.
- `ExtE` means ExtE and above.
- `ExtF` means ExtF and above.
- `ExtG` means ExtG and above.
- `ExtH` means ExtH and above.
- `ExtI` means ExtI only.

CLI aliases may use `all`, `ext-b`, `ext-c`, `ext-d`, `ext-e`, `ext-f`, `ext-g`, `ext-h`, or `ext-i`.

### 📘 User Custom Dictionaries

Custom dictionaries patch specific `OpenCC` dictionary slots. The base official dictionaries are loaded first, then
custom
dictionary files and/or in-memory pairs are applied to the selected slots.

`TWVariantsPhrases` and `HKVariantsPhrases` are forward regional variant phrase slots. They are applied before
`TWVariants` / `HKVariants`, so phrase-level regional variants win over conflicting character-level variants. The
built-in `TWVariantsPhrases.txt` and `HKVariantsPhrases.txt` files are required official dictionaries; missing files are
load errors, the same as other official dictionary files.

Normal `OpenCC` usage uses the lazy default `DictionaryHolder` singleton. Constructors accepting
`List<CustomDictSpec>` copy that shared dictionary and patch the copy. To load text dictionaries independently of
`DictionaryHolder`, use `DictionaryMaxlength.fromDicts(...)` or `OpenCC.fromDicts(...)`. Post-load
customization with `withCustomDicts(...)` returns a copy without mutating the original dictionary. After an `OpenCC`
instance
is constructed, treat its attached dictionary as immutable because conversion-plan metadata may be cached from its
contents. The `OpenCC` instance itself remains mutable through configuration and diagnostic-state APIs; do not modify
that state concurrently with conversion or state access unless callers provide external synchronization.

Custom-spec constructors retain the shared base dictionary as well as the customized copy. Independently loaded
text dictionaries also occupy separate memory. Reuse a prepared dictionary when constructing multiple converters,
and treat it as immutable.

#### CustomDictMode

- `CustomDictMode.Append` merges custom entries into the existing slot. Custom entries win if keys already exist. This
  is the recommended/default mode for most users.
- `CustomDictMode.Override` replaces the selected slot before applying custom entries. This is advanced mode. Other
  slots in the same conversion chain may still run afterward; for example, `STCharacters` may still apply after
  `STPhrases`.

#### Portable Custom-Dictionary Specifications

A portable custom-dictionary token has this grammar:

```text
<slot>:<append|override>:<path>
```

Use `CustomDictSpec.parse(...)` for tokens from a command line, configuration file, or another textual source. Slot and
mode matching is case-insensitive. Slot matching is otherwise strict: numeric values, unknown names, deprecated names,
and hyphen/underscore aliases are rejected. The parser splits into at most three fields, preserving Windows drive-letter
paths and any additional colons allowed by the host platform's `Path` implementation. Parsing validates syntax but does
not test whether the file exists; file access occurs when a `DictionaryMaxlength` API applies the spec.

```java
CustomDictSpec parsed = CustomDictSpec.parse(
        "hkphrasesrev:append:C:\\data\\my_hk_dict.txt"
);

DictionaryMaxlength parsedDictionary = DictionaryMaxlength
        .fromDicts()
        .withCustomDicts(Collections.singletonList(parsed));
```

Use `CustomDictSpec.fromFile(...)` when the slot, path, and mode are already strongly typed:

```java
CustomDictSpec typed = CustomDictSpec.fromFile(
        DictSlot.HKPhrasesRev,
        Paths.get("data", "my_hk_dict.txt"),
        CustomDictMode.Append
);
```

`parse(...)` and `fromFile(...)` construct specifications only. Apply them with
`DictionaryMaxlength.withCustomDicts(...)`, or pass them to a `DictionaryMaxlength.fromDicts(...)` or `OpenCC`
construction API that accepts specs.

`DictSlot.activeSlots()`, `DictSlot.supportedCanonicalNames()`, and `DictSlot.supportedSlotDisplay()` expose the active
contract. `DictSlot.parse(...)` parses a canonical name and `toCanonicalName()` formats one. Canonical names—not enum
ordinals—are the stable external contract. `JPVariants` and `JPVariantsRev` remain deprecated enum constants so legacy
Java source compiles, but they are inactive and are rejected by parsing, typed spec factories, and dictionary
application.

The token format is intentionally unified across the C#, Java, Rust, and Python `OpenCC` ecosystem. This section
documents
the Java public parser and Java CLI delegation; it does not claim equivalent public APIs in another language where that
language's own documentation does not expose them.

#### Dictionary File Format

Custom dictionary files use the same parser as `OpenCC` text dictionaries:

- UTF-8 text
- One entry per line
- `source<TAB>target`
- Blank/comment lines follow existing parser behavior
- Only the first target token is used, matching `OpenCC` dictionary behavior

#### File-Based vs In-Memory Custom Dictionaries

- File-based custom dictionaries use `CustomDictSpec.fromFile(...)` or `CustomDictSpec.fromFiles(...)` and load UTF-8
  `OpenCC` text dictionary files.
- In-memory custom dictionaries use `CustomDictSpec.fromPairs(...)` and apply a `Map<String, String>` directly, which is
  useful for runtime terms or application-provided user dictionaries.
- When custom specs for the same slot include both file paths and pairs, apply file specs first and pair specs
  afterward. Pair entries override file entries when the same source key exists; internally, `pairs` are applied after
  `paths`.
- Insertion order is preserved for in-memory pairs. Use `LinkedHashMap` when order matters.

Forward Taiwan/Hong Kong regional variant phrase slots can also be patched with append or override specs:

```java
import openccjava.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class RegionalVariantPhraseExample {
    public static void main(String[] args) {
        Map<String, String> pairs = new HashMap<>();
        pairs.put("喫茶小舖", "喫茶小舖");

        CustomDictSpec spec = CustomDictSpec.fromPairs(
                DictSlot.TWVariantsPhrases,
                pairs,
                CustomDictMode.Append
        );

        DictionaryMaxlength dict = DictionaryMaxlength
                .fromDicts()
                .withCustomDicts(Collections.singletonList(spec));

        OpenCC opencc = new OpenCC(OpenccConfig.S2TW, dict);
        System.out.println(opencc.convert("喫茶小舖", false));
    }
}
```

#### Construction-Time Customization

Use the `OpenCC` custom dictionary constructors when you want a concise construction-time override for one converter.
These constructors copy the shared dictionary first, apply the specs to that copy, and leave the shared
`DictionaryHolder` singleton unchanged.

```java
import openccjava.*;

import java.nio.file.Paths;
import java.util.Collections;

public class OpenCCCustomDictConstructorExample {
    public static void main(String[] args) {
        OpenCC cc = new OpenCC(
                OpenccConfig.S2T,
                Collections.singletonList(
                        CustomDictSpec.fromFile(
                                DictSlot.STPhrases,
                                Paths.get("custom_st_phrases.txt"),
                                CustomDictMode.Override
                        )
                )
        );

        System.out.println(cc.convert("测试词"));
    }
}
```

Use the string-config overload when your config comes from CLI options, config files, or other user input:

```java
OpenCC cc = new OpenCC("s2t", customSpecs);
```

Use `OpenCC.fromDicts(...)` or `DictionaryMaxlength.fromDicts(..., specs)` when you want to load official dictionary
text files and apply custom entries before constructing the converter.

```java
import openccjava.*;

import java.nio.file.Paths;
import java.util.Collections;

public class CustomDictFileExample {
    public static void main(String[] args) {
        OpenCC cc = OpenCC.fromDicts(
                OpenccConfig.S2T,
                Collections.singletonList(
                        CustomDictSpec.fromFile(
                                DictSlot.STPhrases,
                                Paths.get("custom_st_phrases.txt"),
                                CustomDictMode.Append
                        )
                )
        );

        System.out.println(cc.convert("测试词"));
    }
}
```

You can also build a caller-owned `DictionaryMaxlength` at construction time, then pass it to `OpenCC`:

```java
import openccjava.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class CustomDictPairsAtLoadExample {
    public static void main(String[] args) {
        Map<String, String> pairs = new LinkedHashMap<>();
        pairs.put("测试词", "專用詞");
        pairs.put("鼠标", "滑鼠");

        DictionaryMaxlength dict = DictionaryMaxlength.fromDicts(
                Collections.singletonList(
                        CustomDictSpec.fromPairs(
                                DictSlot.STPhrases,
                                pairs,
                                CustomDictMode.Append
                        )
                )
        );

        OpenCC cc = new OpenCC(OpenccConfig.S2T, dict);

        System.out.println(cc.convert("测试词和鼠标"));
    }
}
```

For direct converter construction, `OpenCC.fromDicts(...)` accepts the same specs:

```java
import openccjava.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class OpenCCFromPairsExample {
    public static void main(String[] args) {
        Map<String, String> pairs = new LinkedHashMap<>();
        pairs.put("测试词", "專用詞");
        pairs.put("鼠标", "滑鼠");

        OpenCC cc = OpenCC.fromDicts(
                OpenccConfig.S2T,
                Collections.singletonList(
                        CustomDictSpec.fromPairs(
                                DictSlot.STPhrases,
                                pairs,
                                CustomDictMode.Append
                        )
                )
        );

        System.out.println(cc.convert("测试词和鼠标"));
    }
}
```

#### Post-Load Customization

Use `DictionaryMaxlength.withCustomDicts(...)` when you already have a loaded dictionary, such as one loaded from a
serialized `dictionary_maxlength.json`. It returns a customized copy and does not mutate the original dictionary.

`withCustomDicts(...)` accepts specs created from files, pairs, or both sources:

```java
import openccjava.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class PostLoadCustomPairsExample {
    public static void main(String[] args) {
        Map<String, String> pairs = new LinkedHashMap<>();
        pairs.put("测试词", "專用詞");
        pairs.put("鼠标", "滑鼠");

        DictionaryMaxlength dict = DictionaryMaxlength
                .fromDicts()
                .withCustomDicts(
                        Collections.singletonList(
                                CustomDictSpec.fromPairs(
                                        DictSlot.STPhrases,
                                        pairs,
                                        CustomDictMode.Append
                                )
                        )
                );

        OpenCC cc = new OpenCC(dict);

        System.out.println(cc.convert("测试词和鼠标"));
    }
}
```

`withCustomDictFiles(...)` remains as a deprecated source/binary-compatible forwarding method. New code should use
`withCustomDicts(...)`, including for file-based specs:

```java
import openccjava.*;

import java.nio.file.Paths;
import java.util.Collections;

public class PostLoadCustomDictExample {
    public static void main(String[] args) throws Exception {
        DictionaryMaxlength dict = DictionaryMaxlength
                .fromJsonFileNoDeps("dicts/dictionary_maxlength.json")
                .withCustomDicts(
                        Collections.singletonList(
                                CustomDictSpec.fromFile(
                                        DictSlot.STPhrases,
                                        Paths.get("custom_st_phrases.txt"),
                                        CustomDictMode.Append
                                )
                        )
                );

        OpenCC cc = new OpenCC(OpenccConfig.S2T, dict);

        System.out.println(cc.convert("测试词"));
    }
}
```

#### Multiple Custom Files

Use `CustomDictSpec.fromFiles(...)` to apply multiple files to one slot. Files are applied in list order; later entries
with the same source key win.

```java
import openccjava.*;

import java.nio.file.Paths;
import java.util.Arrays;

public class MultipleCustomDictFilesExample {
    public static void main(String[] args) {
        OpenCC cc = OpenCC.fromDicts(
                OpenccConfig.S2T,
                Arrays.asList(
                        CustomDictSpec.fromFiles(
                                DictSlot.STPhrases,
                                Arrays.asList(
                                        Paths.get("custom_st_phrases.txt"),
                                        Paths.get("project_terms.txt")
                                ),
                                CustomDictMode.Append
                        )
                )
        );

        System.out.println(cc.convert("测试词"));
    }
}
```

File specs and pair specs can be combined. File paths are applied first, then in-memory pairs:

```java
import openccjava.*;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public class CustomDictFilesAndPairsExample {
    public static void main(String[] args) {
        Map<String, String> pairs = new LinkedHashMap<>();
        pairs.put("测试词", "專用詞");
        pairs.put("鼠标", "滑鼠");

        OpenCC cc = OpenCC.fromDicts(
                OpenccConfig.S2T,
                Arrays.asList(
                        CustomDictSpec.fromFiles(
                                DictSlot.STPhrases,
                                Arrays.asList(
                                        Paths.get("custom_st_phrases.txt"),
                                        Paths.get("project_terms.txt")
                                ),
                                CustomDictMode.Append
                        ),
                        CustomDictSpec.fromPairs(
                                DictSlot.STPhrases,
                                pairs,
                                CustomDictMode.Append
                        )
                )
        );

        System.out.println(cc.convert("测试词和鼠标"));
    }
}
```

#### Public API

- `DictSlot.activeSlots()` and `DictSlot.supportedCanonicalNames()` expose active slots and stable external names.
- `DictSlot.parse(...)` strictly parses a case-insensitive canonical active-slot name.
- `DictSlot.toCanonicalName()` formats an active slot without relying on its ordinal.
- `CustomDictMode` selects append or override behavior.
- `CustomDictSpec.parse(...)` parses a portable `<slot>:<append|override>:<path>` token without checking file existence.
- `CustomDictSpec.fromFile(...)` creates a strongly typed spec for one custom dictionary file.
- `CustomDictSpec.fromFiles(...)` creates a spec for multiple custom dictionary files.
- `CustomDictSpec.fromPairs(...)` creates a spec for in-memory custom dictionary pairs.
- `DictionaryMaxlength.fromDicts(List<CustomDictSpec>)` loads default text dictionaries and applies custom specs.
- `DictionaryMaxlength.fromDicts(String, List<CustomDictSpec>)` loads text dictionaries from a base path and applies
  custom specs.
- `DictionaryMaxlength.withCustomDicts(...)` returns a customized copy using specs with files, pairs, or both.
- Deprecated `DictionaryMaxlength.withCustomDictFiles(...)` forwards to `withCustomDicts(...)` for compatibility.
- `OpenCC.fromDicts(...)` creates a converter from a caller-owned custom dictionary.
- `OpenCC(String config, List<CustomDictSpec>)` creates a converter with custom specs and a string config key.
- `OpenCC(OpenccConfig config, List<CustomDictSpec>)` creates a converter with custom specs and a typed config.
- `OpenCC(OpenccConfig config, DictionaryMaxlength dictionary)` creates a converter from a caller-supplied dictionary.
- `OpenCC(DictionaryMaxlength dictionary)` uses the default `s2t` config with a caller-supplied dictionary.

#### DictSlot Mapping

| DictSlot             | Dictionary file              | Serialized field        |
|----------------------|------------------------------|-------------------------|
| STCharacters         | STCharacters.txt             | st_characters           |
| STPhrases            | STPhrases.txt                | st_phrases              |
| STPunctuations       | STPunctuations.txt           | st_punctuations         |
| TSCharacters         | TSCharacters.txt             | ts_characters           |
| TSPhrases            | TSPhrases.txt                | ts_phrases              |
| TSPunctuations       | TSPunctuations.txt           | ts_punctuations         |
| TWPhrases            | TWPhrases.txt                | tw_phrases              |
| TWPhrasesRev         | TWPhrasesRev.txt             | tw_phrases_rev          |
| TWVariants           | TWVariants.txt               | tw_variants             |
| TWVariantsPhrases    | TWVariantsPhrases.txt        | tw_variants_phrases     |
| TWVariantsRev        | TWVariantsRev.txt            | tw_variants_rev         |
| TWVariantsRevPhrases | TWVariantsRevPhrases.txt     | tw_variants_rev_phrases |
| HKPhrases            | HKPhrases.txt                | hk_phrases              |
| HKPhrasesRev         | HKPhrasesRev.txt             | hk_phrases_rev          |
| HKVariants           | HKVariants.txt               | hk_variants             |
| HKVariantsPhrases    | HKVariantsPhrases.txt        | hk_variants_phrases     |
| HKVariantsRev        | HKVariantsRev.txt            | hk_variants_rev         |
| HKVariantsRevPhrases | HKVariantsRevPhrases.txt     | hk_variants_rev_phrases |
| JPSCharacters        | JPShinjitaiCharacters.txt    | jps_characters          |
| JPSCharactersRev     | JPShinjitaiCharactersRev.txt | jps_characters_rev      |
| JPSPhrases           | JPShinjitaiPhrases.txt       | jps_phrases             |
| SealCharacters       | SealCharacters.txt           | seal_characters         |
| SealCharactersRev    | SealCharactersRev.txt        | seal_characters_rev     |
| SealVariants         | SealVariants.txt             | seal_variants           |
| SealVariantsRev      | SealVariantsRev.txt          | seal_variants_rev       |

The deprecated `JPVariants` and `JPVariantsRev` constants are intentionally absent from this active mapping. They remain
compilable compatibility constants but cannot be parsed or used for new dictionary operations.

#### Limitations / Notes

- Custom dictionaries are applied before `OpenCC` construction.
- No runtime hot reload is provided.
- To update custom dictionaries, build a new `DictionaryMaxlength` and then create a new `OpenCC` instance.
- `Override` replaces only the selected slot, not the whole conversion pipeline.
- `Append` is recommended for most user dictionaries.
- If file and pair entries define the same source key, the pair entry wins.
- Wrong slot choice may produce no effect or unexpected fallback behavior.
- `DictionaryHolder` / default singleton is not modified.
- The custom path may load its own dictionary copy; this is intentional and avoids global mutable state.

### 📚 Supported Config Keys

```java
List<String> configs = OpenCC.getSupportedConfigs();
```

The following configuration keys correspond to `OpenCC` conversion modes:

| Config Key | Direction                                       | Description                                                                        |
|------------|-------------------------------------------------|------------------------------------------------------------------------------------|
| **s2t**    | Simplified → Traditional                        | General conversion from Simplified Chinese to Traditional Chinese.                 |
| **t2s**    | Traditional → Simplified                        | Converts Traditional Chinese text to Simplified Chinese.                           |
| **s2tw**   | Simplified → Traditional (Taiwan)               | Uses Taiwan-specific vocabulary and character preferences.                         |
| **tw2s**   | Traditional (Taiwan) → Simplified               | Converts Taiwan Traditional Chinese to Simplified Chinese.                         |
| **s2twp**  | Simplified → Traditional (Taiwan + phrases)     | Applies Taiwan-specific character and phrase mappings.                             |
| **tw2sp**  | Traditional (Taiwan + phrases) → Simplified     | Converts Taiwan-phrased Traditional Chinese to Simplified Chinese.                 |
| **s2hk**   | Simplified → Traditional (Hong Kong)            | Uses Hong Kong variant characters and word choices.                                |
| **hk2s**   | Traditional (Hong Kong) → Simplified            | Converts Hong Kong Traditional Chinese to Simplified Chinese.                      |
| **s2hkp**  | Simplified → Traditional (Hong Kong + phrases)  | Applies HK phrase mappings, HK phrase variants, and HK character variants.         |
| **hk2sp**  | Traditional (Hong Kong + phrases) → Simplified  | Applies HK phrase/variant reverse normalization before Simplified conversion.      |
| **t2tw**   | Traditional → Traditional (Taiwan)              | Normalizes Traditional Chinese to Taiwan variant.                                  |
| **t2twp**  | Traditional → Traditional (Taiwan + phrases)    | Includes Taiwan-specific phrase-level normalization.                               |
| **t2hk**   | Traditional → Traditional (Hong Kong)           | Normalizes Traditional Chinese to Hong Kong variant.                               |
| **t2hkp**  | Traditional → Traditional (Hong Kong + phrases) | Applies HK phrase mappings, HK phrase variants, and HK character variants.         |
| **tw2t**   | Traditional (Taiwan) → Traditional              | Converts Taiwan variant back to general Traditional Chinese.                       |
| **tw2tp**  | Traditional (Taiwan + phrases) → Traditional    | Converts Taiwan phrased Traditional Chinese to general Traditional.                |
| **hk2t**   | Traditional (Hong Kong) → Traditional           | Converts Hong Kong variant back to general Traditional Chinese.                    |
| **hk2tp**  | Traditional (Hong Kong + phrases) → Traditional | Reverses HK phrase and variant mappings to general Traditional Chinese.            |
| **t2jp**   | Traditional → Japanese Shinjitai                | Converts Traditional Chinese characters to Japanese Shinjitai-style kanji.         |
| **jp2t**   | Japanese Shinjitai → Traditional                | Converts Japanese Shinjitai-style kanji back to Traditional Chinese.               |
| **s2seal** | Simplified → Small Seal Script                  | Applies Simplified-to-Traditional conversion, Seal variants, then Seal characters. |
| **t2seal** | Traditional → Small Seal Script                 | Applies Seal variants, then Seal characters.                                       |
| **seal2s** | Small Seal Script → Simplified                  | Decodes Seal characters and variants, then converts to Simplified Chinese.         |
| **seal2t** | Small Seal Script → Traditional                 | Decodes Seal characters and normalizes their regular-script variants.              |

### Small Seal Script usage (since v1.6.0)

```java
OpenCC cc = new OpenCC(OpenccConfig.S2SEAL);
String seal = cc.convert("你好，小篆国际编码18");
// 你𿒛，𽌠𽴖𾇓𿭖𿛛碼18
String traditional = OpenCC.convert(seal, "seal2t");
// 你好，小篆國際編碼18
String simplified = OpenCC.convert(seal, OpenccConfig.SEAL2S);
// 你好，小篆国际编码18

// Direct methods select their own direction independently of the instance config.
String sameSeal = cc.t2seal("你好，小篆國際編碼18", false);
String sealWithQuotes = cc.s2seal("“你好”", true);
String backToSimplified = cc.seal2s(seal, false);
String backToTraditional = cc.seal2t(seal, false);
```

All four configs accept optional punctuation conversion. `s2seal`, `t2seal`, and `seal2t` use Traditional-style
punctuation; `seal2s` uses Simplified-style punctuation. Characters without a dictionary mapping pass through.
Displaying Seal characters requires a font covering the dictionary's supplementary Unicode characters.
Dictionary mappings may be many-to-one, so converting to Seal and back need not reproduce the original text.

```bash
OpenccJavaCli convert -c s2seal -i simplified.txt -o seal.txt
OpenccJavaCli convert -c t2seal -i traditional.txt -o seal.txt -p
OpenccJavaCli convert -c seal2s -i seal.txt -o simplified.txt
OpenccJavaCli convert -c seal2t -i seal.txt -o traditional.txt
OpenccJavaCli convert -c t2seal -i traditional.txt -o seal.txt -D SealCharactersRev:append:custom-seal.txt
```

The same config names work with `office` and `pdf`. The four Seal slots support the existing custom-dictionary
append/override APIs and CLI `-D` option. `SealVariants` normalizes modern characters to regular-script
transcriptions, and `SealCharactersRev` maps those transcriptions to Seal characters; the two other slots decode
these stages in reverse order. Older dictionary folders and JSON snapshots still load, with missing Seal slots
initialized as empty dictionaries; use the updated dictionaries for Seal conversion.


---

### 📋 Verbose Logging (optional for debug)

```java
import openccjava.OpenCC;

public class Example {
    public static void main(String[] args) {
        OpenCC.setVerboseLogging(true);
    }
}

```

Logs will print dictionary load source and fallback behavior. Useful for CLI or testing. Disabled by default to keep GUI
silent.

---

### 🧩 Example – Converting a `.docx` Using `File` → `File` (`FileResult`)

`TextConverter` is the flexible/general API for Office and EPUB conversion: a Java 8 functional interface representing
a `String -> String` transformation over selected text fragments. Callers can compose other transformations without
coupling them to `OfficeHelper`.

`OfficeHelper` handles package mechanics only: ZIP/package reconstruction, DOCX/XLSX/PPTX/ODF/EPUB entry selection,
XLSX inline-string handling, optional font protection (`keepFont`), and EPUB packaging rules.

With `keepFont` enabled, custom converters must preserve the opaque markers in font declarations
in their original order. Changing, removing or duplicating a marker fails the conversion.

`OfficeHelper.zip()` requires distinct source and destination files. When archiving a directory,
it skips the destination and its temporary file. File conversion supports in-place replacement.
Both operations validate a sibling temporary archive before publication. If the filesystem lacks
atomic moves, a failed non-atomic replacement may leave the destination incomplete.

The intended pipeline is: **Normalize compatibility → `OpenCC` conversion / punctuation → DeTofu → write transformed
text back into the Office/EPUB package**. Normalization and DeTofu are optional caller-supplied steps.

```java
import openccjava.OpenCC;
import openccjava.OfficeHelper;
import openccjava.DeTofu;
import openccjava.TextConverter;

import java.io.File;

public class Example {
    public static void main(String[] args) {
        // Input and output files
        File inputFile = new File("example_traditional.docx");
        File outputFile = new File("example_simplified.docx");

        OpenCC opencc = new OpenCC("t2s");
        TextConverter textConverter = text -> {
            String result = opencc.normalizeCompatExtended(text);
            result = opencc.convert(result, true);
            result = opencc.deTofu(result, DeTofu.Level.ExtB);
            return result;
        };

        // Convert the document (output must not be null)
        OfficeHelper.FileResult result = OfficeHelper.convert(
                inputFile,
                outputFile,
                "docx",      // Supported: docx, xlsx, pptx, odt, ods, odp, epub
                textConverter,
                true         // Preserve font names
        );

        // Show result
        if (result.success) {
            System.out.println("✅ Conversion successful: " + outputFile.getAbsolutePath());
        } else {
            System.err.println("❌ Conversion failed: " + result.message);
        }
    }
}
```

### 🧩 Example – Pure In-Memory `.docx` Conversion (`byte[]` → `MemoryResult`)

For a simple `OpenCC`-only transformation, an `OpenCC` instance can be adapted directly to `TextConverter` with a
Java 8 method reference.

```java
import openccjava.OpenCC;
import openccjava.OfficeHelper;
import openccjava.OfficeHelper.MemoryResult;
import openccjava.TextConverter;

import java.nio.file.Files;
import java.nio.file.Paths;

public class ExampleBytes {
    public static void main(String[] args) throws Exception {

        // Load the document entirely into memory
        byte[] inputBytes = Files.readAllBytes(Paths.get("example_simplified.docx"));

        // Create an `OpenCC` converter
        OpenCC converter = new OpenCC("s2t");   // Simplified → Traditional
        TextConverter textConverter = converter::convert;

        // Perform in-memory conversion
        MemoryResult result = OfficeHelper.convert(
                inputBytes,
                "docx",      // Supported: docx, xlsx, pptx, odt, ods, odp, epub
                textConverter,
                true         // Keep font names
        );

        if (result.success) {
            // Save the converted bytes (optional)
            Files.write(Paths.get("example_traditional.docx"), result.data);
            System.out.println("✅ In-memory conversion successful.");
        } else {
            System.err.println("❌ Conversion failed: " + result.message);
        }
    }
}
```

The `byte[]` overload is a pure in-memory conversion path. It does not create a temporary extraction directory or
temporary output archive. The input ZIP container is read directly from memory and rebuilt into a new in-memory ZIP.

Only selected text-bearing package entries are materialized as decoded UTF-8 text. Unchanged entries such as images,
media, embedded files, relationships, and other binary resources are copied directly between the input and output ZIP
streams.

For large filesystem-backed documents, prefer the `File` overload. It uses a separate streaming file-I/O path and avoids
keeping the complete input and output packages in memory at the same time.

### ✔ Notes

- **`MemoryResult`** is returned when you call the **in-memory overload**:

```
OfficeHelper.convert(
        byte[] inputBytes,
        String format,
        TextConverter textConverter,
        boolean keepFont
)
```

- **`FileResult`** is returned when you call the **file-to-file overload**:

```
OfficeHelper.convert(
        File inputFile,
        File outputFile,
        String format,
        TextConverter textConverter,
        boolean keepFont
)
```

> The file-to-file overload does not delegate through the `byte[]` API. It reads the source package as a ZIP stream and
> writes the rebuilt package through file I/O, materializing only the selected text-bearing entries that require
> transformation.

- Existing public `OpenCC` convenience overloads remain supported for source compatibility and convenience on both
  paths:
  `convert(byte[], String, OpenCC, boolean punctuation, boolean keepFont)` and
  `convert(File, File, String, OpenCC, boolean punctuation, boolean keepFont)`.
  Internally, these adapt `OpenCC` conversion to the same `TextConverter`-based package-processing core. Use
  `TextConverter` directly when composing compatibility normalization, `OpenCC` conversion, punctuation, DeTofu, or
  other transformations.

- You may still use `Result` (the abstract base class) as the return type in legacy code.  
  It remains **fully valid** since both `MemoryResult` and `FileResult` extend it.

### ✔ Where this API design shines

#### Ideal for in-memory workflows (`MemoryResult`)

Useful where the package already exists in memory or filesystem access is limited or undesirable:

- **Android** (`ContentResolver` / `InputStream` → `byte[]`)
- **REST APIs** (receive `byte[]`, return `byte[]`)
- **Web/service backends** working with uploaded document bytes
- **Unit tests** (no temporary extraction directory)
- **Other embedded or sandboxed Java environments**

#### Ideal for desktop/server workflows (`FileResult`)

Perfect for traditional file system environments:

- Desktop apps (JavaFX, Swing, AWT)
- Servers and microservices
- Batch `.docx` / `.xlsx` / `.pptx` conversions
- Large-scale scheduled jobs

---

### `openccjavacli`

Command-line tool based on `openccjava`.

#### Build

```bash
./gradlew distZip
```

Zip file will be created in: `openccjavacli/build/distributions/openccjavacli-<version>.zip`

#### Run (after extracting)

```bash
bin/OpenccJavaCli.bat convert -c s2t -i input.txt -o output.txt
```

```
bin/OpenccJavaCli convert --help                                                           
Usage: openccjavacli convert [-EhnpV] -c=<conversion> [--con-enc=<encoding>]
                             [--detofu=<level>] [--detofu-file=<file>]
                             [-i=<file>] [--in-enc=<encoding>] [-o=<file>]
                             [--out-enc=<encoding>] [-D=<slot:mode:path>[,<slot:
                             mode:path>...]]...
Convert plain text using OpenccJava
  -c, --config=<conversion>  Conversion configuration. Supported: s2t, t2s,
                               s2tw, tw2s, s2twp, tw2sp, s2hkp, hk2sp, s2hk,
                               hk2s, t2tw, t2twp, tw2t, tw2tp, t2hk, t2hkp,
                               hk2t, hk2tp, t2jp, jp2t, s2seal, t2seal, seal2s, seal2t
      --con-enc=<encoding>   Console encoding for interactive mode. Ignored if
                               not attached to a terminal. Common <encoding>:
                               UTF-8, GBK, Big5
  -D, --custom-dict=<slot:mode:path>[,<slot:mode:path>...]
                             Apply custom dictionary file. Format: slot:
                               append|override:path. Can be repeated or
                               comma-separated. Supported slots: STCharacters,
                               STPhrases, STPunctuations, TSCharacters,
                               TSPhrases, TSPunctuations, TWPhrases,
                               TWPhrasesRev, TWVariants, TWVariantsPhrases,
                               TWVariantsRev, TWVariantsRevPhrases, HKPhrases,
                               HKPhrasesRev, HKVariants, HKVariantsPhrases,
                               HKVariantsRev, HKVariantsRevPhrases,
                               JPSCharacters, JPSCharactersRev, JPSPhrases,
                               SealCharacters, SealCharactersRev, SealVariants, SealVariantsRev
      --detofu=<level>       Apply tofu-safe fallback after conversion: all,
                               ext-b, ext-c, ext-d, ext-e, ext-f, ext-g, ext-h,
                               ext-i
      --detofu-file=<file>   Load additional DeTofu fallback mappings from a
                               UTF-8 text file. Custom mappings override
                               built-in mappings (requires --detofu)
  -E, --norm-compat-extended Normalize extended Unicode compatibility/allograph
                               forms and CJK Compatibility Ideographs before
                               conversion.
  -h, --help                 Show this help message and exit.
  -i, --input=<file>         Input file
      --in-enc=<encoding>    Input encoding (default: auto for files, UTF-8 for piped stdin)
  -q, --quiet                Suppress detection and completion messages
  -n, --norm-compat          Normalize CJK Compatibility Ideographs before
                               conversion.
  -o, --output=<file>        Output file
      --out-enc=<encoding>   Output encoding
  -p, --punct                Punctuation conversion (default: false)
  -V, --version              Print version information and exit.
```

#### DeTofu fallback with `convert`

```bash
echo "儼驂騑於上路，訪風景於崇阿，𱁬" | openccjavacli convert -c t2s --detofu all
```

Expected output:

```text
俨骖騑于上路，访风景于崇阿，𱁬
```

With a custom fallback file:

```bash
openccjavacli convert -c t2s --detofu all --detofu-file custom-tofu.txt
```

#### Custom Conversion Dictionary (Advanced)

Example: append a custom Hong Kong phrase dictionary for `hk2sp`.

`data/my_hk_dict.txt`:

```text
# Custom Dictionary

細路哥	小男孩
```

```bash
echo "這個細路哥很靈活" | ./openccjavacli convert -c hk2sp --custom-dict hkphrasesrev:append:data/my_hk_dict.txt
这个小男孩很灵活
```

### Office document conversion:

```bash
bin/OpenccJavaCli.bat office -c s2t -i book.docx -o book_converted.docx
bin/OpenccJavaCli.bat office -c t2s -i book.docx -o book_simplified.docx -E -p --detofu ext-b
bin/OpenccJavaCli.bat office -c t2s -i book.epub -o book_simplified.epub -n -p --detofu ext-b --detofu-file custom-tofu.txt -D TSCharacters:append:custom.txt
```

Like `convert`, `office` uses the shared `CliUtils` text pipeline: `normalizeCompatExtended` when
`-E` / `--norm-compat-extended` is present, otherwise `normalizeCompat` when `-n` / `--norm-compat` is present,
then `OpenCC` conversion with optional `-p` punctuation, then optional `--detofu <level>`. The transformed text is
written back into the package. If both normalization flags are supplied, `-E` takes precedence.
`--detofu-file <file>` requires `--detofu` and overrides built-in fallback mappings; `-D` / `--custom-dict`
continues to configure custom dictionaries for the `OpenCC` conversion step.

```
bin/OpenccJavaCli office --help 
Usage: openccjavacli office [-EFhknpV] -c=<conversion> [--detofu=<level>]
                            [--detofu-file=<file>] [-f=<format>] -i=<file>
                            [-o=<file>] [-D=<slot:mode:path>[,<slot:mode:
                            path>...]]...
Convert Office documents using OpenccJava
  -c, --config=<conversion>  Conversion configuration. Supported: s2t, t2s,
                               s2tw, tw2s, s2twp, tw2sp, s2hkp, hk2sp, s2hk,
                               hk2s, t2tw, t2twp, tw2t, tw2tp, t2hk, t2hkp,
                               hk2t, hk2tp, t2jp, jp2t, s2seal, t2seal, seal2s, seal2t
  -D, --custom-dict=<slot:mode:path>[,<slot:mode:path>...]
                             Apply custom dictionary file. Format: slot:
                               append|override:path. Can be repeated or
                               comma-separated. Supported slots: STCharacters,
                               STPhrases, STPunctuations, TSCharacters,
                               TSPhrases, TSPunctuations, TWPhrases,
                               TWPhrasesRev, TWVariants, TWVariantsPhrases,
                               TWVariantsRev, TWVariantsRevPhrases, HKPhrases,
                               HKPhrasesRev, HKVariants, HKVariantsPhrases,
                               HKVariantsRev, HKVariantsRevPhrases,
                               JPSCharacters, JPSCharactersRev, JPSPhrases,
                               SealCharacters, SealCharactersRev, SealVariants, SealVariantsRev
      --detofu=<level>       Apply tofu-safe fallback after conversion: all,
                               ext-b, ext-c, ext-d, ext-e, ext-f, ext-g, ext-h,
                               ext-i
      --detofu-file=<file>   Load additional DeTofu fallback mappings from a
                               UTF-8 text file. Custom mappings override
                               built-in mappings (requires --detofu)
  -E, --norm-compat-extended Normalize extended Unicode compatibility/allograph
                               forms and CJK Compatibility Ideographs before
                               conversion.
  -f, --format=<format>      Target Office format (e.g., docx, xlsx, pptx, odt,
                               epub)
  -F, --convert-filename     Convert the output filename using the selected
                               OpenCC configuration.
  -h, --help                 Show this help message and exit.
  -i, --input=<file>         Input Office file
  -k, --[no-]keep-font       Preserve font-family info (default: false)
  -n, --norm-compat          Normalize CJK Compatibility Ideographs before
                               conversion.
  -o, --output=<file>        Output Office file
  -p, --punct                Punctuation conversion (default: false)
  -V, --version              Print version information and exit.
```

#### Optional flags:

- `--punct`: Enable punctuation conversion.
- `--auto-ext`: Auto-append extension like `_converted`.
- `--keep-font` / `--no-keep-font`: Preserve original fonts (Office only).
- `--in-enc` / `--out-enc`: Specify encoding (e.g. `GBK`, `BIG5`, `UTF-8`).
- `--format`: Force document format (e.g., `docx`, `epub`).
- `--list-configs`: Show supported `OpenCC` configs.

---

### PDF document conversion:

```bash
bin/OpenccJavaCli.bat pdf -c s2t -p -i sample.pdf -o converted.txt --reflow
```

```
Usage: openccjavacli pdf [-CeEhHnprV] [-c=<conversion>] -i=<file> [-o=<file>]
                         [-D=<slot:mode:path>[,<slot:mode:path>...]]...
Extract PDF text, optionally reflow CJK paragraphs, then convert with
OpenccJava                                                                                                                                                          
  -c, --config=<conversion>
                        Conversion configuration. Supported: s2t, t2s, s2tw,
                          tw2s, s2twp, tw2sp, s2hkp, hk2sp, s2hk, hk2s, t2tw,
                          t2twp, tw2t, tw2tp, t2hk, t2hkp, hk2t, hk2tp, t2jp,
                          jp2t, s2seal, t2seal, seal2s, seal2t
  -C, --compact         Compact / tighten paragraph gaps after reflow (default:
                          false)
  -D, --custom-dict=<slot:mode:path>[,<slot:mode:path>...]
                        Apply custom dictionary file. Format: slot:
                          append|override:path. Can be repeated or
                          comma-separated. Supported slots: STCharacters,
                          STPhrases, STPunctuations, TSCharacters, TSPhrases,
                          TSPunctuations, TWPhrases, TWPhrasesRev, TWVariants,
                          TWVariantsPhrases, TWVariantsRev,
                          TWVariantsRevPhrases, HKPhrases, HKPhrasesRev,
                          HKVariants, HKVariantsPhrases, HKVariantsRev,
                          HKVariantsRevPhrases, JPSCharacters,
                          JPSCharactersRev, JPSPhrases, SealCharacters,
                          SealCharactersRev, SealVariants, SealVariantsRev
  -e, --extract         Extract text from PDF document only (default: false)
  -E, --norm-compat-extended
                        Normalize extended Unicode compatibility/allograph
                          forms and CJK Compatibility Ideographs before
                          conversion.
  -h, --help            Show this help message and exit.
  -H, --header          Insert per-page header markers into extracted text
  -i, --input=<file>    Input PDF file
  -n, --norm-compat     Normalize CJK Compatibility Ideographs before
                          conversion.
  -o, --output=<file>   Output text file (UTF-8). If omitted, '<name>_converted.
                          txt' is used next to input.
  -p, --punct           Enable punctuation conversion (default: false)
  -r, --reflow          Reflow CJK paragraphs after extraction (default: false)
  -V, --version         Print version information and exit.
```

### Usage Notes — `openccjavacli pdf`

#### PDF extraction engine

`openccjavacli pdf` uses a **text-based PDF extraction engine** (PDFBox) and is intended for **digitally generated
PDFs** (e-books, research papers, reports).

- ✅ Works best with selectable text
- ❌ Does **not** perform OCR on scanned/image-only PDFs
- ❌ Visual layout (columns, tables, figures) is not preserved

---

#### CJK paragraph reflow

The `--reflow` option applies a **CJK-aware paragraph reconstruction pipeline**, designed for Chinese novels, essays,
and academic text.

Reflow attempts to:

- Join artificially wrapped lines
- Repair cross-line splits (e.g. `面` + `容` → `面容`)
- Preserve headings, short titles, dialog markers, and metadata-like lines

⚠️ **Important limitations**

- Reflow is **heuristic-based**
- It is **not suitable** for:
    - Poetry
    - Comics / scripts
    - Highly informal or experimental layouts
- Web novels often use inconsistent formatting and may require tuning

---

#### Dictionary JSON Serialization

`DictionaryMaxlength` can write dictionary JSON without any external JSON dependency. File output is UTF-8. Use
`pretty=true` for indentation and newlines, or `pretty=false` for compact output with no indentation/newlines. Use
`sortKeys=true` for deterministic lexical key ordering when you want reproducible output, stable diffs, or easier
debugging. Sorting is for output reproducibility and readability, not deserialization speed.

```java
import openccjava.DictionaryMaxlength;

import java.nio.file.Paths;

public class DictionaryJsonExample {
    public static void main(String[] args) throws Exception {
        DictionaryMaxlength dict = DictionaryMaxlength.fromDicts();

        // Pretty, sorted JSON file.
        dict.serializeToJson(Paths.get("dictionary_maxlength.json"), true, true);

        // Compact JSON file.
        dict.serializeToJson("dictionary_maxlength.compact.json", false, false);

        // Compact, sorted JSON file.
        dict.serializeToJson(Paths.get("dictionary_maxlength.compact.sorted.json"), false, true);

        // JSON string serialization.
        String json = dict.serializeToJsonString(false, false);
        System.err.println(json.length());
    }
}
```

The older no-dependency methods such as `serializeToJsonNoDeps(...)`,
`serializeToJsonStringNoDeps()`, `serializeToJsonStringNoDepsCompact()`, and
`serializeToJsonFileNoDepsCompact(...)` remain available for source compatibility.

#### OpenccJava Dictionary Generator

Generate a JSON dictionary from raw `dicts/*.txt`:

```bash
openccjavacli dictgen
openccjavacli dictgen --sort
openccjavacli dictgen --compact
openccjavacli dictgen --compact --sort
```

Plain `dictgen` keeps the previous pretty, sorted output behavior. `--compact` writes compact JSON; add `--sort`
when compact output should also have deterministic lexical key ordering.

```
OpenccJavaCli dictgen --help
Usage: openccjavacli dictgen [-chsV] [-f=<format>] [-o=<filename>] [-D=<slot:
                             mode:path>[,<slot:mode:path>...]]...
Generate base dictionary for OpenccJava
  -c, --compact             Enable non-indented JSON output (default: false)
  -D, --custom-dict=<slot:mode:path>[,<slot:mode:path>...]
                            Apply custom dictionary file. Format: slot:
                              append|override:path. Can be repeated or
                              comma-separated. Supported slots: STCharacters,
                              STPhrases, STPunctuations, TSCharacters,
                              TSPhrases, TSPunctuations, TWPhrases,
                              TWPhrasesRev, TWVariants, TWVariantsPhrases,
                              TWVariantsRev, TWVariantsRevPhrases, HKPhrases,
                              HKPhrasesRev, HKVariants, HKVariantsPhrases,
                              HKVariantsRev, HKVariantsRevPhrases,
                              JPSCharacters, JPSCharactersRev, JPSPhrases,
                              SealCharacters, SealCharactersRev, SealVariants,
                              SealVariantsRev
  -f, --format=<format>     Dictionary output format: [json]
  -h, --help                Show this help message and exit.
  -o, --output=<filename>   Output filename
  -s, --sort                Sort JSON dictionary keys for deterministic output
  -V, --version             Print version information and exit.
```

---

## 🧾 Encodings (Charsets)

- **Linux/macOS**: Terminals are UTF-8 by default. You usually don’t need to set anything.
- **Windows**: The console isn’t always UTF-8. If you’re piping or using non-UTF-8 files, set encodings explicitly using
  the CLI flags below.

> 💡 Tip for Windows users:  
> If you have enabled “ **Beta: Use Unicode UTF-8 for worldwide language support** ” in _Control Panel → Region →
> Administrative → Language for non-Unicode programs → Change system locale_,
> your console already uses UTF-8 — no need to specify `--con-enc UTF-8`.
> You can safely display emoji, Chinese, and other Unicode characters without needing to run `chcp 65001` or modify code
> pages manually.

### CLI flags (recommended)

- `--in-enc <name>`: Input charset. Defaults to auto for files and UTF-8 for piped stdin.
- `-q`, `--quiet`: Suppress detection and completion messages.
- `--out-enc <name>`  : Charset for writing output files (default: UTF-8)
- `--con-enc <name>`  : Charset for *console* stdin/stdout on Windows (default: UTF-8)

> The charset `<name>` is any value accepted by Java’s `Charset.forName(...)`.  
> Names are **case-insensitive** and aliases are supported.

---

### 🧪 Example (Windows console behavior)

#### 🔹 Without “Beta: Unicode UTF-8” enabled

```bash
C:\> openccjava --text "你好，世界 🌏✨"
Output: 你好，世界 ??   ← (emoji not displayed correctly)
```

#### 🔹 With “Beta: Unicode UTF-8” enabled

```bash
C:\> openccjava --text "你好，世界 🌏✨"
Output: 你好，世界 🌏✨
```

✅ Characters and emoji display properly — no need for extra `--con-enc` flags or chcp commands.

---

#### Common charsets (quick list)

- **Unicode**: `UTF-8`, `UTF-16`, `UTF-16LE`, `UTF-16BE`
- **Chinese (Traditional/Simplified)**: `Big5`, `Big5-HKSCS`, `GBK`, `GB18030`, `GB2312`
- **Japanese**: `Shift_JIS`, `windows-31j` (aka MS932), `EUC-JP`, `ISO-2022-JP`
- **Korean**: `EUC-KR`, `MS949` (aka `x-windows-949`)
- **SE Asia**: `TIS-620` (Thai), `windows-1258` (Vietnamese)
- **Cyrillic**: `windows-1251`, `KOI8-R`, `KOI8-U`, `ISO-8859-5`
- **Western Europe**: `ISO-8859-1`, `windows-1252`, `ISO-8859-15`
- **Others (selected)**: `ISO-8859-2/3/4/7/8/9/13/16`, `windows-1250/1253/1254/1255/1256/1257`

> Tip: `GB2312` is commonly an alias handled via `EUC-CN`/`GBK` on modern JDKs. Prefer `GBK` or `GB18030`.

### Examples

```bash
# Linux/macOS (files)
openccjavacli convert -c t2s -i in_big5.txt --in-enc Big5 -o out_utf8.txt --out-enc UTF-8

# Windows (pipe Big5 into the tool, keep console in GBK)
Get-Content .\in_big5.txt -Encoding Big5 | openccjavacli.bat convert -c t2s -p --con-enc GBK

# Force UTF-8 console on Windows (PowerShell 7+)
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
openccjavacli.bat convert -c s2t -p --con-enc UTF-8
```

---

### ⚡ Benchmark (`s2t`, sliced input, `openccjava v1.6.0`)

Environment: GitHub Actions Linux runner, Java 17 (`Temurin 17.0.21`), `AMD EPYC 9V74`, `4 vCPUs`, `15 GiB RAM`  
Sample: `bench/sample.txt`  
Sample size: `1,108,590 chars`  
Warmup: `20 rounds on 10,000 chars`  
Each case: **20 runs (1 conversion per run)**

| Input size (chars)    | Runs | Total chars processed | Time min (ms) | Time avg (ms) | Time max (ms) | Throughput min (M chars/sec) | Throughput avg (M chars/sec) | Throughput max (M chars/sec) |
|-----------------------|-----:|----------------------:|--------------:|--------------:|--------------:|-----------------------------:|-----------------------------:|-----------------------------:|
| 100                   |   20 |                 2,000 |        0.1452 |        0.1819 |        0.2457 |                       0.4069 |                       0.5585 |                       0.6885 |
| 1,000                 |   20 |                20,000 |        0.2334 |        0.7448 |        2.0083 |                       0.4979 |                       2.0615 |                       4.2850 |
| 10,000                |   20 |               200,000 |        0.7611 |        1.0640 |        1.9035 |                       5.2534 |                       9.8898 |                      13.1392 |
| 100,000               |   20 |             2,000,000 |        5.6748 |       10.0609 |       39.9083 |                       2.5057 |                      13.7990 |                      17.6217 |
| 1,000,000             |   20 |            20,000,000 |       70.4148 |       79.5108 |       92.2444 |                      10.8408 |                      12.6362 |                      14.2016 |
| 1,000,000 (cache-hot) |   20 |            20,000,000 |       63.7554 |       74.5660 |       87.3875 |                      11.4433 |                      13.4826 |                      15.6849 |

### Benchmark summary (`s2t`)

| Input size            | Avg time (ms) | Avg throughput (M chars/sec) | Notes                                      |
|-----------------------|--------------:|-----------------------------:|--------------------------------------------|
| 100                   |         0.182 |                        0.558 | Dominated by fixed call/JVM overhead       |
| 1,000                 |         0.745 |                        2.062 | Significant run-to-run variance            |
| 10,000                |         1.064 |                        9.890 | Transitioning toward bulk throughput       |
| 100,000               |        10.061 |                       13.799 | Occasional slow runs increase average time |
| 1,000,000             |        79.511 |                       12.636 | Stable large-input throughput              |
| 1,000,000 (cache-hot) |        74.566 |                       13.483 | Modest improvement after cache priming     |

* The benchmark measures single-pass `s2t` conversion latency across different sliced input sizes using 20 runs per
  case.
* Small inputs are strongly affected by fixed JVM, call, JIT, and timing overhead, so they are not representative of
  bulk conversion throughput.
* Large-input throughput is approximately **12.6–13.5 M chars/sec** on this GitHub Actions runner.
* At 1 million characters, average conversion time is approximately **79.51 ms**, with average throughput of **12.64 M
  chars/sec**.
* The 1-million-character runs are reasonably stable, ranging from approximately **70–92 ms** in the normal case.
* Explicit cache priming provides a modest improvement in this run: **74.57 ms / 13.48 M chars/sec** cache-hot versus
  **79.51 ms / 12.64 M chars/sec** normally. The difference is approximately **6.2% in average latency**, although
  shared CI runner variability may contribute to the observed result.
* Overall, the benchmark demonstrates consistent large-input conversion performance, with approximately **75–80 ms**
  required to convert 1 million characters under the measured conditions.

---

## 📚 Documentation

This project supports parallel processing for high-performance batch conversion.

👉 Read more: [🚀 Parallel Data Processing Notes](NOTES.md)

---

## Projects That Use `openccjava`

[OpenccJavaFX](https://github.com/laisuk/OpenccJavaFX) - A Chinese text conversion application built with JavaFX
that uses the `OpenccJava` library to provide simplified and traditional Chinese conversion.

![OpenccJavaFX Screenshot](https://raw.githubusercontent.com/laisuk/OpenccJavaFX/master/assets/image01.png)

---

## License

- MIT License.
- © Laisuk.
- See [LICENSE](./LICENSE) for details.
- See [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) for bundled `OpenCC` lexicons (Apache License 2.0).
