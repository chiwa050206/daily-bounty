package com.example.dailybounty.config;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Installs a prepared config file while retaining a unique recoverable backup.
 */
public final class RecoverableConfigFile {
    private static final DateTimeFormatter BACKUP_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private RecoverableConfigFile() {
    }

    public static Result install(
            Path candidate,
            Path live,
            ReloadAction reload,
            Consumer<Path> nonAtomicFallback) throws IOException, InstallException {
        Path backup = createBackup(live);
        try {
            replace(candidate, live, nonAtomicFallback);
            reload.run();
            return new Result(backup);
        } catch (Exception installFailure) {
            try {
                restore(backup, live, nonAtomicFallback);
                reload.run();
            } catch (Exception rollbackFailure) {
                installFailure.addSuppressed(rollbackFailure);
                throw new InstallException(backup, true, installFailure);
            }
            throw new InstallException(backup, false, installFailure);
        }
    }

    private static Path createBackup(Path live) throws IOException {
        Path backupDir = live.getParent().resolve("backups");
        Files.createDirectories(backupDir);
        Path backup = Files.createTempFile(
                backupDir,
                "tasks_" + BACKUP_TIME.format(LocalDateTime.now()) + "_",
                ".json");
        try {
            Files.copy(live, backup, StandardCopyOption.REPLACE_EXISTING);
            return backup;
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(backup);
            } catch (IOException cleanupFailure) {
                exception.addSuppressed(cleanupFailure);
            }
            throw exception;
        }
    }

    private static void restore(
            Path backup,
            Path live,
            Consumer<Path> nonAtomicFallback) throws IOException {
        Path restore = Files.createTempFile(
                live.getParent(), live.getFileName() + ".restore-", ".json");
        try {
            Files.copy(backup, restore, StandardCopyOption.REPLACE_EXISTING);
            replace(restore, live, nonAtomicFallback);
            restore = null;
        } finally {
            if (restore != null) {
                Files.deleteIfExists(restore);
            }
        }
    }

    private static void replace(
            Path source,
            Path target,
            Consumer<Path> nonAtomicFallback) throws IOException {
        try {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            nonAtomicFallback.accept(target);
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @FunctionalInterface
    public interface ReloadAction {
        void run() throws Exception;
    }

    public record Result(Path backupPath) {
    }

    public static final class InstallException extends Exception {
        private final Path backupPath;
        private final boolean rollbackFailed;

        private InstallException(
                Path backupPath,
                boolean rollbackFailed,
                Throwable cause) {
            super(rollbackFailed
                    ? "configuration install and rollback failed"
                    : "configuration install failed; previous configuration was restored",
                    cause);
            this.backupPath = backupPath;
            this.rollbackFailed = rollbackFailed;
        }

        public Path getBackupPath() {
            return backupPath;
        }

        public boolean isRollbackFailed() {
            return rollbackFailed;
        }
    }
}
