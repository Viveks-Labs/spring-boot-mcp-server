# Remote connectivity

So far, everything ran on one computer. This page explains the next step: running the server on one machine (B) and
using it from Claude Desktop on one or more other machines (A1, A2, A3 and so on).

This is what you need for the [business use case](business-use-case.md), where only machine B can reach the database.

[Back to the main page](../README.md) | Previous: [Business use case](business-use-case.md)

Get the project working on one computer first. See [Set up on your computer](setup-local.md). The commands here are for
Windows.

```
Machine A1 (Claude) --+
Machine A2 (Claude) --+-->  Machine B: one running jar, port 8080  -->  B's files and database
Machine A3 (Claude) --+
```

The jar runs once on B as a web server (HTTP mode), and every A machine connects to it.

> This setup has not been tested on real machines yet. Try it with one A machine first.

The addresses, folders and key below are examples. Replace them with your own:

- `192.168.1.50` is machine B
- `192.168.1.20` and `192.168.1.21` are A machines
- `a-long-random-password` is the shared key

## Short answers

- **Code changes:** none for remote access. The report tools and per-person keys from the
  [business use case](business-use-case.md) need new code.
- **Where the jar goes:** on B only.
- **Who starts the jar:** you do, on B, and it must keep running. Claude Desktop does not start it.
- **What changes on B:** a small `application.yml` next to the jar.
- **What changes on each A machine:** the `process-files` entry in `claude_desktop_config.json`.

## 1. Code changes

None for remote access. The same jar supports both ways of running:

- **stdio mode:** Claude Desktop starts the jar on its own machine.
- **HTTP mode:** you start the jar, and other machines connect to it. This guide uses HTTP mode.

## 2. Where the jar is copied

Copy it to B only, for example `D:\mcp-app\mcp-task-server.jar`.

- B needs Java 17 or newer.
- The A machines need neither the jar nor Java. They need Node.js 18 or newer for the bridge program
  described in section 4.

## 3. Starting the jar

Start it on B and keep it running. If it stops, the tools stop working for everyone.

```
cd /d D:\mcp-app
java -jar mcp-task-server.jar
```

- Leave out `--spring.profiles.active=stdio`. That option is only for stdio mode.
- Start it from `D:\mcp-app`, because the app looks for its extra `application.yml` in the folder it
  is started from.

To start it automatically, use Windows Task Scheduler:

1. Create a task with the trigger **At startup**.
2. Set the program to `java` and the arguments to `-jar mcp-task-server.jar`.
3. Set **Start in** to `D:\mcp-app`.
4. Choose **Run whether user is logged on or not**.

## 4. Configuration

### On machine B: application.yml

Create `D:\mcp-app\application.yml`, next to the jar. Spring Boot reads it at startup, and it overrides
the `application.yml` inside the jar, so no rebuild is needed.

```yaml
app:
  files:
    # The folder on B that Claude can read is root + file-folder.
    root: D:/data
    file-folder: shared-files
  mcp:
    security:
      # Every client must send this key.
      api-key: "a-long-random-password"

server:
  # Accept connections from other machines.
  address: 0.0.0.0
  port: 8080

spring:
  h2:
    console:
      # Turn off the database web page.
      enabled: false

logging:
  file:
    name: D:/mcp-app/mcp-task-server.log
```

- Use spaces, not tabs.
- Keep this file only on B, because it contains the key. Do not add it to Git.
- The app refuses to start on a network address if no key is set.

### On each A machine: claude_desktop_config.json

Quit Claude Desktop fully, then replace the existing `process-files` entry inside `"mcpServers"`:

```json
"process-files": {
  "command": "npx",
  "args": ["-y", "mcp-remote", "http://192.168.1.50:8080/mcp", "--allow-http",
           "--header", "Authorization:${AUTH_HEADER}"],
  "env": { "AUTH_HEADER": "Bearer a-long-random-password" }
}
```

- `mcp-remote` is a third-party bridge. Claude Desktop starts it on the A machine, and it forwards
  requests to B.
- Do not put a space after `Authorization:`. Claude Desktop on Windows does not handle spaces in
  `args` properly.
- `--allow-http` is needed because the address starts with `http://` rather than `https://`.

## 5. One-time setup

1. Give B a fixed IP address, so the A machines can always find it.
2. Open port 8080 on B only, for the machines you choose. Run this on B as administrator:

   ```
   netsh advfirewall firewall add rule name="MCP server" dir=in action=allow protocol=TCP localport=8080 remoteip=192.168.1.20,192.168.1.21
   ```

   The A machines do not need any port opened.
3. Start the jar on B.
4. From each A machine, open `http://192.168.1.50:8080/mcp` in a browser. A **401** error is the result
   you want: A can reach B, and the key check is working.
5. Update `claude_desktop_config.json` on each A machine and open Claude Desktop.
6. Test it with this prompt:

   ```
   Use process-files to list all the files.
   ```

## 6. What happens when someone enters a prompt

1. Claude on A1 chooses a tool, such as `read_file`.
2. The bridge on A1 sends the request and the key to B.
3. The app on B checks the key, reads the file on **B**, and writes a line in the log.
4. The text goes back to Claude on A1.

Other machines can make requests at the same time.

## 7. Security

- **Direct access to the database:** set the database server's firewall to accept connections only from
  B. If the database runs on B itself, do not open its port to other machines.
- **Strangers connecting:** the key and the firewall list keep them out.
- **Someone reading network traffic:** plain HTTP is not encrypted, so the key and file contents could
  be read. Use it only on a private network you trust. For business data, put HTTPS in front of the app.
- **Reading other files on B:** the app reads only the shared folder.
- **Access from the internet:** never forward port 8080 on your router.
- **The database web page (H2 Console):** keep it turned off on B.

## 8. Limits of the current app with several agents

- **Everyone shares one key.** If one person leaves, change it on B and on every A machine.
- **Everyone shares the same files and tasks.** One agent can change or delete a task that another one
  created.
- **The log does not show who made each call.** The [business use case](business-use-case.md) needs a
  separate key and name for each person, which is a small code change.

## 9. Troubleshooting

- **The browser on A cannot reach the page:** the jar is not running on B, the IP address is wrong, or
  the firewall is blocking port 8080.
- **The browser shows 401:** this is correct. The browser does not send the key.
- **Claude cannot connect but the browser shows 401:** check that the key matches on both machines and
  that Node.js 18 or newer is installed on A.
- **The app stops at once with a message about authentication:** no key is set. Check `api-key` in
  `application.yml`, and that you started the jar from `D:\mcp-app`.
- **"The shared folder ... does not exist":** create the folder on B, or correct `root` and
  `file-folder`.
- **"Port 8080 was already in use":** another program on B uses that port. Stop it, or change `port` in
  `application.yml`, the firewall rule and the address on each A machine.
