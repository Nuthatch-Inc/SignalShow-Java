package signals.io;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Stage all selected parts before replacing any existing file. Each replacement is atomic. */
public record OutputFile(File target, Writer writer) {
	@FunctionalInterface
	public interface Writer {
		void write(File temporary) throws IOException;
	}

	/** A caller that has already chosen the destination may replace it. */
	public void save() throws IOException {
		saveAll(List.of(this), existing -> true);
	}

	/** Returns false if the user declines replacement. No output has been written then. */
	public static boolean saveAll(List<OutputFile> outputs, Predicate<List<File>> confirm) throws IOException {
		if (outputs.isEmpty()) throw new IOException("Select at least one part to export.");
		var targets = new HashSet<Path>();
		var existing = new LinkedHashMap<File, BasicFileAttributes>();
		for (OutputFile output : outputs) {
			Path path = output.target.toPath().toAbsolutePath();
			if (!targets.add(path.normalize())) throw new IOException("Duplicate filename: " + path);
			if (path.getParent() == null || !Files.isDirectory(path.getParent())) {
				throw new IOException("Choose an existing folder for " + path);
			}
			if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
				if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || !Files.isWritable(path)) {
					throw new IOException("Choose a different filename. Cannot replace " + path);
				}
				existing.put(path.toFile(), attributes(path));
			}
		}
		if (!existing.isEmpty() && !confirm.test(List.copyOf(existing.keySet()))) return false;

		var staged = new ArrayList<Path>();
		int saved = 0;
		try {
			for (OutputFile output : outputs) {
				Path folder = output.target.toPath().toAbsolutePath().getParent();
				Path temp = Files.createTempFile(folder, ".signalshow-", ".tmp");
				staged.add(temp);
				output.writer.write(temp.toFile());
			}
			// A later destination may have changed while encoding an earlier part.
			// Check the whole group before committing the first file.
			for (OutputFile output : outputs) {
				File target = output.target.getAbsoluteFile();
				verifyUnchanged(target.toPath(), existing.get(target));
			}
			for (int i = 0; i < outputs.size(); i++) {
				Path target = outputs.get(i).target.toPath().toAbsolutePath();
				var original = existing.get(target.toFile());
				if (original != null) {
					if (outputs.size() > 1) verifyUnchanged(target, original);
					try {
						Files.move(staged.get(i), target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
					} catch (AtomicMoveNotSupportedException e) {
						throw new IOException("This folder cannot safely replace " + target + ". Choose a new filename.", e);
					}
				} else {
					// A file may have appeared since confirmation. Never silently replace it.
					Files.move(staged.get(i), target);
				}
				saved++;
			}
			return true;
		} catch (IOException e) {
			if (saved == 0) throw e;
			throw new IOException("Saved " + saved + " of " + outputs.size() + " files. " + e.getMessage(), e);
		} finally {
			for (int i = saved; i < staged.size(); i++) Files.deleteIfExists(staged.get(i));
		}
	}

	private static void verifyUnchanged(Path path, BasicFileAttributes original) throws IOException {
		if (original == null) {
			if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(path.toString());
			return;
		}
		var current = attributes(path);
		if (!current.isRegularFile() || original.size() != current.size()
				|| !Objects.equals(original.fileKey(), current.fileKey())
				|| !original.lastModifiedTime().equals(current.lastModifiedTime())) {
			throw new IOException("The file changed during export. Check it before trying again: " + path);
		}
	}

	private static BasicFileAttributes attributes(Path path) throws IOException {
		return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
	}
}
