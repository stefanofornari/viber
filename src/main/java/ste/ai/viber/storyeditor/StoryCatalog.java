package ste.ai.viber.storyeditor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The user stories found under a knowledge base stories folder, i.e. the files
 * {@code <domain>/<US-ID>/<US-ID>.md}.
 */
public class StoryCatalog {

    private static final String HEADING = "## ";

    private final Path root;

    /** @param root the stories folder, e.g. {@code uzz/stories} */
    public StoryCatalog(final Path root) {
        this.root = root;
    }

    /** @return the stories folder */
    public Path root() {
        return root;
    }

    /** @return whether the stories folder exists */
    public boolean exists() {
        return Files.isDirectory(root);
    }

    /** @return the stories sorted by domain and code, empty if the folder does not exist */
    public List<StoryEntry> entries() {
        if (!exists()) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(this::isStoryFile).map(this::entry)
                .sorted(Comparator.comparing(StoryEntry::domain).thenComparing(StoryEntry::id))
                .toList();
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    /** @return the ids of the stories, without reading them */
    public Set<String> ids() {
        if (!exists()) {
            return Set.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(this::isStoryFile)
                .map(f -> f.getParent().getFileName().toString())
                .collect(Collectors.toSet());
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    /**
     * @return the id following the highest story number found in any {@code US-*} folder
     *         under the root, zero-padded to 6 digits
     */
    public String nextId() {
        if (!exists()) {
            return String.format("US-%06d", 1);
        }
        try (Stream<Path> folders = Files.walk(root)) {
            final long max = folders.filter(Files::isDirectory)
                .map(f -> f.getFileName().toString())
                .filter(n -> n.matches("US-\\d+"))
                .mapToLong(n -> Long.parseLong(n.substring(3))).max().orElse(0);
            return String.format("US-%06d", max + 1);
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    /** @return whether a {@code <id>} folder exists in any domain */
    public boolean contains(final String id) {
        if (!exists()) {
            return false;
        }
        try (Stream<Path> folders = Files.walk(root)) {
            return folders.anyMatch(f -> Files.isDirectory(f) && !f.equals(root)
                && f.getFileName().toString().equals(id));
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    private boolean isStoryFile(final Path file) {
        final Path folder = file.getParent();
        final String name = file.getFileName().toString();
        return Files.isRegularFile(file)
            && !folder.equals(root)
            && folder.getFileName().toString().startsWith("US-")
            && name.equals(folder.getFileName() + ".md");
    }

    private StoryEntry entry(final Path file) {
        final Path folder = file.getParent();
        final Path domain = root.relativize(folder).getParent();
        return new StoryEntry(
            domain == null ? "" : domain.toString().replace('\\', '/'),
            folder.getFileName().toString(), title(file), file);
    }

    private String title(final Path file) {
        try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
            return lines.filter(l -> l.startsWith(HEADING)).findFirst()
                .map(l -> l.substring(HEADING.length()))
                .map(l -> l.contains(" — ") ? l.substring(l.indexOf(" — ") + 3) : l)
                .map(String::strip).orElse("");
        } catch (final IOException x) {
            throw new UncheckedIOException(x);
        }
    }
}
