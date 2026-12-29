package com.vlabs.mcpserver.file;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Each test gets a new temporary folder, so no real files are touched. */
class FileServiceTest {

    private static final int MAX_BYTES = 1000;
    private static final int MAX_FILES = 3;

    @TempDir
    private Path temp;

    private Path shared;
    private FileService files;

    @BeforeEach
    void createSharedFolder() throws Exception {
        shared = Files.createDirectory(temp.resolve("shared"));
        files = serviceFor(shared);
    }

    @Test
    void listsAndReadsFilesIncludingSubfolders() throws Exception {
        Files.writeString(shared.resolve("notes.txt"), "Hello\nworld");
        Files.createDirectory(shared.resolve("sub"));
        Files.writeString(shared.resolve("sub").resolve("more.txt"), "More");

        assertThat(files.list()).containsExactly("notes.txt", "sub/more.txt");
        assertThat(files.read("notes.txt")).isEqualTo("Hello\nworld");
        assertThat(files.read("sub/more.txt")).isEqualTo("More");
    }

    @Test
    void readsCommonWindowsEncodings() throws Exception {
        Files.writeString(shared.resolve("bom.txt"), "\uFEFFcafé", StandardCharsets.UTF_8);
        Files.writeString(shared.resolve("utf16.txt"), "\uFEFFcafé", StandardCharsets.UTF_16LE);
        Files.writeString(shared.resolve("ansi.txt"), "café", Charset.forName("windows-1252"));

        assertThat(files.read("bom.txt")).isEqualTo("café");
        assertThat(files.read("utf16.txt")).isEqualTo("café");
        assertThat(files.read("ansi.txt")).isEqualTo("café");
    }

    @Test
    void refusesFilesOutsideTheSharedFolder() throws Exception {
        Path secret = Files.writeString(temp.resolve("secret.txt"), "secret");

        assertThatIllegalArgumentException().isThrownBy(() -> files.read("../secret.txt"))
            .withMessageContaining("outside the shared folder");
        assertThatIllegalArgumentException().isThrownBy(() -> files.read(secret.toString()))
            .withMessageContaining("outside the shared folder");
    }

    @Test
    void followsTheConfiguredLimits() throws Exception {
        for (int i = 0; i < MAX_FILES + 2; i++) {
            Files.writeString(shared.resolve(i + ".txt"), "x".repeat(MAX_BYTES));
        }

        assertThat(files.list()).hasSize(MAX_FILES);
        assertThat(files.read("0.txt")).hasSize(MAX_BYTES);
    }

    @Test
    void joinsRootAndFolderForTheCurrentSystem() {
        assertThat(properties(temp.toString(), "shared").sharedFolder()).isEqualTo(shared);
        assertThat(properties(temp + "/", "work/files").sharedFolder())
            .isEqualTo(temp.resolve("work").resolve("files"));
    }

    @Test
    void refusesWrongFolderSettings() {
        assertThatIllegalArgumentException().isThrownBy(() -> properties(" ", "shared"))
            .withMessageContaining("app.files.root");
        assertThatIllegalArgumentException().isThrownBy(() -> properties(temp.toString(), null))
            .withMessageContaining("app.files.file-folder");
        assertThatIllegalArgumentException().isThrownBy(() -> properties(temp.toString(), "."))
            .withMessageContaining("inside app.files.root");
        assertThatIllegalArgumentException().isThrownBy(() -> properties(temp.toString(), "../other"))
            .withMessageContaining("inside app.files.root");
    }

    @Test
    void explainsWhatWentWrong() throws Exception {
        Files.write(shared.resolve("image.png"), new byte[] { 1, 0, 2 });
        Files.write(shared.resolve("big.txt"), new byte[MAX_BYTES + 1]);

        assertThatIllegalArgumentException().isThrownBy(() -> files.read("missing.txt"))
            .withMessageContaining("list_files");
        assertThatIllegalArgumentException().isThrownBy(() -> files.read("image.png"))
            .withMessageContaining("not a text file");
        assertThatIllegalArgumentException().isThrownBy(() -> files.read("big.txt"))
            .withMessageContaining("too large");
        assertThatIllegalStateException().isThrownBy(() -> serviceFor(temp.resolve("nope")).list())
            .withMessageContaining("does not exist");
    }

    private static FileService serviceFor(Path folder) {
        return new FileService(properties(folder.getParent().toString(), folder.getFileName().toString()));
    }

    private static FileProperties properties(String root, String fileFolder) {
        return new FileProperties(root, fileFolder, DataSize.ofBytes(MAX_BYTES), MAX_FILES);
    }

}
