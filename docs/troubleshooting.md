# Troubleshooting

Find the message or problem you see, then follow the fix.

[Back to the main page](../README.md)

- [Building the project](#building-the-project)
- [Running it from Eclipse](#running-it-from-eclipse)
- [Claude Desktop](#claude-desktop)
- [Reading files](#reading-files)
- [The database page](#the-database-page)
- [Where to find the logs](#where-to-find-the-logs)

For problems with a server on another machine, see [Remote connectivity](remote-connectivity.md#9-troubleshooting).

## Building the project

**`found character '\t(TAB)' that cannot start any token`**

There is a Tab character in `application.yml`. This one mistake can make many tests fail at once. YAML files allow
only spaces.

1. Open the file in Eclipse and press **Ctrl + F**.
2. Turn on **Regular expressions**.
3. Find `\t` and replace it with four spaces.
4. Check that the lines still line up, then build again.

To prevent it, go to **Window > Preferences > General > Editors > Text Editors** and tick **Insert spaces for tabs**.

**`Tests run: ..., Errors: ...` and `BUILD FAILURE`**

Look for the first line that starts with `Caused by:`. It names the real problem. The messages about
`ApplicationContext failure threshold` only repeat it.

**`No compiler is provided in this environment`**

Eclipse is using a JRE, not a JDK. Go to **Window > Preferences > Java > Installed JREs** and add your JDK (17 or
newer).

**The libraries do not download**

On a company network, Maven often needs proxy settings. Ask your IT team for them.

**`process cannot access the file` when you copy the jar**

Claude Desktop is still using it. Quit Claude Desktop fully, then copy again.

## Running it from Eclipse

**`Invalid Accept header. Expected TEXT_EVENT_STREAM` in the browser**

This is not a problem. It means the server is running. The address `/mcp` is for MCP clients, not for browsers.

**`Port 8080 was already in use`**

Another copy is still running. Click the red square in the Eclipse Console, then start again.

**`Connection refused` when you run `TryServer`**

The server is not running. Start `McpTaskServerApplication` first.

**A 401 error when you run `TryServer`**

The server has a key set. Give `TryServer` the same `MCP_API_KEY`, or remove it from the server's run configuration.

**Tool inputs appear as `arg0` and `arg1`**

Go to **Project > Properties > Java Compiler**, tick **Store information about method parameters**, and restart the
server.

## Claude Desktop

**My server is not in the list**

1. Quit Claude Desktop fully from the icon near the clock. Closing the window is not enough.
2. Open the config file and check that `process-files` is there.
3. Check the path to the jar. Use forward slashes (`/`).
4. Open Claude Desktop again.

If nothing changes, you may be editing a second copy of the file. See
[Find the config file](claude-desktop.md#1-find-the-config-file).

**The server is listed but not running**

Run the same command yourself, but without the stdio option, to see the real error:

```
java -jar C:/mcp-app/mcp-task-server.jar
```

- `'java' is not recognized`: Java is not installed or not on the PATH. In the config, use the full path to
  `java.exe` instead of `java`.
- `Unable to access jarfile`: the path to the jar is wrong.
- `UnsupportedClassVersionError`: Java is too old. Install version 17 or newer.

If it starts without an error, press **Ctrl + C** to stop it, and check that `--spring.profiles.active=stdio` is in the
config.

**Claude Desktop reports an error in the config file**

Usually a bracket or comma is missing, or `"mcpServers"` appears twice. Check that:

- every `{` has a matching `}`
- there is a comma between parts, but not after the last one
- `"mcpServers"` appears only once

**The lines I added have disappeared**

Search the whole file for `mcpServers` with **Ctrl + F**. Claude Desktop may have moved your lines to the top of the
file. Do not add them again.

**Claude answers without using my tool**

Name the server in your prompt: "Use process-files to...". If it still does not, make the tool's description clearer.

## Reading files

**`No file '...'`**

Ask Claude to list the files and check the exact name. Windows often hides endings, so `notes.txt` may really be
`notes.txt.txt`. To see them in File Explorer, choose **View > Show > File name extensions**.

**`The shared folder ... does not exist`**

Create the folder shown in the message, or change `root` and `file-folder` in `application.yml`.

**`... is outside the shared folder, so it can't be read`**

This is the safety check working. Copy the file into the shared folder.

**`... is not a text file`**

The app reads plain text only. For Word, Excel or PDF files, save or export them as text first.

**`File is too large`**

The limit is 1 MB. Change `max-file-size` in `application.yml` and rebuild.

## The database page

**`http://localhost:8080/h2-console` does not open**

Claude Desktop's copy of the app has no web page. Start `McpTaskServerApplication` from Eclipse and try again.

**A 404 page**

Right-click the project in Eclipse, choose **Maven > Update Project**, and restart the app.

**`Database ... not found`**

Copy the JDBC URL exactly:

```
jdbc:h2:file:~/.mcp-task-server/tasks;AUTO_SERVER=TRUE
```

## Where to find the logs

- **The app's log, when Claude Desktop starts it:** `mcp-task-server.log` in your shared folder.
- **The app's log, when you start it from Eclipse:** the Console.
- **Claude Desktop's own log for your server:** click **View logs** under **Local MCP servers** in Claude's settings. Or
  press **Win + R**, enter `%LOCALAPPDATA%\Claude\logs`, and open `mcp-server-process-files.log`. If that folder does
  not exist, try `%APPDATA%\Claude\logs`.
