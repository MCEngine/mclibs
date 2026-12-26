package io.github.mcengine.mclibs.common.disk;

import io.github.mcengine.mclibs.api.disk.DiskFolder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** One folder of the disk, which no path leaves, also not through a link. */
public final class PluginFolder implements DiskFolder {

    private final Path root;

    /**
     * Points at the folder, which need not exist yet.
     *
     * @param root The folder.
     */
    public PluginFolder(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public List<String> list(String folder) {
        return children(folder, Files::isRegularFile);
    }

    @Override
    public List<String> folders(String folder) {
        return children(folder, Files::isDirectory);
    }

    @Override
    public Optional<String> read(String path) {
        Path file = inside(path);
        try {
            return Files.isRegularFile(file) ? Optional.of(Files.readString(file)) : Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void write(String path, String text) {
        Path file = inside(path);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(String path) {
        Path file = inside(path);
        if (file.equals(this.root)) {
            throw new SecurityException("The folder itself cannot be deleted.");
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private List<String> children(String folder, Predicate<Path> kind) {
        Path directory = inside(folder);
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> children = Files.list(directory)) {
            return children.filter(kind).map(child -> this.root.relativize(child).toString().replace('\\', '/')).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path inside(String path) {
        try {
            Path file = this.root.resolve(path.replace('\\', '/')).normalize();
            if (file.startsWith(this.root) && real(file).startsWith(real(this.root))) {
                return file;
            }
        } catch (InvalidPathException e) {
            throw new SecurityException("'" + path + "' is no path.", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        throw new SecurityException("'" + path + "' is outside the folder of the plugin.");
    }

    /** Follows the links in the part of a path that exists. */
    private static Path real(Path path) throws IOException {
        if (Files.exists(path)) {
            return path.toRealPath();
        }
        if (Files.isSymbolicLink(path)) {
            throw new SecurityException("'" + path.getFileName() + "' is a link to nothing.");
        }
        Path parent = path.getParent();
        return parent == null ? path : real(parent).resolve(path.getFileName());
    }
}
