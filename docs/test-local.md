# Test on your computer

Check that the server works before you connect it to Claude. You do not need Claude for anything on this
page.

[Back to the main page](../README.md) | Previous: [Set up](setup-local.md) | Next:
[Connect to Claude Desktop](claude-desktop.md)

There are four things to try:

1. Run the automated tests.
2. Start the server.
3. Call it with `TryServer`, a small Java client.
4. Look at the database in your browser.

## 1. Run the automated tests

In Eclipse, right-click the project and choose **Run As > Maven test**.

Or in a Command Prompt, inside the project folder:

```
mvnw.cmd test
```

You should see:

```
Tests run: 27, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The tests start the server, connect a real MCP client to it and call the tools, so a pass means the main
parts work together.

## 2. Start the server

1. In Eclipse, open `src/main/java/com/vlabs/mcpserver/McpTaskServerApplication.java`.
2. Right-click it and choose **Run As > Java Application**.
3. Wait for this line in the Console:

   ```
   Started McpTaskServerApplication
   ```

Leave it running for the next steps. The red square in the Console stops it.

**Do not worry if `http://localhost:8080/mcp` shows an error in your browser.** You will see:

```
Invalid Accept header. Expected TEXT_EVENT_STREAM
```

This means the server is running. That address is for MCP clients, not for web browsers.

## 3. Call the server with TryServer

`TryServer` is a small program that does what Claude does: it connects to the server, asks which tools it
has, and calls some of them. It lets you test your tools without any AI.

**Run it:**

1. Make sure the server from step 2 is still running.
2. Open `src/test/java/com/vlabs/mcpserver/TryServer.java`.
3. Right-click it and choose **Run As > Java Application**.

**What it does:**

```java
client.initialize();                                    // 1. connect

client.listTools();                                     // 2. ask which tools exist

call(client, "create_task", Map.of("title", "Created from Eclipse", "priority", "HIGH"));
call(client, "list_tasks", Map.of());                   // 3. call three tools
call(client, "summarize_tasks", Map.of());
```

**What you should see** (shortened here; the tools may be in a different order):

```
Tools:
  create_task
  delete_task
  get_task
  list_files
  list_tasks
  read_file
  summarize_tasks
  update_task

create_task {priority=HIGH, title=Created from Eclipse}
  TextContent[annotations=null, text={"id":4,"title":"Created from Eclipse","status":"TODO","priority":"HIGH", ...}, meta=null]

list_tasks {}
  TextContent[annotations=null, text=[{"id":1,"title":"Send the monthly report", ...}, ...], meta=null]

summarize_tasks {}
  TextContent[annotations=null, text={"total":4,"todo":4,"inProgress":0,"done":0,"overdue":1}, meta=null]
```

**How to read it:**

- **`Tools:`** lists every method marked with `@McpTool`. If your own tool appears here, Spring found it.
- **`create_task {...}`** is the tool that was called, with its inputs.
- **`text=...`** is the answer from your Java method. This is what Claude would receive.
- **`"id":4`** is there because the app adds three sample tasks when the list is empty.
- **`"overdue":1`** is correct. One sample task was due the day before it was created.

Tasks are saved to disk, so the numbers go up each time you run it.

**Try more calls.** Add lines like these after the `summarize_tasks` line, then run it again:

```java
call(client, "list_files", Map.of());
call(client, "read_file", Map.of("path", "test-note.txt"));
call(client, "read_file", Map.of("path", "abc.txt"));                // no such file
call(client, "create_task", Map.of("title", " "));                   // blank title
```

The last two are meant to fail. You should get a clear message, such as `No file 'abc.txt'`, and the server
should keep running.

## 4. Look at the database in your browser

The to-do tasks are stored in H2, a small database that runs inside the app. It has its own web page for
viewing the data.

1. Make sure the server is running from Eclipse.
2. Open `http://localhost:8080/h2-console` in your browser.
3. Enter these values and click **Connect**:
   - **JDBC URL:** `jdbc:h2:file:~/.mcp-task-server/tasks;AUTO_SERVER=TRUE`
   - **User Name:** `sa`
   - **Password:** leave it empty
4. Type this and click **Run**:

   ```sql
   SELECT * FROM TASKS;
   ```

You should see the sample tasks and the ones that `TryServer` created.

This page works only while **you** run the server. The copy that Claude Desktop starts has no web page. Both
copies share the same database, so you can create a task through Claude and see it here.

Use this page only for development, because it can change and delete data.

## 5. Read the log

Every tool call writes one line:

```
INFO   read_file OK 18 ms | path=test-note.txt
WARN   read_file FAILED 3 ms | path=abc.txt | No file 'abc.txt'. Call list_files to see what is available.
ERROR  list_tasks ERROR 12 ms | status=null ...
```

- **INFO, OK:** it worked.
- **WARN, FAILED:** an expected problem, such as a missing file or a blank title.
- **ERROR:** something unexpected. The full details follow.

Where to find it:

- **Started from Eclipse:** in the Console.
- **Started by Claude Desktop:** in `mcp-task-server.log`, inside your shared folder.

File contents and results are never written to the log.

## Test the key (optional)

This shows how the server is protected when other machines use it.

1. In the server's **Run Configurations > Environment** tab, add `MCP_API_KEY` with the value `test123`, and
   restart the server.
2. Run `TryServer`. It should **fail** with an authorization (401) error.
3. Add the same variable to `TryServer`'s run configuration and run it again. It should work.
4. Remove the variable from both when you have finished.

---

Next: [Connect to Claude Desktop](claude-desktop.md)
