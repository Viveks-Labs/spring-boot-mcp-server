# Spring Boot MCP Server

[![CI](https://github.com/Viveks-Labs/spring-boot-mcp-server/actions/workflows/ci.yml/badge.svg)](https://github.com/Viveks-Labs/spring-boot-mcp-server/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Viveks-Labs/spring-boot-mcp-server?label=release&color=blue)](https://github.com/Viveks-Labs/spring-boot-mcp-server/releases)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE.md)
[![Java 17 or newer](https://img.shields.io/badge/Java-17%2B-orange?logo=openjdk&logoColor=white)](docs/setup-local.md)
[![Spring Boot 4.2.1](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)](pom.xml)
[![Spring AI 2.1.1](https://img.shields.io/badge/Spring%20AI-2.1.1-6DB33F?logo=spring&logoColor=white)](pom.xml)

**A simple reference project that shows how to build an MCP server with Java and Spring Boot, and how to
use it from Claude Desktop.**

Download it, run it on your own computer, see Claude call your Java code, then replace the examples with
your own tools.

By [Vivek's Labs](https://vivek.id). Free to use under the [Apache License 2.0](LICENSE.md).

![Claude reading a text file through this server](docs/images/claude-read-file.png)

*You ask in plain English. Claude calls a Java method in this project, and the method reads the file from
your computer.*

## Contents

- [What is an MCP server?](#what-is-an-mcp-server)
- [What this project does](#what-this-project-does)
- [How it works](#how-it-works)
- [Quick start](#quick-start)
- [What a tool looks like in code](#what-a-tool-looks-like-in-code)
- [The tools in this project](#the-tools-in-this-project)
- [Guides](#guides)
- [Security](#security)
- [Known limits](#known-limits)
- [License and contributing](#license-and-contributing)

## What is an MCP server?

An AI assistant such as Claude cannot see your files, your database or your company systems. It knows only
what is in the chat.

**MCP (Model Context Protocol)** is an open standard that fixes this. It is an agreed way for an AI
assistant to use outside programs.

An **MCP server** is a program that offers a list of **tools**. A tool is one action, such as "read this
file" or "list my tasks". In this project, **a tool is simply a Java method**.

Three things to remember:

- **Claude chooses** which tool to use, based on what you ask.
- **Your Java code does the work.** Claude never touches your files or database itself.
- **Claude can do only what your tools allow.** If there is no tool for it, Claude cannot do it.

## What this project does

It is a working example that you can run and learn from. It shows how to:

- **Read files:** Claude can list and read text files from one folder that you choose.
- **Use a database:** Claude can add, find, change and delete tasks in a small to-do list.
- **Log every call:** each tool call is written to a log file, with success or failure.
- **Stay safe:** nothing outside the chosen folder can be read, and network access needs a key.

The to-do list is only an example. In your own project, "task" could become "customer", "order" or
"invoice".

## How it works

```
 You type a prompt
        |
        v
 Claude Desktop            chooses a tool, such as read_file
        |
        v
 This Spring Boot app      runs the matching Java method
        |
        v
 Your folder or database   returns the data
        |
        v
 Claude Desktop            answers you in plain English
```

The app can run in two ways, using the same jar file:

- **stdio mode:** Claude Desktop starts the app and talks to it directly. This is for everyday use on your
  own computer.
- **HTTP mode:** you start the app yourself, and it listens on `http://localhost:8080/mcp`. This is for
  testing from Eclipse, and for running it on another machine.

## Quick start

**These steps are written for Windows.** The app also runs on Mac and Linux: only the folder paths and a
few commands differ. The comments in `src/main/resources/application.yml` show the paths for each system.

You need **JDK 17 or newer** and **Claude Desktop**.

Type the commands in a **Command Prompt** (press **Win + R**, type `cmd`, press Enter).

**1. Get the code**

```
git clone https://github.com/Viveks-Labs/spring-boot-mcp-server.git
cd spring-boot-mcp-server
```

**2. Create the folder that Claude may read, with a test file in it**

```
mkdir "%USERPROFILE%\mcp-files"
echo This is Test Note, read by Claude.> "%USERPROFILE%\mcp-files\test-note.txt"
```

**3. Build the app**

```
mvnw.cmd clean package
```

Wait for `BUILD SUCCESS`. This creates `target\mcp-task-server.jar`.

**4. Copy the jar to a permanent place**

```
mkdir C:\mcp-app
copy target\mcp-task-server.jar C:\mcp-app
```

**5. Tell Claude Desktop about it**

In Claude Desktop, go to **Settings > Desktop app > Extensions > Manage**, find **Local MCP servers** and
click **Edit config**. Add this:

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

If the file already has text in it, follow [Connect to Claude Desktop](docs/claude-desktop.md) instead of
replacing everything.

**6. Restart Claude Desktop and try it**

Quit it fully from the icon near the clock, open it again, and ask:

```
Use process-files to read test-note.txt
```

Something not working? See [Troubleshooting](docs/troubleshooting.md).

## What a tool looks like in code

This is the real `read_file` tool, shortened a little:

```java
@Component
public class FileTools {

    private final FileService files;

    public FileTools(FileService files) {
        this.files = files;
    }

    @McpTool(name = "read_file",
            description = "Read the full content of a text file in the user's shared folder")
    public String readFile(@McpToolParam(description = "File path, e.g. notes.txt") String path) {
        return files.read(path);
    }

}
```

- `@McpTool` turns the method into a tool.
- `description` tells Claude when to use it, so write it clearly.
- `@McpToolParam` describes each input, so Claude knows what to fill in.
- The return value goes back to Claude.

That is the main idea of the whole project. The [Code guide](docs/code-guide.md) shows how to build a server
from nothing in four steps.

## The tools in this project

**File tools**

- `list_files` lists the files in the shared folder.
- `read_file` reads one text file.

**To-do tools (database example)**

- `create_task` adds a task.
- `list_tasks` lists tasks, and can filter by status or priority.
- `get_task` shows one task.
- `update_task` changes a task.
- `delete_task` deletes a task.
- `summarize_tasks` counts tasks by status.

The project also has two **resources** (read-only data with an address) and two **prompts** (ready-made
messages). The [Code guide](docs/code-guide.md) explains them.

## Guides

Read them in this order if you are new:

1. [Set up on your computer](docs/setup-local.md): install, import into Eclipse, choose your folder, build.
2. [Test on your computer](docs/test-local.md): automated tests, `TryServer`, database page and log.
3. [Connect to Claude Desktop](docs/claude-desktop.md): find and edit the config file, with pictures.
4. [Code guide](docs/code-guide.md): what each class does, and how to add your own tool.
5. [Business use case](docs/business-use-case.md): a real problem that an MCP server can solve.
6. [Remote connectivity](docs/remote-connectivity.md): the next step, running the server on another machine.

Whenever you get stuck: [Troubleshooting](docs/troubleshooting.md).

## Security

- **Only one folder can be read.** Requests for anything outside it are refused.
- **The file tools only read.** They cannot change or delete files.
- **The to-do tools can change and delete tasks.** Let Claude Desktop ask you before it uses them.
- **File contents are sent to Claude** when it reads them. Keep passwords and private files out of the
  shared folder.
- **In HTTP mode, only your own computer can connect** unless you change it. The app refuses to accept
  connections from other machines without a key.

## Known limits

- `read_file` reads plain text such as `.txt`, `.csv`, `.json` and `.log`, up to 1 MB. It does not read
  Word, Excel, PDF or image files.
- `list_files` shows up to 500 files.
- This is a learning project. Read [Remote connectivity](docs/remote-connectivity.md) before using it with
  real business data.

## License and contributing

This project is open source under the [Apache License 2.0](LICENSE.md). You may use, change and share it, including
in commercial work. If you share it, include the license and the [NOTICE](NOTICE) file, and say which files you changed.

The Maven wrapper scripts (`mvnw` and `mvnw.cmd`) come from the Apache Software Foundation, under the same license.

Ideas and fixes are welcome. See [Contributing](CONTRIBUTING.md).

Copyright (c) 2026 [Vivek's Labs](https://vivek.id)
