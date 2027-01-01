# Code guide

This page explains how the code works, and how to build your own MCP server from it.

[Back to the main page](../README.md) | Previous: [Connect to Claude Desktop](claude-desktop.md) | Next:
[Business use case](business-use-case.md)

- [Build an MCP server in four steps](#build-an-mcp-server-in-four-steps)
- [How this project is organized](#how-this-project-is-organized)
- [Follow one request through the code](#follow-one-request-through-the-code)
- [Add your own tool](#add-your-own-tool)
- [Tools, resources and prompts](#tools-resources-and-prompts)
- [The two settings files](#the-two-settings-files)
- [Where each library is used](#where-each-library-is-used)

## Build an MCP server in four steps

This is the smallest useful MCP server. Everything else in this project is built on the same four steps.

**Step 1. Add Spring AI's MCP library to `pom.xml`**

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-server-webmvc</artifactId>
</dependency>
```

This does the difficult part: it speaks the MCP protocol, so you only write normal Java. Copy the `parent`,
`properties` and `dependencyManagement` sections from this project's `pom.xml` too, because they set the
versions.

**Step 2. Create a normal Spring Boot application**

```java
@SpringBootApplication
public class MyApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }

}
```

**Step 3. Write a tool**

```java
@Component
public class HelloTools {

    @McpTool(name = "say_hello", description = "Greet a person by name")
    public String sayHello(@McpToolParam(description = "The person's name") String name) {
        return "Hello " + name;
    }

}
```

**Step 4. Add the settings in `application.yml`**

```yaml
spring:
  main:
    web-application-type: none
    banner-mode: "off"
  ai:
    mcp:
      server:
        name: my-server
        version: 1.0.0
        stdio: true

logging:
  threshold:
    console: "OFF"
```

Build the jar and add it to Claude Desktop as described in [Connect to Claude Desktop](claude-desktop.md). This
small example is always in stdio mode, so leave out `--spring.profiles.active=stdio`. Then ask: "Say hello to
Ravi."

## How this project is organized

```
src/main/java/com/vlabs/mcpserver
|
|-- McpTaskServerApplication.java   starts the app
|
|-- mcp/                            what Claude can see and call
|   |-- FileTools.java              the file tools
|   |-- TaskTools.java              the to-do tools
|   |-- TaskResources.java          read-only data
|   |-- TaskPrompts.java            ready-made messages
|   |-- ToolLog.java                writes a log line for every tool call
|   `-- TaskIds.java                turns text into a task number
|
|-- file/                           reads files
|   |-- FileService.java            finds, checks and reads a file
|   `-- FileProperties.java         the folder settings from application.yml
|
|-- task/                           the to-do list and its database
|   |-- TaskService.java            the rules, such as "a title must not be blank"
|   |-- TaskRepository.java         reads and writes the database
|   |-- Task.java                   one row in the tasks table
|   `-- TaskView, TaskSummary, TaskUpdate, TaskStatus, TaskPriority, TaskNotFoundException
|
`-- config/                         general setup and security
    |-- AppConfig.java              the clock and the sample tasks
    |-- McpEndpointSecurityFilter.java   checks the key in HTTP mode
    |-- McpSecurityConfig.java      turns that check on
    `-- McpSecurityProperties.java  the security settings
```

**The main idea:** the `mcp` folder is a thin layer. Its methods pass the call to a service class, and the service
does the real work. The service classes know nothing about Claude, so you can test them and reuse them elsewhere.

**Start reading here:**

1. `FileTools.java`: what a tool looks like
2. `FileService.java`: the real work, explained step by step
3. `ToolLog.java`: how each call is logged

Every main class has comments that explain what it does and why.

## Follow one request through the code

You type: **"Use process-files to read test-note.txt"**

1. **Claude** sees a tool called `read_file` and reads its description. It decides to call it with
   `path = "test-note.txt"`.
2. **Spring AI** receives the request and calls `readFile("test-note.txt")` in `FileTools`.
3. **`FileTools`** passes the work to `ToolLog`, which starts a timer.
4. **`FileService`** joins the path to your shared folder, checks that the file is really inside it, checks its
   size, and reads it.
5. **`ToolLog`** writes a line such as `read_file OK 2 ms | path=test-note.txt`.
6. **Spring AI** sends the text back to Claude.
7. **Claude** shows you the answer.

**What if the file does not exist?** `FileService` throws an exception with a helpful message: `No file 'abc.txt'.
Call list_files to see what is available.` Spring AI sends that message to Claude, which can then look at the list
and try again. That is why good error messages matter.

**What if someone asks for `../../passwords.txt`?** `FileService` works out the full path, sees that it is outside
the shared folder, and refuses.

## Add your own tool

As an example, here is a tool that counts the words in a file.

**1. Add the work to `FileService.java`:**

```java
public int countWords(String path) {
    String text = read(path).strip();
    return text.isEmpty() ? 0 : text.split("\\s+").length;
}
```

It uses the existing `read` method, so all the safety checks still apply.

**2. Add the tool to `FileTools.java`:**

```java
@McpTool(name = "count_words", title = "Count words",
        description = "Count the words in a text file in the user's shared folder.",
        annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false))
public String countWords(@McpToolParam(description = "File path, e.g. notes.txt") String path) {
    return toolLog.run("count_words", "path=" + path, () -> files.countWords(path) + " words");
}
```

**3. Update the test.** `McpServerIntegrationTest` checks the exact list of tools, so add `"count_words"` to the
list in `advertisesToolsResourcesAndPrompts`. Otherwise the build fails.

**4. Test it.** Run the server and `TryServer` from Eclipse. Your tool should appear under `Tools:`.

**5. Use it in Claude.** Build the jar, quit Claude Desktop, copy the new jar, and open Claude again. Then ask:
"How many words are in test-note.txt?"

### Tips for good tools

- **Write a clear description.** Claude uses it to decide when to call the tool. "Count the words in a text file" is
  good. "Processes data" is not.
- **Use only letters, numbers, `_` and `-` in names**, such as `count_words`.
- **Make one tool do one job.**
- **Mark optional inputs** with `required = false`. The method receives `null` if Claude leaves them out.
- **Explain errors.** Say what went wrong and what to do next.
- **Be careful with tools that change things.** Check the inputs, and set `destructiveHint = true` if data can be
  lost.
- **Never use `System.out.println`.** In stdio mode, Claude reads everything the app prints as a message, so extra
  text breaks the connection. Use a logger.

## Tools, resources and prompts

An MCP server can offer three kinds of things:

- **Tools** are actions. **Claude** decides when to use them. This project has eight.
- **Resources** are read-only data with an address. **You** attach them to a chat, if your app supports it. This
  project has two:
  - `tasks://open`: all unfinished tasks
  - `tasks://task/{id}`: one task
- **Prompts** are ready-made messages. **You** pick them from a menu, if your app supports it. This project has two:
  - `plan_my_day`: plans your day from the open tasks
  - `break_down_task`: splits a task into smaller steps

Most servers need only tools, so start there.

## The two settings files

Both are in `src/main/resources`:

- **`application.yml`** has the main settings: the shared folder, the database and the web server. It is always used.
- **`application-stdio.yml`** has the extra settings for Claude Desktop. It turns the web server off, stops the app
  from printing anything, and sends the log to a file. It is used only with `--spring.profiles.active=stdio`.

## Where each library is used

| Library | Used in | For |
|---|---|---|
| Spring Boot | `McpTaskServerApplication`, `AppConfig`, `FileProperties`, `McpSecurityProperties` | Starting the app, and reading the settings from `application.yml` |
| Spring AI MCP Server | `FileTools`, `TaskTools`, `TaskResources`, `TaskPrompts` | Turning Java methods into tools, resources and prompts, with annotations such as `@McpTool` |
| MCP Java SDK | `TaskPrompts`, `TryServer`, `McpServerIntegrationTest` | The MCP messages, and the client that tests the server. Comes with Spring AI. |
| Spring Web MVC | `McpEndpointSecurityFilter`, `McpSecurityConfig` | The web server in HTTP mode, and checking the key |
| Spring Data JPA | `Task`, `TaskRepository`, `TaskService` | Saving and finding tasks |
| H2 | No code needed | The database, set in `application.yml` |
| H2 Console | No code needed | The database page at `/h2-console` |
| Jackson | `TaskResources` | Turning tasks into JSON |
| SLF4J, Logback | `ToolLog` | Writing the log |
| JUnit, AssertJ, Spring Boot Test | `src/test` | The automated tests |

---

Next: [Business use case](business-use-case.md)
