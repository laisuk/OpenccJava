package openccjava;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Converts text-bearing content inside Office, OpenDocument, and EPUB packages.
 *
 * <p>The package layer is independent of any particular text-conversion engine.
 * Callers may provide an {@link TextConverter} that performs any
 * {@code String -> String} transformation. Convenience overloads accepting an
 * {@link OpenCC} instance are retained and adapt OpenCC conversion to the same
 * generic package-processing core.</p>
 *
 * <p>This class owns package mechanics only: ZIP streaming and reconstruction,
 * format-specific entry selection, XLSX inline-string handling, optional font
 * preservation, EPUB {@code mimetype} rules, ZIP-entry safety checks, completed
 * archive validation, and staged file publication.</p>
 *
 * <p>With font protection enabled, custom converters must retain each opaque
 * font marker exactly once in its original order and location. Missing,
 * duplicated or reordered markers cause conversion to fail.</p>
 *
 * <p>Supported formats:</p>
 * <ul>
 *   <li>Microsoft Office Open XML: {@code docx}, {@code xlsx}, {@code pptx}</li>
 *   <li>OpenDocument: {@code odt}, {@code ods}, {@code odp}</li>
 *   <li>EPUB: {@code epub}</li>
 * </ul>
 *
 * <p>The implementation is compatible with Java 8.</p>
 */
public class OfficeHelper {

    /**
     * Supported logical Office/EPUB format names.
     */
    public static final List<String> OFFICE_FORMATS = Collections.unmodifiableList(
            Arrays.asList("docx", "xlsx", "pptx", "odt", "ods", "odp", "epub")
    );



    /**
     * Matches an XLSX inline-string cell:
     * {@code <c ... t="inlineStr" ...>...</c>}.
     */
    private static final Pattern XLSX_INLINE_STRING_CELL_PATTERN = Pattern.compile(
            "<c\\b(?=[^>]*\\bt=(?:\"inlineStr\"|'inlineStr'))[^>]*>.*?</c>",
            Pattern.DOTALL
    );

    /**
     * Matches {@code <t>} text nodes inside XLSX inline-string cells.
     */
    private static final Pattern XLSX_TEXT_NODE_PATTERN = Pattern.compile(
            "(<t\\b[^>]*>)(.*?)(</t>)",
            Pattern.DOTALL
    );

    /**
     * Font declarations temporarily protected when {@code keepFont} is enabled.
     */
    private static final Map<String, Pattern> FONT_PATTERNS;

    static {
        Map<String, Pattern> map = new HashMap<>();

        map.put("docx", Pattern.compile("(w:(?:eastAsia|ascii|hAnsi|cs)=\")(.*?)(\")"));
        map.put("xlsx", Pattern.compile("(val=\")(.*?)(\")"));
        map.put("pptx", Pattern.compile("(typeface=\")(.*?)(\")"));

        Pattern odPattern = Pattern.compile(
                "((?:style:font-name(?:-asian|-complex)?|svg:font-family|style:name)=[\"'])([^\"']+)([\"'])"
        );
        map.put("odt", odPattern);
        map.put("ods", odPattern);
        map.put("odp", odPattern);

        map.put("epub", Pattern.compile("(font-family\\s*:\\s*)([^;\"']+)([;\"'])?"));

        FONT_PATTERNS = Collections.unmodifiableMap(map);
    }

    /**
     * Base type for Office/EPUB conversion results.
     */
    public abstract static class Result {

        /**
         * {@code true} when conversion completed successfully.
         */
        public final boolean success;

        /**
         * Human-readable result or failure message. Never {@code null}.
         */
        public final String message;

        /**
         * Creates a conversion result.
         *
         * @param success whether conversion succeeded
         * @param message result message; must not be {@code null}
         * @throws NullPointerException if {@code message} is {@code null}
         */
        protected Result(boolean success, String message) {
            this.success = success;
            this.message = Objects.requireNonNull(message, "message must not be null");
        }
    }

    /**
     * Result of a file-to-file conversion.
     */
    public static final class FileResult extends Result {

        /**
         * Creates a file conversion result.
         *
         * @param success whether conversion succeeded
         * @param message result message; must not be {@code null}
         */
        public FileResult(boolean success, String message) {
            super(success, message);
        }
    }

    /**
     * Result of an in-memory conversion.
     */
    public static final class MemoryResult extends Result {

        /**
         * Converted package bytes, or {@code null} when conversion failed.
         *
         * <p>The constructor defensively copies the supplied array. This public
         * array itself remains mutable; callers needing an independent snapshot
         * should clone it before sharing or modifying it.</p>
         */
        public final byte[] data;

