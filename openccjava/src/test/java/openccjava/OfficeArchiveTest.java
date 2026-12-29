package openccjava;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import static org.junit.jupiter.api.Assertions.*;

class OfficeArchiveTest {
    @TempDir Path dir;

    @Test
    void sameFile() throws IOException {
        Path source = Files.write(dir.resolve("source"), new byte[]{1});
        assertThrows(IllegalArgumentException.class, () -> OfficeHelper.zip(source, dir.resolve("./source")));
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(source));
    }

    @Test
    void insideDirectory() throws IOException {
        Files.write(dir.resolve("source"), new byte[]{1});
        Path output = dir.resolve("out.zip");
        Files.write(output, new byte[]{42});
        OfficeHelper.zip(dir.resolve("."), output);
        try (ZipFile zip = new ZipFile(output.toFile())) {
            assertEquals(1, zip.size());
        }
    }

    private static byte[] archive(String name, boolean stored) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.setComment("comment");
            ZipEntry entry = new ZipEntry(name);
            byte[] data = "before".getBytes("UTF-8");
            if (stored) {
                CRC32 crc = new CRC32();
                crc.update(data);
                entry.setMethod(ZipEntry.STORED);
                entry.setSize(data.length);
                entry.setCrc(crc.getValue());
            }
            zip.putNextEntry(entry);
            zip.write(data);
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("empty"));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private void invalid(byte[] bytes) throws IOException {
        Path path = Files.write(dir.resolve("candidate"), bytes);
        assertThrows(IOException.class, () -> OfficeHelper.validateZipFile(path));
        assertThrows(IOException.class, () -> OfficeHelper.validateZipBytes(bytes));
    }

    @Test
    void hardLinkAlias() throws IOException {
        Path source = Files.write(dir.resolve("file"), new byte[]{42});
        Path target = dir.resolve("link");
        try {
            Files.createLink(target, source);
        } catch (IOException | UnsupportedOperationException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false, unsupported.toString());
        }
        assertThrows(IllegalArgumentException.class, () -> OfficeHelper.zip(source, target));
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(source));
    }

    @Test
    void zip64EntryCount() throws IOException {
        Path path = dir.resolve("many.zip");
        try (ZipOutputStream zip = new ZipOutputStream(new java.io.BufferedOutputStream(
                Files.newOutputStream(path)))) {
            for (int i = 0; i < 65536; i++) {
                ZipEntry empty = new ZipEntry(Integer.toString(i));
                empty.setMethod(ZipEntry.STORED);
                empty.setSize(0);
                empty.setCrc(0);
                zip.putNextEntry(empty);
                zip.closeEntry();
            }
        }
        OfficeHelper.validateZipBytes(Files.readAllBytes(path));
        OfficeHelper.validateZipFile(path);
    }

    @Test
    void integrity() throws IOException {
        for (boolean stored : new boolean[]{false, true}) {
            byte[] bytes = archive("a", stored);
            OfficeHelper.validateZipBytes(bytes);
            OfficeHelper.validateZipFile(Files.write(dir.resolve("valid"), bytes));
            int central = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    .getInt(bytes.length - 29 + 16);
            invalid(Arrays.copyOf(bytes, central));
            invalid(Arrays.copyOf(bytes, bytes.length - 1));
            invalid(Arrays.copyOf(bytes, bytes.length - 29));
            for (int position : new int[]{31, central + 16, central + 24, central + 20}) {
                byte[] corrupt = bytes.clone();
                corrupt[position] ^= 1;
                invalid(corrupt);
            }
        }
    }

    @Test
    void failedValidationPreventsPublication() throws IOException {
        Path output = Files.write(dir.resolve("existing"), new byte[]{42});
        try (OfficeHelper.TemporaryArchive candidate = new OfficeHelper.TemporaryArchive(output)) {
            Files.write(candidate.path, new byte[]{1});
            assertThrows(IOException.class, () -> candidate.publish(output));
        }
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(output));
    }

    @Test
    void formats() throws IOException {
        String[] formats = {"docx", "xlsx", "pptx", "odt", "ods", "odp", "epub"};
        String[] names = {"word/document.xml", "xl/sharedStrings.xml", "ppt/slides/slide1.xml",
                "content.xml", "content.xml", "content.xml", "chapter.xhtml"};
        Path file = dir.resolve("input");
        for (int i = 0; i < formats.length; i++) {
            byte[] input = archive(names[i], false);
            if (i == 6) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
                    zip.putNextEntry(new ZipEntry(names[i]));
                    zip.write("before".getBytes("UTF-8"));
                    zip.putNextEntry(new ZipEntry("mimetype"));
                    zip.write("application/epub+zip".getBytes("UTF-8"));
                }
                input = bytes.toByteArray();
            }
            Files.write(file, input);
            OfficeHelper.FileResult result = OfficeHelper.convert(file.toFile(), file.toFile(),
                    formats[i], text -> "after", true);
            assertTrue(result.success, result.message);
            OfficeHelper.MemoryResult memory = OfficeHelper.convert(input, formats[i], text -> "after", true);
            assertTrue(memory.success, memory.message);
            for (byte[] output : new byte[][]{memory.data, Files.readAllBytes(file)}) {
                try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(output))) {
                    if (i == 6) {
                        ZipEntry mime = zip.getNextEntry();
                        assertEquals("mimetype", mime.getName());
                        assertEquals(ZipEntry.STORED, mime.getMethod());
                    }
                    assertEquals(names[i], zip.getNextEntry().getName());
                    byte[] content = new byte[5];
                    new DataInputStream(zip).readFully(content);
                    assertEquals("after", new String(content, "UTF-8"));
                }
            }
        }
    }

    @Test
    void preservation() throws IOException {
        Path input = Files.write(dir.resolve("doc"), archive("word/document.xml", false));
        Path output = dir.resolve("out");
        for (boolean exists : new boolean[]{false, true}) {
            if (exists) Files.write(output, new byte[]{42});
            assertFalse(OfficeHelper.convert(input.toFile(), output.toFile(), "docx",
                    text -> { throw new IllegalStateException("processing"); }, true).success);
            assertThrows(IllegalArgumentException.class, () -> OfficeHelper.zip(dir.resolve("absent"), output));
            IOException failure = assertThrows(IOException.class, () -> {
                try (OfficeHelper.TemporaryArchive candidate = new OfficeHelper.TemporaryArchive(output)) {
                    candidate.write(zip -> {
                        zip.putNextEntry(new ZipEntry("partial"));
                        throw new IOException("input failed");
                    });
                    candidate.publish(output);
                }
            });
            assertEquals("input failed", failure.getMessage());
            assertEquals(exists, Files.exists(output));
            if (exists) assertArrayEquals(new byte[]{42}, Files.readAllBytes(output));
            try (java.util.stream.Stream<Path> paths = Files.list(dir)) {
                assertEquals(exists ? 2 : 1, paths.count());
            }
        }
    }

    @Test
    void deletionFailureIsSuppressed() throws IOException {
        OfficeHelper.TemporaryArchive temp = new OfficeHelper.TemporaryArchive(dir.resolve("out"));
        IOException failure = assertThrows(IOException.class, () -> {
            try (OfficeHelper.TemporaryArchive candidate = temp) {
                Files.delete(candidate.path);
                Files.createDirectory(candidate.path);
                Files.createFile(candidate.path.resolve("child"));
                throw new IOException("primary");
            }
        });
        assertEquals("primary", failure.getMessage());
        assertEquals(1, failure.getSuppressed().length);
    }

    private static class Probe extends OfficeHelper.ArchiveOutput {
        int finishes;
        int entries;
        Probe(OutputStream out) { super(out); }
        @Override public void finish() throws IOException {
            finishes++;
            super.finish();
        }
        @Override public void closeEntry() throws IOException {
            entries++;
            super.closeEntry();
        }
    }

    private static class Sink extends OutputStream {
        int writes;
        int failedWrites;
        int closes;
        boolean failWrite;
        boolean failClose;
        @Override public void write(byte[] bytes, int offset, int length) throws IOException {
            write(0);
        }
        @Override public void write(int b) throws IOException {
            writes++;
            if (failWrite) {
                failedWrites++;
                throw new IOException("write");
            }
        }
        @Override public void close() throws IOException {
            closes++;
            if (failClose) throw new IOException("close");
        }
    }

    @Test
    void stageFailures() throws IOException {
        for (String stage : Arrays.asList("header", "data", "entry", "directory", "success")) {
            Sink sink = new Sink();
            Probe probe = new Probe(sink);
            try (Probe resource = probe) {
                OfficeHelper.ArchiveWriter writer = zip -> {
                    sink.failWrite = stage.equals("header");
                    zip.putNextEntry(new ZipEntry("file"));
                    sink.failWrite = stage.equals("data");
                    byte[] random = new byte[65536];
                    new Random(123).nextBytes(random);
                    zip.write(random);
                    sink.failWrite = stage.equals("entry");
                    zip.closeEntry();
                    sink.failWrite = stage.equals("directory");
                    return 1;
                };
                if (stage.equals("success")) {
                    assertEquals(1, OfficeHelper.complete(resource, writer));
                } else {
                    assertThrows(IOException.class, () -> OfficeHelper.complete(resource, writer));
                }
            }
            assertEquals(stage.equals("success") ? 0 : 1, sink.failedWrites);
            assertEquals(stage.equals("directory") || stage.equals("success") ? 1 : 0, probe.finishes, stage);
            assertEquals(stage.equals("header") || stage.equals("data") ? 0 : 1, probe.entries, stage);
        }
    }

    @Test
    void inputFailureWithCloseFailure() {
        Sink sink = new Sink();
        sink.failClose = true;
        IOException failure = assertThrows(IOException.class, () -> OfficeHelper.writeZip(sink, zip -> {
            zip.putNextEntry(new ZipEntry("file"));
            throw new IOException("read");
        }));
        assertEquals("read", failure.getMessage());
        assertEquals("close", failure.getSuppressed()[0].getMessage());
        assertEquals(0, sink.writes);
        assertEquals(1, sink.closes);
    }

    @Test
    void bufferAndClose() {
        for (boolean failWrite : new boolean[]{true, false}) {
            Sink sink = new Sink();
            sink.failWrite = failWrite;
            sink.failClose = true;
            IOException ex = assertThrows(IOException.class, () -> OfficeHelper.writeZip(sink, zip -> 0));
            assertEquals(failWrite ? "write" : "close", ex.getMessage());
            assertEquals(failWrite ? 1 : 0, ex.getSuppressed().length);
            assertEquals(1, sink.writes);
            assertEquals(1, sink.closes);
        }
    }

    @Test
    void converterAborts() throws IOException {
        byte[] input = archive("word/document.xml", false);
        Probe probe = new Probe(new ByteArrayOutputStream());
        try (Probe zip = probe;
             ZipInputStream source = new ZipInputStream(new ByteArrayInputStream(input))) {
            assertThrows(IllegalStateException.class, () -> OfficeHelper.complete(zip, output ->
                    OfficeHelper.convertArchive(source, output, "docx", text -> {
                        throw new IllegalStateException("processing");
                    }, true, false)));
        }
        assertEquals(0, probe.finishes);
        assertEquals(0, probe.entries);
    }
}
