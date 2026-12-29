package com.vlabs.mcpserver.file;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * The file settings from application.yml.
 *
 * <p>Spring creates this object at startup and fills it from the "app.files" section:
 *
 * <pre>
 * app:
 *   files:
 *     root: C:/                 -> root
 *     file-folder: mcp-files    -> fileFolder
 *     max-file-size: 1MB        -> maxFileSize
 *     max-files: 500            -> maxFiles
 * </pre>
 *
 * Keeping the settings here means no folder or limit is hard-coded in the Java code.
 *
 * @param root where the shared folder is located, such as C:/ on Windows or /Users/ravi on a Mac
 * @param fileFolder the shared folder inside root; the app can read files here and nowhere else
 * @param maxFileSize the largest file read_file will open (1MB if not set)
 * @param maxFiles the most files list_files will return (500 if not set)
 */
@ConfigurationProperties("app.files")
public record FileProperties(String root, String fileFolder, @DefaultValue("1MB") DataSize maxFileSize,
        @DefaultValue("500") int maxFiles) {

    /** Runs when the object is created, so a wrong setting stops the app with a clear message. */
    public FileProperties {
        requireValue(root, "app.files.root");
        requireValue(fileFolder, "app.files.file-folder");

        // The shared folder must be below root. This refuses values such as "." or "..", which would
        // share all of root, or something outside it, by mistake.
        Path base = fullPath(Path.of(root.strip()));
        Path shared = join(root, fileFolder);
        if (shared.equals(base) || !shared.startsWith(base)) {
            throw new IllegalArgumentException("app.files.file-folder must be a folder inside app.files.root, but '"
                    + fileFolder + "' gives " + shared);
        }
    }

    /**
     * Joins root and file-folder into one full path.
     *
     * <p>The result depends on the computer the app runs on:
     *
     * <pre>
     * Windows:  C:/         + mcp-files  ->  C:\mcp-files
     * Mac:      /Users/ravi + mcp-files  ->  /Users/ravi/mcp-files
     * Linux:    /home/ravi  + mcp-files  ->  /home/ravi/mcp-files
     * </pre>
     */
    public Path sharedFolder() {
        return join(root, fileFolder);
    }

    /**
     * Java's Path class puts in the right separator for the operating system ("\" on Windows, "/" on
     * Mac and Linux), so the code never adds one itself.
     */
    private static Path join(String root, String fileFolder) {
        return fullPath(Path.of(root.strip()).resolve(fileFolder.strip()));
    }

    /** toAbsolutePath turns a relative path into a full one. normalize removes any "." and "..". */
    private static Path fullPath(Path path) {
        return path.toAbsolutePath().normalize();
    }

    private static void requireValue(String value, String setting) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Set " + setting + " in application.yml");
        }
    }

}