        /**
         * Creates an in-memory conversion result.
         *
         * @param success whether conversion succeeded
         * @param message result message; must not be {@code null}
         * @param data    converted package bytes, or {@code null}
         */
        public MemoryResult(boolean success, String message, byte[] data) {
            super(success, message);
            this.data = data == null ? null : data.clone();
        }
    }

    /**
     * Constructs an {@code OfficeHelper}.
     *
     * <p>The class currently exposes only static operations; the public constructor
     * is retained for source and binary compatibility with existing callers.</p>
     */
    public OfficeHelper() {
        // Compatibility constructor.
    }

    /**
     * Converts an Office or EPUB package entirely in memory.
     *
     * <p>The source package is streamed from {@code inputBytes} into a rebuilt ZIP.
     * Unchanged entries are copied through the ZIP streams, while only selected
     * text-bearing XML/XHTML entries are materialized as UTF-8 strings and passed
     * to {@code textConverter}. No temporary filesystem package is created.</p>
     *
     * <p>For EPUB, {@code mimetype} is emitted first and stored without compression.
     * The rebuilt archive is validated before it is returned.</p>
     *
     * @param inputBytes    complete source package bytes
     * @param format        logical format name:
     *                      {@code docx/xlsx/pptx/odt/ods/odp/epub}
     * @param textConverter caller-supplied text transformation
     * @param keepFont      whether supported font declarations should be protected
     * @return conversion result containing rebuilt package bytes on success
     * @since 1.5.0
     */
    public static MemoryResult convert(
            byte[] inputBytes,
            String format,
            TextConverter textConverter,
            boolean keepFont
    ) {
        if (inputBytes == null || inputBytes.length == 0) {
            return new MemoryResult(false, "❌ Input bytes are empty.", null);
        }
        if (textConverter == null) {
            return new MemoryResult(false, "❌ Text converter must not be null.", null);
        }

        String normalizedFormat = normalizeFormat(format);
        if (normalizedFormat == null) {
            return new MemoryResult(false, "❌ Unsupported or invalid format: " + format, null);
        }

        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream(
                    Math.max(8192, inputBytes.length)
            );

            int convertedCount = writeZip(output, zos -> rebuild(
                    () -> new ByteArrayInputStream(inputBytes), zos,
                    normalizedFormat, textConverter, keepFont));

            if (convertedCount == 0) {
                return new MemoryResult(
                        false,
                        "⚠️ No valid XML fragments found in format: " + normalizedFormat,
                        null
                );
            }

            byte[] rebuilt = output.toByteArray();
            validateZipBytes(rebuilt);

            return new MemoryResult(
                    true,
                    successMessage(convertedCount, normalizedFormat),
                    rebuilt
            );
        } catch (Exception ex) {
            return new MemoryResult(
                    false,
                    "❌ Conversion failed: " + safeMessage(ex),
                    null
            );
        }
    }

    /**
     * Converts an Office or EPUB package entirely in memory using an initialized
     * {@link OpenCC} instance.
     *
     * <p>This convenience overload preserves the established API and adapts
     * {@link OpenCC} to the generic {@link TextConverter} core.</p>
     *
     * @param inputBytes  complete source package bytes
     * @param format      logical format name
     * @param converter   initialized OpenCC converter
     * @param punctuation whether punctuation conversion is enabled
     * @param keepFont    whether supported font declarations should be protected
     * @return conversion result containing rebuilt package bytes on success
     */
    public static MemoryResult convert(
            byte[] inputBytes,
            String format,
            OpenCC converter,
            boolean punctuation,
            boolean keepFont
    ) {
        if (converter == null) {
            return new MemoryResult(false, "❌ Converter must not be null.", null);
        }

        return convert(
                inputBytes,
                format,
                openCcTextConverter(converter, punctuation),
                keepFont
        );
    }

    /**
     * Converts an Office or EPUB package using a streaming file-to-file path.
     *
     * <p>The source package is not loaded into a single {@code byte[]}. Unchanged
     * entries stream from the source ZIP to a rebuilt package, while selected
     * text-bearing entries alone are buffered for conversion.</p>
     *
     * <p>The candidate package is written to a sibling temporary file, validated,
     * and only then published to {@code outputFile}. Existing output therefore
     * remains untouched if conversion or validation fails. If atomic moves are
     * unsupported, a failed replacement may leave the destination incomplete.</p>
     *
     * @param inputFile     source Office/EPUB package
     * @param outputFile    destination package
     * @param format        logical format name
     * @param textConverter caller-supplied text transformation
     * @param keepFont      whether supported font declarations should be protected
     * @return file conversion result
     * @since 1.5.0
     */
    public static FileResult convert(
            File inputFile,
            File outputFile,
            String format,
            TextConverter textConverter,
            boolean keepFont
    ) {
        if (inputFile == null || !inputFile.isFile()) {
            return new FileResult(
                    false,
                    "❌ Input file must exist and be a regular file."
            );
        }
        if (outputFile == null) {
            return new FileResult(false, "❌ Output file must not be null.");
        }
        if (textConverter == null) {
            return new FileResult(false, "❌ Text converter must not be null.");
        }

        String normalizedFormat = normalizeFormat(format);
        if (normalizedFormat == null) {
            return new FileResult(
                    false,
                    "❌ Unsupported or invalid format: " + format
            );
        }

        Path outputPath = outputFile.toPath().toAbsolutePath();
        try (TemporaryArchive candidate = new TemporaryArchive(outputPath)) {
            int convertedCount = candidate.write(zos -> rebuild(
                    () -> Files.newInputStream(inputFile.toPath()),
                            zos, normalizedFormat, textConverter, keepFont));

            if (convertedCount == 0) {
                return new FileResult(
                        false,
                        "⚠️ No valid XML fragments found in format: " + normalizedFormat
                );
            }

            candidate.publish(outputPath);

            return new FileResult(
                    true,
                    successMessage(convertedCount, normalizedFormat)
            );
        } catch (IOException ex) {
            return new FileResult(
                    false,
                    "❌ I/O error during conversion: " + safeMessage(ex)
            );
        } catch (Exception ex) {
            return new FileResult(
                    false,
                    "❌ Conversion failed: " + safeMessage(ex)
            );
        }
    }

    /**
     * Converts an Office or EPUB package using an initialized {@link OpenCC}
     * instance and the streaming file-to-file path.
     *
     * <p>This convenience overload adapts OpenCC conversion to the generic
     * {@link TextConverter} package-processing core.</p>
     *
     * @param inputFile   source Office/EPUB package
     * @param outputFile  destination package
     * @param format      logical format name
     * @param converter   initialized OpenCC converter
     * @param punctuation whether punctuation conversion is enabled
     * @param keepFont    whether supported font declarations should be protected
     * @return file conversion result
     */
    public static FileResult convert(
            File inputFile,
            File outputFile,
            String format,
            OpenCC converter,
            boolean punctuation,
            boolean keepFont
    ) {
        if (converter == null) {
            return new FileResult(false, "❌ Converter must not be null.");
        }

        return convert(
                inputFile,
                outputFile,
                format,
                openCcTextConverter(converter, punctuation),
                keepFont
        );
    }

    /**
     * Adapts an initialized {@link OpenCC} instance to the generic Office text
     * transformation contract.
     *
     * <p>OpenCC-specific conversion state and error handling remain outside the
     * package core.</p>
     */
    private static TextConverter openCcTextConverter(
            final OpenCC converter,
            final boolean punctuation
    ) {
        return text -> {
            String converted = converter.convert(text, punctuation);

            if (converted == null) {
                throw new IllegalStateException(
                        "native error: " + converter.getLastError()
                );
            }

            return converted;
        };
    }

    interface ArchiveWriter {
        int write(ZipOutputStream zip) throws IOException;
    }

    // ZipOutputStream.close() calls finish(), even after a processing failure.
    // Own the compressor and raw sink separately. Never close the buffer:
    // FilterOutputStream.close() would flush pending bytes a second time.
    static class ArchiveOutput extends ZipOutputStream {
        ArchiveOutput(OutputStream buffer) {
            super(buffer);
        }

        @Override public void close() {
            def.end();
        }
    }

    static int writeZip(OutputStream sink, ArchiveWriter writer) throws IOException {
        try (OutputStream raw = sink;
             ArchiveOutput zip = new ArchiveOutput(new BufferedOutputStream(raw))) {
            return complete(zip, writer);
        }
    }

    static int complete(ArchiveOutput zip, ArchiveWriter writer) throws IOException {
        int count = writer.write(zip);
        zip.finish();
        zip.flush();
        return count;
    }

    static final class TemporaryArchive implements AutoCloseable {
        final Path path;
        private boolean published;

        TemporaryArchive(Path destination) throws IOException {
            Path parent = destination.getParent();
            if (parent == null) throw new IOException("Invalid destination");
            Files.createDirectories(parent);
            path = Files.createTempFile(parent, ".office-", ".tmp");
        }

        int write(ArchiveWriter writer) throws IOException {
            return writeZip(Files.newOutputStream(path), writer);
        }

        void publish(Path destination) throws IOException {
            validateZipFile(path);
            publishTempFile(path, destination);
            published = true;
        }

        @Override public void close() throws IOException {
            if (!published) Files.deleteIfExists(path);
        }
    }

    private interface InputSource {
        InputStream open() throws IOException;
    }

    private static int rebuild(InputSource source, ZipOutputStream zip, String format,
                               TextConverter converter, boolean keepFont) throws IOException {
        boolean epub = "epub".equals(format);
        if (epub) {
            byte[] mime = findEntryBytes(source.open(), "mimetype");
            if (mime == null) throw new IOException("'mimetype' file is missing. EPUB requires this.");
            writeStoredEntry(zip, "mimetype", mime);
        }
        try (ZipInputStream input = new ZipInputStream(new BufferedInputStream(source.open()))) {
            return convertArchive(input, zip, format, converter, keepFont, epub);
        }
    }

    /**
     * Streams one ZIP package into another and converts selected entries.
     *
     * @param zis              source ZIP stream
     * @param zos              destination ZIP stream
     * @param format           normalized logical format
     * @param textConverter    text transformation
     * @param keepFont         whether supported font declarations should be protected
     * @param skipEpubMimetype whether a separately emitted EPUB {@code mimetype}
     *                         entry should be skipped
     * @return number of converted package entries
     * @throws IOException if ZIP reading or writing fails
     */
    static int convertArchive(
            ZipInputStream zis,
            ZipOutputStream zos,
            String format,
            TextConverter textConverter,
            boolean keepFont,
            boolean skipEpubMimetype
    ) throws IOException {
        int convertedCount = 0;
        ZipEntry sourceEntry;

        while ((sourceEntry = zis.getNextEntry()) != null) {
            String rawEntryName = sourceEntry.getName();
            String entryName = normalizeEntryName(rawEntryName);

            if (isUnsafeZipEntryName(entryName)) {
                throw new IOException("Unsafe ZIP entry path: " + rawEntryName);
            }

            if (skipEpubMimetype && "mimetype".equals(entryName)) {
                zis.closeEntry();
                continue;
            }

            if (sourceEntry.isDirectory()) {
                String directoryName = entryName.endsWith("/")
                        ? entryName
                        : entryName + "/";

                ZipEntry outputEntry = new ZipEntry(directoryName);
                copyEntryMetadata(sourceEntry, outputEntry);

                zos.putNextEntry(outputEntry);
                zos.closeEntry();
                zis.closeEntry();
                continue;
            }

            boolean target = isTargetEntry(format, entryName);

            ZipEntry outputEntry = new ZipEntry(entryName);
            copyEntryMetadata(sourceEntry, outputEntry);
            zos.putNextEntry(outputEntry);

            if (target) {
                byte[] bytes = readCurrentEntry(zis);
                String xml = new String(bytes, StandardCharsets.UTF_8);

                String converted = convertTextEntry(
                        format,
                        entryName,
                        xml,
                        textConverter,
                        keepFont
                );

                zos.write(converted.getBytes(StandardCharsets.UTF_8));
                convertedCount++;
            } else {
                copy(zis, zos);
            }

            zos.closeEntry();
            zis.closeEntry();
        }

        return convertedCount;
    }

    /**
     * Applies optional font protection and format-specific conversion to one
     * selected text-bearing package entry.
     */
    private static String convertTextEntry(
            String format,
            String entryName,
            String xml,
            TextConverter textConverter,
            boolean keepFont
    ) {
        List<String> fonts = new ArrayList<>();
        String prefix = null;

        Path relativePath = Paths.get(entryName);

        if (keepFont && shouldMaskFonts(format, relativePath)) {
            Pattern pattern = getFontPattern(format);

            if (pattern != null) {
                Matcher matcher = pattern.matcher(xml);
                StringBuffer masked = new StringBuffer();

                while (matcher.find()) {
                    if (prefix == null) {
                        do {
                            prefix = "__F_O_N_T_" + UUID.randomUUID() + "_";
                        } while (xml.contains(prefix));
                    }
                    String marker = prefix + fonts.size() + "__";
                    fonts.add(matcher.group(2));

                    String suffix = matcher.groupCount() >= 3
                            && matcher.group(3) != null
                            ? matcher.group(3)
                            : "";

                    matcher.appendReplacement(
                            masked,
                            Matcher.quoteReplacement(
                                    matcher.group(1) + marker + suffix
                            )
                    );
                }

                matcher.appendTail(masked);
                xml = masked.toString();
            }
        }

        String converted = convertXmlContent(
                format,
                relativePath,
                xml,
                textConverter
        );

        if (fonts.isEmpty()) return converted;

        StringBuilder restored = new StringBuilder(converted.length());
        int cursor = 0;
        for (int index = 0; index < fonts.size(); index++) {
            int start = converted.indexOf(prefix, cursor);
            String marker = prefix + index + "__";
            if (start < 0 || !converted.startsWith(marker, start)) {
                throw new IllegalStateException("Converter changed or reordered font markers");
            }
            restored.append(converted, cursor, start).append(fonts.get(index));
            cursor = start + marker.length();
        }
        if (converted.indexOf(prefix, cursor) >= 0) {
            throw new IllegalStateException("Converter duplicated font markers");
        }
        restored.append(converted, cursor, converted.length());
        return restored.toString();
    }

    /**
     * Returns whether a package entry contains text that should be converted.
     */
    private static boolean isTargetEntry(String format, String entryName) {
        switch (format) {
            case "docx":
                return "word/document.xml".equals(entryName);

            case "xlsx":
                return "xl/sharedStrings.xml".equals(entryName)
                        || isXlsxWorksheetEntry(entryName);

            case "pptx":
                return isPptxTargetEntry(entryName);

            case "odt":
            case "ods":
            case "odp":
                return "content.xml".equals(entryName);

            case "epub":
                return isEpubTextEntry(entryName);

            default:
                return false;
        }
    }

    /**
     * Returns whether an XLSX package path is a worksheet XML part.
     */
    private static boolean isXlsxWorksheetEntry(String entryName) {
        String lower = entryName.toLowerCase(Locale.ROOT);
        return lower.startsWith("xl/worksheets/")
                && lower.endsWith(".xml");
    }

    /**
     * Returns whether a PPTX XML part is intended for text conversion.
     *
     * <p>Matching is based on normalized package-relative paths rather than broad
     * filename substring tests. This prevents unrelated XML parts from being
     * converted accidentally.</p>
     */
    private static boolean isPptxTargetEntry(String entryName) {
        String lower = entryName.toLowerCase(Locale.ROOT);

        if (!lower.endsWith(".xml")) {
            return false;
        }

        return lower.startsWith("ppt/slides/")
                || lower.startsWith("ppt/notesslides/")
                || lower.startsWith("ppt/slidemasters/")
                || lower.startsWith("ppt/slidelayouts/")
                || lower.startsWith("ppt/comments/")
                || "ppt/commentauthors.xml".equals(lower);
    }

    /**
     * Returns whether an EPUB package path contains text-bearing content.
     */
    private static boolean isEpubTextEntry(String entryName) {
        String lower = entryName.toLowerCase(Locale.ROOT);

        return lower.endsWith(".xhtml")
                || lower.endsWith(".html")
                || lower.endsWith(".opf")
                || lower.endsWith(".ncx");
    }

    /**
     * Normalizes and validates a logical format name.
     *
     * @return normalized format name, or {@code null} when unsupported
     */
    private static String normalizeFormat(String format) {
        if (format == null) {
            return null;
        }

        String normalized = format.trim().toLowerCase(Locale.ROOT);
        return OFFICE_FORMATS.contains(normalized) ? normalized : null;
    }

    /**
     * Normalizes ZIP entry separators to forward slashes.
     */
    private static String normalizeEntryName(String name) {
        return name == null ? "" : name.replace('\\', '/');
    }

    /**
     * Returns whether a ZIP entry name is unsafe to reproduce.
     *
     * <p>Absolute paths, Windows drive-qualified paths, empty names, and any
     * {@code ..} path component are rejected. Although conversion does not extract
     * package entries to arbitrary filesystem paths, validating names avoids
     * propagating traversal-style entries into rebuilt archives.</p>
     */
    private static boolean isUnsafeZipEntryName(String entryName) {
        if (entryName == null || entryName.isEmpty()) {
            return true;
        }

        if (entryName.charAt(0) == '/' || entryName.charAt(0) == '\\') {
            return true;
        }

        if (entryName.length() >= 3
                && entryName.charAt(1) == ':'
                && (entryName.charAt(2) == '/'
                || entryName.charAt(2) == '\\')) {
            return true;
        }

        String normalized = entryName.replace('\\', '/');
        String[] parts = normalized.split("/");

        for (String part : parts) {
            if ("..".equals(part)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Copies ZIP metadata that does not constrain the rebuilt entry's compressed
     * size, uncompressed size, CRC, or compression method.
     */
    private static void copyEntryMetadata(ZipEntry source, ZipEntry target) {
        if (source.getTime() >= 0) {
            target.setTime(source.getTime());
        }

        if (source.getComment() != null) {
            target.setComment(source.getComment());
        }

        byte[] extra = source.getExtra();
        if (extra != null) {
            target.setExtra(extra);
        }
    }

    /**
     * Finds one ZIP entry and returns its bytes.
     *
     * <p>The supplied package stream is consumed and closed by this method.</p>
     */
    private static byte[] findEntryBytes(
            InputStream packageInput,
            String wantedName
    ) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(packageInput)) {
            ZipEntry entry;

            while ((entry = zis.getNextEntry()) != null) {
                String entryName = normalizeEntryName(entry.getName());

                if (!entry.isDirectory() && wantedName.equals(entryName)) {
                    return readCurrentEntry(zis);
                }

                zis.closeEntry();
            }
        }

        return null;
    }

    /**
     * Writes an uncompressed ZIP entry.
     *
     * <p>ZIP STORED entries require size and CRC values before the entry is
     * opened.</p>
     */
    private static void writeStoredEntry(
            ZipOutputStream zos,
            String entryName,
            byte[] data
    ) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(data, 0, data.length);

        ZipEntry entry = new ZipEntry(entryName);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(data.length);
        entry.setCompressedSize(data.length);
        entry.setCrc(crc.getValue());

        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }

    /**
     * Reads the current ZIP entry completely.
     */
    private static byte[] readCurrentEntry(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        copy(input, output);
        return output.toByteArray();
    }

    /**
     * Copies all bytes from {@code input} to {@code output}.
     */
    private static void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int read;

        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
    }

    // Check both local data (including descriptors) and the central directory.
    // ZipInputStream alone treats a missing directory as normal end of input.
    static void validateZipBytes(byte[] data) throws IOException {
        validateArchive(new ByteArrayInputStream(data), (offset, length) -> {
            check(offset >= 0 && offset <= data.length - length);
            return ByteBuffer.wrap(data, (int) offset, length).slice().order(ByteOrder.LITTLE_ENDIAN);
        }, data.length);
    }

    static void validateZipFile(Path path) throws IOException {
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            validateArchive(Files.newInputStream(path), (offset, length) -> {
                check(offset >= 0 && offset <= file.length() - length);
                byte[] bytes = new byte[length];
                file.seek(offset);
                file.readFully(bytes);
                return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            }, file.length());
        }
    }

    private interface Region {
        ByteBuffer read(long offset, int length) throws IOException;
    }

    private static void check(boolean valid) throws IOException {
        if (!valid) throw new IOException("Invalid ZIP structure, size or CRC");
    }

    private static long unsigned(ByteBuffer bytes, int offset) {
        return Integer.toUnsignedLong(bytes.getInt(offset));
    }

    private static void validateArchive(InputStream source, Region region, long length) throws IOException {
        Map<String, ZipEntry> entries = new HashMap<>();
        try (ZipInputStream input = new ZipInputStream(new BufferedInputStream(source))) {
            byte[] buffer = new byte[8192];
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                CRC32 crc = new CRC32();
                long size = 0;
                int n;
                while ((n = input.read(buffer)) != -1) {
                    crc.update(buffer, 0, n);
                    size += n;
                }
                check(size == entry.getSize() && crc.getValue() == entry.getCrc());
                check(entries.put(entry.getName(), entry) == null);
            }
        }

        validateDirectory(region, length, entries);
    }

    private static void validateDirectory(Region region, long length, Map<String, ZipEntry> entries)
            throws IOException {
        // EOCD is followed by at most 65535 bytes of archive comment.
        int span = (int) Math.min(length, 22 + 65535);
        ByteBuffer tail = region.read(length - span, span);
        int end = span - 22;
        while (end >= 0 && (tail.getInt(end) != 0x06054b50
                || end + 22 + Short.toUnsignedInt(tail.getShort(end + 20)) != span)) {
            end--;
        }
        check(end >= 0);
        long boundary = length - span + end;
        long count = Short.toUnsignedInt(tail.getShort(end + 10));
        long size = unsigned(tail, end + 12);
        long offset = unsigned(tail, end + 16);
        if (boundary >= 20 && (count == 65535 || size == 0xffffffffL || offset == 0xffffffffL)) {
            ByteBuffer locator = region.read(boundary - 20, 20);
            if (locator.getInt(0) == 0x07064b50) {
                long position = locator.getLong(8);
                ByteBuffer record = region.read(position, 56);
                check(record.getInt(0) == 0x06064b50 && record.getLong(4) == boundary - position - 32);
                count = record.getLong(32);
                size = record.getLong(40);
                offset = record.getLong(48);
                boundary = position;
            }
        }
        check(count == entries.size() && offset >= 0 && size == boundary - offset);
        while (!entries.isEmpty()) {
            ByteBuffer header = region.read(offset, 46);
            check(header.getInt(0) == 0x02014b50);
            int nameLength = Short.toUnsignedInt(header.getShort(28));
            int extraLength = Short.toUnsignedInt(header.getShort(30));
            byte[] name = new byte[nameLength];
            region.read(offset + 46, nameLength).get(name);
            ZipEntry entry = entries.remove(new String(name, StandardCharsets.UTF_8));
            check(entry != null && entry.getMethod() == header.getShort(10)
                    && entry.getCrc() == unsigned(header, 16));
            long original = unsigned(header, 24);
            long compressed = unsigned(header, 20);
            long local = unsigned(header, 42);
            if (original == 0xffffffffL || compressed == 0xffffffffL || local == 0xffffffffL) {
                ByteBuffer extra = zip64Values(region.read(offset + 46 + nameLength, extraLength));
                if (original == 0xffffffffL) original = nextSize(extra);
                if (compressed == 0xffffffffL) compressed = nextSize(extra);
                if (local == 0xffffffffL) local = nextSize(extra);
            }
            check(original == entry.getSize() && compressed == entry.getCompressedSize()
                    && local >= 0 && local < offset && region.read(local, 4).getInt(0) == 0x04034b50);
            offset += 46L + nameLength + extraLength + Short.toUnsignedInt(header.getShort(32));
        }
        check(offset == boundary);
    }

    // ZIP64 stores only fields whose ordinary central header values overflow,
    // in uncompressed size, compressed size, local offset order.
    private static ByteBuffer zip64Values(ByteBuffer extra) throws IOException {
        while (extra.remaining() >= 4) {
            int id = extra.getShort();
            int bytes = Short.toUnsignedInt(extra.getShort());
            check(bytes <= extra.remaining());
            if (id == 1) {
                extra.limit(extra.position() + bytes);
                return extra;
            }
            extra.position(extra.position() + bytes);
        }
        throw new IOException("Missing ZIP64 extended information");
    }

    private static long nextSize(ByteBuffer extra) throws IOException {
        check(extra.remaining() >= 8);
        return extra.getLong();
    }

    /**
     * Publishes a validated sibling temporary file to its final destination.
     *
     * <p>An atomic replacement is attempted first. Filesystems that do not support
     * {@link StandardCopyOption#ATOMIC_MOVE} fall back to a normal replacement.
     * A failed non-atomic move can leave either path incomplete.</p>
     */
    private static void publishTempFile(
            Path tempOutput,
            Path outputPath
    ) throws IOException {
        try {
            Files.move(
                    tempOutput,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (AtomicMoveNotSupportedException atomicMoveFailure) {
            Files.move(
                    tempOutput,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    /**
     * Builds the standard success message.
     */
    private static String successMessage(
            int convertedCount,
            String format
    ) {
        return "✅ Successfully converted "
                + convertedCount
                + " fragment(s) in "
                + format
                + " document.";
    }

    /**
     * Returns a useful exception message even when {@link Throwable#getMessage()}
     * is {@code null}.
     */
    private static String safeMessage(Throwable throwable) {
        String message = throwable.getMessage();
        return message != null ? message : throwable.getClass().getSimpleName();
    }

    /**
     * Creates a ZIP archive from a file or directory.
     *
     * <p>This public utility is retained for backward compatibility. Office/EPUB
     * conversion itself uses the dedicated streaming package pipeline above.
     * The destination must differ from the source. Destination and temporary
     * file aliases are omitted from directory walks. A validated sibling file
     * replaces the destination, with non-atomic fallback only when atomic moves
     * are unsupported. A failed non-atomic move can leave either path incomplete.</p>
     *
     * @param sourcePath  file or directory to archive
     * @param zipFilePath destination ZIP file
     * @throws IOException              if ZIP creation fails
     * @throws IllegalArgumentException if {@code sourcePath} is neither a regular
     *                                  file nor a directory, or aliases the destination
     */
    public static void zip(
            Path sourcePath,
            Path zipFilePath
    ) throws IOException {
        if (!Files.isRegularFile(sourcePath) && !Files.isDirectory(sourcePath)) {
            throw new IllegalArgumentException("Invalid archive source: " + sourcePath);
        }
        Path destination = zipFilePath.toAbsolutePath();
        if (sameFile(sourcePath, destination)) {
            throw new IllegalArgumentException("ZIP destination aliases source");
        }
        try (TemporaryArchive candidate = new TemporaryArchive(destination)) {
            candidate.write(zos -> {
                if (Files.isDirectory(sourcePath)) {
                    try (Stream<Path> paths = Files.walk(sourcePath)) {
                        Iterator<Path> files = paths.iterator();
                        while (files.hasNext()) {
                            Path file = files.next();
                            if (!Files.isDirectory(file) && !sameFile(file, candidate.path)
                                    && !sameFile(file, destination)) {
                                addFile(zos, file, sourcePath.relativize(file));
                            }
                        }
                    }
                } else {
                    addFile(zos, sourcePath, sourcePath.getFileName());
                }
                return 0;
            });
            candidate.publish(destination);
        }
    }

    private static boolean sameFile(Path file, Path other) throws IOException {
        return Files.exists(other) && Files.isSameFile(file, other);
    }

    private static void addFile(ZipOutputStream zip, Path file, Path name) throws IOException {
        zip.putNextEntry(new ZipEntry(name.toString().replace('\\', '/')));
        Files.copy(file, zip);
        zip.closeEntry();
    }

    /**
     * Returns whether font masking should be applied to a selected package part.
     *
     * <p>For XLSX, broad {@code val="..."} masking is restricted to
     * {@code xl/sharedStrings.xml}; worksheet XML contains many unrelated
     * structural {@code val} attributes.</p>
     */
    private static boolean shouldMaskFonts(
            String format,
            Path relativePath
    ) {
        if (!"xlsx".equals(format)) {
            return true;
        }

        String normalized = relativePath.toString().replace('\\', '/');
        return "xl/sharedStrings.xml".equalsIgnoreCase(normalized);
    }

    /**
     * Returns the format-specific font declaration pattern.
     */
    private static Pattern getFontPattern(String format) {
        return FONT_PATTERNS.get(format);
    }

    /**
     * Converts one selected XML/XHTML fragment.
     *
     * <p>XLSX worksheets are handled narrowly: only cells whose type is
     * {@code inlineStr} are rewritten, and within those cells only {@code <t>}
     * text nodes are passed to the text converter. Shared strings and other
     * supported package parts use whole-fragment conversion.</p>
     */
    private static String convertXmlContent(
            String format,
            Path relativePath,
            String xml,
            TextConverter textConverter
    ) {
        if ("xlsx".equals(format) && isWorksheetPath(relativePath)) {
            return convertXlsxInlineStrings(xml, textConverter);
        }

        return applyTextConverter(textConverter, xml);
    }

    /**
     * Applies the caller-supplied text transformation and enforces its non-null
     * return contract.
     *
     * @throws NullPointerException  if {@code textConverter} is {@code null}
     * @throws IllegalStateException if the converter returns {@code null}
     */
    private static String applyTextConverter(
            TextConverter textConverter,
            String text
    ) {
        Objects.requireNonNull(
                textConverter,
                "textConverter must not be null"
        );

        String converted = textConverter.convert(text);

        if (converted == null) {
            throw new IllegalStateException(
                    "Office text converter returned null."
            );
        }

        return converted;
    }

    /**
     * Returns whether the relative package path identifies an XLSX worksheet XML
     * part.
     */
    private static boolean isWorksheetPath(Path relativePath) {
        String normalized = relativePath.toString()
                .replace('\\', '/')
                .toLowerCase(Locale.ROOT);

        return normalized.startsWith("xl/worksheets/")
                && normalized.endsWith(".xml");
    }

    /**
     * Converts only inline-string cells in one XLSX worksheet XML document.
     */
    private static String convertXlsxInlineStrings(
            String xml,
            TextConverter textConverter
    ) {
        Matcher cellMatcher = XLSX_INLINE_STRING_CELL_PATTERN.matcher(xml);
        StringBuffer xmlOut = new StringBuffer();

        while (cellMatcher.find()) {
            String convertedCell = convertXlsxInlineStringCell(
                    cellMatcher.group(),
                    textConverter
            );

            cellMatcher.appendReplacement(
                    xmlOut,
                    Matcher.quoteReplacement(convertedCell)
            );
        }

        cellMatcher.appendTail(xmlOut);
        return xmlOut.toString();
    }

    /**
     * Converts only {@code <t>} nodes inside one XLSX inline-string cell.
     */
    private static String convertXlsxInlineStringCell(
            String cellXml,
            TextConverter textConverter
    ) {
        Matcher textMatcher = XLSX_TEXT_NODE_PATTERN.matcher(cellXml);
        StringBuffer cellOut = new StringBuffer();

        while (textMatcher.find()) {
            String convertedText = applyTextConverter(
                    textConverter,
                    textMatcher.group(2)
            );

            String replacement = textMatcher.group(1)
                    + convertedText
                    + textMatcher.group(3);

            textMatcher.appendReplacement(
                    cellOut,
                    Matcher.quoteReplacement(replacement)
            );
        }

        textMatcher.appendTail(cellOut);
        return cellOut.toString();
    }
}
