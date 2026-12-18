package signals.io;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OutputFileTest {
    @TempDir Path directory;

    @Test void cancelBeforeEncodingPreservesAllParts() throws IOException {
        var old = Files.writeString(directory.resolve("real.txt"), "before");
        var next = directory.resolve("imaginary.txt");
        var outputs = List.of(new OutputFile(old.toFile(), temp -> fail("canceled")),
                              new OutputFile(next.toFile(), temp -> fail("canceled")));
        assertFalse(OutputFile.saveAll(outputs, existing -> {
            assertEquals(List.of(old.toFile()), existing);
            return false;
        }));
        assertEquals("before", Files.readString(old));
        assertFalse(Files.exists(next));
        assertOnlyFile(old);
    }

    @Test void encoderFailureAfterPartialWritesPreservesOldFileAndAllowsRetry() throws IOException {
        var old = Files.writeString(directory.resolve("real.txt"), "before");
        var next = directory.resolve("imaginary.txt");
        var first = new OutputFile(old.toFile(), temp -> Files.writeString(temp.toPath(), "after"));
        var second = new OutputFile(next.toFile(), temp -> {
            Files.writeString(temp.toPath(), "partial");
            throw new IOException("disk full");
        });
        IOException failure = assertThrows(IOException.class, () ->
            OutputFile.saveAll(List.of(first, second), existing -> true));
        assertEquals("disk full", failure.getMessage());
        assertEquals("before", Files.readString(old));
        assertOnlyFile(old);
        first.save();
        assertEquals("after", Files.readString(old));
        assertOnlyFile(old);
    }

    @Test void workerMemoryFailureAfterStagingDoesNotReplaceTheOriginal() throws IOException {
        var old = Files.writeString(directory.resolve("real.txt"), "before");
        var next = directory.resolve("imaginary.txt");
        var first = new OutputFile(old.toFile(), temp -> Files.writeString(temp.toPath(), "new"));
        var second = new OutputFile(next.toFile(), temp -> {
            Files.writeString(temp.toPath(), "partial");
            throw new OutOfMemoryError("simulated image encoding");
        });
        var failure = assertThrows(OutOfMemoryError.class, () ->
            OutputFile.saveAll(List.of(first,second), existing -> true));
        assertEquals("before",Files.readString(old));
        assertOnlyFile(old);
        var wrapped = new java.util.concurrent.CompletionException(failure);
        String advice = FileFailure.writing(wrapped, "wrong folder");
        assertTrue(advice.contains("memory") && advice.contains("try again"));
        assertFalse(advice.contains("folder"));
        assertEquals("wrong folder",FileFailure.writing(new IOException("disk"),"wrong folder"));
        first.save();
        assertEquals("new",Files.readString(old));
    }

    @Test void lateFilesAndChangesAreNotOverwritten() throws IOException {
        var path = directory.resolve("result.txt");
        var output = new OutputFile(path.toFile(), temp -> {
            Files.writeString(temp.toPath(), "export");
            Files.writeString(path, Files.exists(path) ? "newer contents" : "late");
        });
        assertThrows(IOException.class, output::save);
        assertEquals("late", Files.readString(path));
        assertThrows(IOException.class, output::save);
        assertEquals("newer contents", Files.readString(path));
        assertOnlyFile(path);
    }

    @Test void rejectsEmptySelectionDirectoriesAndDuplicateFilenames() throws IOException {
        assertThrows(IOException.class, () -> OutputFile.saveAll(List.of(), existing -> true));
        var folder = new OutputFile(directory.toFile(), temp -> fail("folder"));
        assertThrows(IOException.class, folder::save);
        var path = new OutputFile(directory.resolve("same.txt").toFile(), temp -> fail("duplicate"));
        assertThrows(IOException.class, () -> OutputFile.saveAll(List.of(path, path), existing -> true));
    }


    @Test void checkAllDestinationsAgainBeforeReplacingTheFirstPart() throws IOException {
        var old = Files.writeString(directory.resolve("real.txt"), "original");
        var next = directory.resolve("imaginary.txt");
        var first = new OutputFile(old.toFile(), temp -> Files.writeString(temp.toPath(), "replacement"));
        var second = new OutputFile(next.toFile(), temp -> {
            Files.writeString(temp.toPath(), "replacement");
            Files.writeString(next, "user change");
        });
        assertThrows(IOException.class, () -> OutputFile.saveAll(List.of(first, second), existing -> true));
        assertEquals("user change", Files.readString(next));
        assertEquals("original", Files.readString(old));
    }

    private void assertOnlyFile(Path expected) throws IOException {
        try (var files = Files.list(directory)) {
            assertEquals(List.of(expected), files.toList());
        }
    }
}
