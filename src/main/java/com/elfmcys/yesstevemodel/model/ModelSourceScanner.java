package com.elfmcys.yesstevemodel.model;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.resource.YSMFolderDeserializer;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Calls the readers while the source filesystem (including a mounted ZIP) is open. */
final class ModelSourceScanner {
    private final BiConsumer<String, Path> model;
    private final BiConsumer<String, Path> pack;

    ModelSourceScanner(BiConsumer<String, Path> model, BiConsumer<String, Path> pack) {
        this.model = model;
        this.pack = pack;
    }

    void scan(Path root) throws IOException {
        if (Files.isDirectory(root)) walk(root, "", true);
    }

    private void walk(Path root, String prefix, boolean openArchives) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            private String id(Path path) {
                return prefix + root.relativize(path).toString().replace('\\', '/');
            }

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(root)) {
                    if (Files.isRegularFile(dir.resolve("ysm-pack.json"))) pack.accept(id(dir) + "/", dir);
                    if (YSMFolderDeserializer.isModelFolder(dir)) {
                        model.accept(id(dir), dir);
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (attrs.isRegularFile() && name.endsWith(".ysm")) {
                    model.accept(id(file), file);
                } else if (openArchives && attrs.isRegularFile() && name.endsWith(".zip")) {
                    String archiveId = id(file);
                    try (FileSystem zip = FileSystems.newFileSystem(file)) {
                        Path zipRoot = zip.getPath("/");
                        if (YSMFolderDeserializer.isModelFolder(zipRoot)) {
                            model.accept(archiveId.substring(0, archiveId.length() - 4), zipRoot);
                        } else if (Files.isRegularFile(zipRoot.resolve("ysm-pack.json"))) {
                            String packId = archiveId.substring(0, archiveId.length() - 4) + "/";
                            pack.accept(packId, zipRoot);
                            walk(zipRoot, packId, false);
                        } else {
                            walk(zipRoot, archiveId.substring(0, archiveId.lastIndexOf('/') + 1), false);
                        }
                    } catch (IOException | RuntimeException e) {
                        YesSteveModel.LOGGER.error("Failed to scan model archive {}", file, e);
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                YesSteveModel.LOGGER.warn("Failed to inspect model source {}", file, exc);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
