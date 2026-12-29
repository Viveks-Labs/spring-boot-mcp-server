package com.vlabs.mcpserver.file;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

/**
 * Lists and reads text files from one shared folder.
 *
 * <p>This class does the real work and knows nothing about Claude or MCP. {@code FileTools} is the
 * thin layer that offers these methods to Claude.
 *
 * <p>The folder and the limits come from application.yml through {@link FileProperties}.
 *
 * <p>Error messages matter here: Spring AI sends them back to Claude, which can then correct itself
 * or explain the problem to the user.
 */
@Service
public class FileService {

    /** The shared folder, written as a full path. */
    private final Path sharedFolder;

    private final long maxBytes;
    private final int maxFiles;

    /** Spring calls this at startup and passes in the settings from application.yml. */
    public FileService(FileProperties properties) {
        // root and file-folder joined into one path, for example C:\mcp-files or /Users/ravi/mcp-files.
        this.sharedFolder = properties.sharedFolder();
        this.maxBytes = properties.maxFileSize().toBytes();
        this.maxFiles = properties.maxFiles();
    }

    /**
     * Lists every file in the shared folder and its subfolders.
     *
     * @return paths relative to the shared folder, such as "notes.txt" or "reports/sales.csv"
     */
    public List<String> list() {
        Path folder = realFolder();
        List<String> files = new ArrayList<>();
        try {
            // walkFileTree visits each file and subfolder, and calls the methods below for each one.
            Files.walkFileTree(folder, new SimpleFileVisitor<>() {

                /** Called once for each file found. */
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (attributes.isRegularFile()) {
                        // Show "reports/sales.csv", not the full path. Windows uses "\" between folders,
                        // so change it to "/" to give the same answer on every system.
                        files.add(folder.relativize(file).toString().replace('\\', '/'));
                    }
                    // Stop at the limit so a huge folder can't produce an endless answer.
                    return files.size() < maxFiles ? FileVisitResult.CONTINUE : FileVisitResult.TERMINATE;
                }

                /** Called when the system won't let us open something: skip it and carry on. */
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException ex) {
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not list the shared folder", ex);
        }
        files.sort(String.CASE_INSENSITIVE_ORDER);
        return files;
    }

    /**
     * Reads one text file.
     *
     * @param path path relative to the shared folder, as returned by {@link #list()}
     * @return the whole text of the file
     */
    public String read(String path) {
        // Step 1: find the file and make sure it is inside the shared folder.
        Path file = resolve(path);
        try {
            // Step 2: check the size before loading the file into memory.
            long size = Files.size(file);
            if (size > maxBytes) {
                throw new IllegalArgumentException(
                        "File is too large: " + size + " bytes. The limit is " + maxBytes + " bytes.");
            }
            // Step 3: load the bytes and turn them into text.
            return decode(Files.readAllBytes(file), path);
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not read " + path, ex);
        }
    }

    /**
     * Turns the requested path into a real file, and refuses anything outside the shared folder.
     *
     * <p>This is the security check. Without it, a request for "../../passwords.txt" could read any
     * file on the computer.
     */
    private Path resolve(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("path must not be blank");
        }

        // Join the shared folder and the requested path. normalize() works out any ".." parts.
        Path folder = realFolder();
        Path candidate;
        try {
            candidate = folder.resolve(path.strip()).normalize();
        }
        catch (InvalidPathException ex) {
            throw new IllegalArgumentException("Not a valid file path: " + path);
        }

        // Check 1: refuse "../secret.txt" and full paths such as "C:/Windows/win.ini" or "/etc/hosts". This happens
        // before touching the disk, so the answer doesn't reveal whether an outside file exists.
        if (!candidate.startsWith(folder) && !candidate.startsWith(sharedFolder)) {
            throw outside(path);
        }

        // toRealPath follows links to the actual file, and fails if the file doesn't exist.
        Path real;
        try {
            real = candidate.toRealPath();
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("No file '" + path + "'. Call list_files to see what is available.");
        }

        // Check 2: a link inside the shared folder could still point to a file outside it.
        if (!real.startsWith(folder)) {
            throw outside(path);
        }
        if (!Files.isRegularFile(real)) {
            throw new IllegalArgumentException("'" + path + "' is not a file");
        }
        return real;
    }

    /**
     * Returns the shared folder's real location, or explains that it is missing. Checked on every
     * call, so you can create the folder while the app is running.
     */
    private Path realFolder() {
        try {
            Path real = sharedFolder.toRealPath();
            if (Files.isDirectory(real)) {
                return real;
            }
        }
        catch (IOException ex) {
            // The folder doesn't exist. The exception below says so.
        }
        throw new IllegalStateException("The shared folder " + sharedFolder
                + " does not exist. Create it, or change app.files in application.yml.");
    }

    private static IllegalArgumentException outside(String path) {
        return new IllegalArgumentException("'" + path + "' is outside the shared folder, so it can't be read");
    }

    /**
     * Turns a file's bytes into text.
     *
     * <p>Programs save text in different encodings. Some mark the encoding with a few special bytes
     * at the start of the file, called a BOM. We look for those first, then try the common cases.
     */
    private static String decode(byte[] bytes, String path) {
        // EF BB BF marks UTF-8. Skip those 3 bytes so they don't appear in the text.
        if (startsWith(bytes, 0xEF, 0xBB, 0xBF)) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        // FF FE or FE FF marks UTF-16, which Notepad calls "Unicode".
        if (startsWith(bytes, 0xFF, 0xFE) || startsWith(bytes, 0xFE, 0xFF)) {
            return new String(bytes, StandardCharsets.UTF_16);
        }
        // Text files don't contain zero bytes, so this is an image, PDF, Word file or similar.
        for (byte b : bytes) {
            if (b == 0) {
                throw new IllegalArgumentException("'" + path + "' is not a text file");
            }
        }
        // No marker: most files are UTF-8. If the bytes aren't valid UTF-8, use the older Windows
        // encoding that Notepad calls "ANSI".
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        }
        catch (CharacterCodingException ex) {
            return new String(bytes, Charset.forName("windows-1252"));
        }
    }

    /** True if the file begins with exactly these bytes. */
    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            // Java bytes run from -128 to 127; "& 0xFF" converts them to 0-255 for comparing.
            if ((bytes[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }

}
