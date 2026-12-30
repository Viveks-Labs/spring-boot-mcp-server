# Security Policy

[Back to the main page](README.md)

## Supported versions

Only the latest version on the `main` branch receives security fixes.

## Report a security problem

**Please do not report security problems in a public issue.** That would tell others about the problem before it is
fixed.

Report it privately instead:

1. Open the **Security** tab of this repository on GitHub.
2. Click **Report a vulnerability**.
3. Describe what you found, how to repeat it, and what someone could do with it.

Do not include real passwords, keys or personal information.

We will reply as soon as we can, and tell you when the problem is fixed. This is a small project, so please allow some
time.

## Examples of security problems

- A way to read files outside the shared folder
- A way to use the server from another machine without the key
- Passwords, keys or file contents written to the log

## Using this project safely

This is a learning project. Before using it with real data:

- Share only a folder made for this purpose, never a whole drive.
- Keep the default address `127.0.0.1` unless other machines need to connect.
- If they do, set a long random key and use HTTPS. See [Remote connectivity](docs/remote-connectivity.md).
- Turn off the H2 Console with `H2_CONSOLE_ENABLED=false` outside development.
