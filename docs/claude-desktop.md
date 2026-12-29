# Connect to Claude Desktop

Claude Desktop keeps a list of MCP servers in a file called `claude_desktop_config.json`. You add your server
to that file once. After that, Claude Desktop starts your app by itself every time it opens.

[Back to the main page](../README.md) | Previous: [Test on your computer](test-local.md) | Next:
[Code guide](code-guide.md)

Before you start, you need the jar file in a permanent place, such as `C:\mcp-app\mcp-task-server.jar`. See
[Set up on your computer](setup-local.md).

## 1. Find the config file

### Way 1: from Claude's settings

1. In the Claude Desktop app, click your name at the bottom left and choose **Settings**.
2. Choose **Desktop app** at the bottom of the menu on the left.
3. Scroll down to **Extensions** and click **Manage**.

   ![Settings, Desktop app, with the Manage button next to Extensions at the bottom](images/claude-settings-desktop-app.png)

4. Scroll down to **Local MCP servers** and click **Edit config**.

   ![Local MCP servers, with the Edit config button and a running server](images/claude-settings-local-mcp-servers.png)

5. Open `claude_desktop_config.json` in Notepad.

The second picture shows a server that is already set up. Yours will be empty the first time. The paths in the
picture are from the author's computer, so yours will be different.

Menus can change between versions. If yours looks different, use Way 2.

### Way 2: open it yourself in Windows

1. Press **Win + R**.
2. Paste this and press Enter:

   ```
   %APPDATA%\Claude
   ```

3. Right-click `claude_desktop_config.json` and choose **Open with > Notepad**.

**If your changes seem to do nothing**, you may have a second copy of the file. Some Windows installs of Claude
use this folder instead, so check it too:

```
%LOCALAPPDATA%\Packages\Claude_pzs8sxrjxfjjc\LocalCache\Roaming\Claude
```

If the file does not exist, create it with exactly the name `claude_desktop_config.json`. Make sure Windows
does not add `.txt` to the end.

**Mac:** the file is in `~/Library/Application Support/Claude`.

## 2. Add your server

**First, quit Claude Desktop fully:** right-click its icon near the clock and choose **Quit**. Claude also
writes to this file, so editing it while Claude is open can cause problems. Make a copy of the file as a
backup.

### If the file is empty

Paste all of this:

```json
{
  "mcpServers": {
    "process-files": {
      "command": "java",
      "args": ["-jar", "C:/mcp-app/mcp-task-server.jar", "--spring.profiles.active=stdio"]
    }
  }
}
```

### If the file already has text in it

Keep what is there, and add only the `"mcpServers"` part. The easiest place is right after the first `{`, with
a comma after the closing `}` of your part:

```json
{
  "mcpServers": {
    "process-files": {
      "command": "java",
      "args": ["-jar", "C:/mcp-app/mcp-task-server.jar", "--spring.profiles.active=stdio"]
    }
  },
  "preferences": {
    "...": "your existing settings stay here"
  }
}
```

**Search for `mcpServers` first (Ctrl + F).** It must appear only once in the file. If it is already there, add
`"process-files"` inside it instead of adding a second one.

### What each part means

- **`"mcpServers"`** is the list of servers that Claude Desktop starts.
- **`"process-files"`** is a name you choose. Use it in your prompts: "Use process-files to...".
- **`"command": "java"`** is the program to run.
- **`"-jar"` and the path** tell Java which app to start. Use your own path, with forward slashes (`/`).
- **`"--spring.profiles.active=stdio"`** switches the app to stdio mode, so Claude can talk to it directly.
  **Without it, the connection fails.**

Together, they are the same as typing this in a Command Prompt:

```
java -jar C:/mcp-app/mcp-task-server.jar --spring.profiles.active=stdio
```

### Use a different folder without rebuilding (optional)

Add an `"env"` part. Note the comma after the `"args"` line:

```json
{
  "mcpServers": {
    "process-files": {
      "command": "java",
      "args": ["-jar", "C:/mcp-app/mcp-task-server.jar", "--spring.profiles.active=stdio"],
      "env": { "APP_FILES_ROOT": "D:/work", "APP_FILES_FILEFOLDER": "mcp-server-test" }
    }
  }
}
```

## 3. Restart and check

1. Save the file.
2. Open Claude Desktop.
3. Go back to **Settings > Desktop app > Extensions > Manage**.
4. Under **Local MCP servers**, `process-files` should show a green **Running** label, as in the second picture
   above.

If it does not, click **View logs** there, or see [Troubleshooting](troubleshooting.md).

## 4. Try it

Open a new chat and type:

```
Use process-files to read test-note.txt
```

Claude may ask for permission to use the tool. Allow it. You should see something like this:

![Claude shows the content of test-note.txt](images/claude-read-file.png)

The line **Process-files: Read file** shows that Claude used your Java method.

Now make it do two things in one request:

```
Use process-files to read test-note.txt, then read mcp-task-server.log.
```

![Claude reads the note and then summarizes the log in a table](images/claude-read-log.png)

Claude called your tool twice, then turned the log into a table by itself. The **FAILED** line is an example of a
normal mistake: someone asked for a file that does not exist, and the app answered with a clear message.

More prompts to try:

```
Use process-files to list all the files.
```

```
Use process-files to read every text file and summarize each one.
```

```
Use process-files to list all my tasks in a table.
```

```
Use process-files to create a high priority task "Call the bank", due next Friday.
```

## Good to know

- **The app starts when Claude Desktop opens**, not when you type a prompt. It stops when you quit Claude.
- **You do not need Eclipse running.**
- **New files in the shared folder** are found straight away.
- **A new jar or a config change** needs a full restart of Claude Desktop.
- **Claude Desktop may start two copies of the app.** This is normal, and they share the same database.

## Using Claude Code instead

Start the server yourself in HTTP mode (see [Test on your computer](test-local.md)), then run:

```
claude mcp add --transport http process-files http://localhost:8080/mcp
```

---

Next: [Code guide](code-guide.md)
