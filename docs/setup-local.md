# Set up on your computer

This guide takes you from nothing to a finished jar file.

[Back to the main page](../README.md) | Next: [Test on your computer](test-local.md)

> **This guide is written for Windows.** On a Mac or Linux the steps are the same, but the paths and some
> commands differ. Look for the "Mac and Linux" notes.

Type the commands in a **Command Prompt**: press **Win + R**, type `cmd` and press Enter.

## 1. What you need

- **JDK 17 or newer.** Check it in a Command Prompt:

  ```
  java -version
  ```

  The number shown must be 17 or higher.
- **Eclipse IDE** with Maven support, such as "Eclipse IDE for Java Developers". Another Java editor works
  too.
- **Claude Desktop**, for the last step.

You do not need to install Maven. The project includes a small script that downloads it.

## 2. Get the code

With Git:

```
git clone https://github.com/Viveks-Labs/spring-boot-mcp-server.git
```

Without Git: open the project page on GitHub, click **Code > Download ZIP**, and unzip it.

## 3. Create the shared folder

This is the only folder that Claude will be able to read. Create it with a test file inside:

```
mkdir "%USERPROFILE%\mcp-files"
echo This is Test Note, read by Claude.> "%USERPROFILE%\mcp-files\test-note.txt"
```

`%USERPROFILE%` is your home folder, for example `C:\Users\yourname`.

**Mac and Linux:**

```
mkdir ~/mcp-files
echo "This is Test Note, read by Claude." > ~/mcp-files/test-note.txt
```

## 4. Choose a different folder (optional)

Skip this step if the folder above suits you.

The folder is set in `src/main/resources/application.yml`, using two values:

```yaml
app:
  files:
    root: ${user.home}
    file-folder: mcp-files
```

- `root` is where the folder is located.
- `file-folder` is the name of the folder inside `root`.

The app joins them. `${user.home}` means your home folder on any system, so the result is:

- Windows: `C:\Users\yourname\mcp-files`
- Mac: `/Users/yourname/mcp-files`
- Linux: `/home/yourname/mcp-files`

**To use another drive or folder**, change `root`. For `D:\work\mcp-server-test` on Windows:

```yaml
app:
  files:
    root: D:/work
    file-folder: mcp-server-test
```

On a Mac, for `/Users/yourname/work/mcp-files`:

```yaml
app:
  files:
    root: /Users/yourname/work
    file-folder: mcp-files
```

Rules for this file:

- Use forward slashes (`/`), even on Windows.
- **Use spaces, never the Tab key.** One Tab stops the app from starting.
- Choose a specific folder, never a whole drive.
- Rebuild the jar after every change, because this file is packed inside it.

The comments inside `application.yml` explain every setting, with examples for Windows, Mac and Linux.

## 5. Import the project into Eclipse

1. Choose **File > Import > Maven > Existing Maven Projects**.
2. Click **Browse** and select the project folder.
3. Tick `pom.xml` and click **Finish**.
4. Wait while Eclipse downloads the libraries. The first time can take a few minutes.

If you see red errors, right-click the project, choose **Maven > Update Project**, tick **Force Update of
Snapshots/Releases**, and click **OK**.

**Recommended:** go to **Window > Preferences > General > Editors > Text Editors** and tick **Insert spaces
for tabs**. This prevents the Tab problem described above.

## 6. Build the jar

**In Eclipse:**

1. Right-click the project and choose **Run As > Maven build...** (the one with three dots).
2. In **Goals**, type `clean package`.
3. Click **Run**.

**Or in a Command Prompt**, inside the project folder:

```
mvnw.cmd clean package
```

**Mac and Linux:** use `./mvnw clean package`.

The build also runs the automated tests. At the end you should see:

```
Tests run: 27, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The finished app is `target\mcp-task-server.jar`. It is one file that contains everything the app needs
except Java.

## 7. Copy the jar to a permanent place

The `target` folder is emptied on every build, so keep a copy somewhere else:

```
mkdir C:\mcp-app
copy target\mcp-task-server.jar C:\mcp-app
```

If you rebuild later, quit Claude Desktop before copying. Windows locks the jar while it is in use.

## All settings

You can change these without rebuilding, by setting an environment variable before the app starts. In
Eclipse, use **Run Configurations > Environment**. For Claude Desktop, use the `"env"` part of its config
file.

- `APP_FILES_ROOT`: replaces `root`. Default: your home folder.
- `APP_FILES_FILEFOLDER`: replaces `file-folder`. Default: `mcp-files`.
- `SEED_DEMO_DATA`: set to `false` to start without the three sample tasks. Default: `true`.
- `SPRING_DATASOURCE_URL`: where the to-do tasks are stored. Default: a file in the `.mcp-task-server`
  folder in your home folder.
- `H2_CONSOLE_ENABLED`: turns the database web page on or off. Default: `true`.

These matter only in HTTP mode:

- `SERVER_PORT`: the port number. Default: `8080`.
- `SERVER_ADDRESS`: `127.0.0.1` allows only this computer. `0.0.0.0` allows other machines, and needs a key.
- `MCP_API_KEY`: a key that clients must send. Default: none.
- `MCP_ALLOWED_ORIGINS`: websites that may call the server from a browser, separated by commas. Default:
  none.

## Docker (optional)

The project includes a `Dockerfile`. It has not been tested yet, so treat it as a starting point.

```
docker build -t spring-boot-mcp-server .
docker run --rm -p 127.0.0.1:8080:8080 -e MCP_API_KEY=change-me -v C:/mcp-files:/data/mcp-files:ro -e APP_FILES_ROOT=/data spring-boot-mcp-server
```

This runs the app in HTTP mode, with its tasks kept only in memory.

---

Next: [Test on your computer](test-local.md)
