# Business use case

This page describes a real business problem and how an MCP server can solve it. It is a design to build towards: the
report tools described here are **not** part of this project yet.

[Back to the main page](../README.md) | Previous: [Code guide](code-guide.md) | Next:
[Remote connectivity](remote-connectivity.md)

## Summary

- Only machine B can access the database. No other machine can.
- B runs a remote MCP server with a few approved report tools.
- Claude on the other machines uses B's MCP server to get data and writes a report from the user's
  prompt.

This is a valid and common use case. B acts as a controlled gateway: people get answers from the
database without getting access to the database itself.

## Example: sales reports on request

**Company:** a retailer whose sales database can be reached only from server B.

**Problem:** managers need reports but cannot access the database. They ask IT, who write the SQL and
send a spreadsheet, often a day or more later.

**Solution:** managers ask Claude on their own machines and get the report in minutes.

**Who benefits:**

- **Managers** get answers without knowing SQL.
- **IT** handles fewer routine requests.
- **The security team** has one controlled, logged way in.

## How a report is created

A sales manager on machine A1 types:

```
Create a report of November sales by region, compare it with October, and list the top 5 products.
```

1. Claude on A1 picks the tools `sales_by_region` and `top_products`.
2. The request goes to B with the manager's key.
3. B checks the key and runs fixed, read-only SQL.
4. B returns only the results, never the database password or direct access.
5. Claude writes the report with a summary, tables and observations.
6. B logs who asked, for what and when.

## Report tools on B

- **`sales_by_region`** takes a from date and a to date, and returns total sales per region.
- **`top_products`** takes a from date, a to date and how many to list, and returns the best sellers.
- **`overdue_invoices`** takes a minimum number of days overdue, and returns the customer, the amount
  and the days late.

## What makes it safe

- The database accepts connections only from B.
- B uses a read-only database user.
- Claude chooses from fixed tools and cannot run its own SQL.
- Totals are calculated in SQL, not by Claude, so the figures are reliable.
- Each person has their own key, and traffic is encrypted with HTTPS.

## Check before a real rollout

- **Data goes to Claude.** Query results leave your network to be processed. Get approval first, and
  leave out personal or confidential columns.
- **Not everyone should see everything.** If managers may see only their own region, B must enforce
  that. Do not rely on the prompt.
- **Check important reports.** Claude's written conclusions can be wrong even when the figures are
  right.

If everyone needs the same fixed report every week, a scheduled report or dashboard is simpler. This
setup is best when the questions keep changing.

## What this project already has, and what you need to add

**Already there:**

- remote access over HTTP
- a key check
- a log of every tool call
- working examples of tools that read from a database (the to-do tools)

**To add:**

- a connection to your database, set up on B only
- the report tools, in place of the to-do tools
- a separate key for each person, and the person's name in the log
- HTTPS

## How to get there, step by step

1. Get this project working on your own computer. See [Set up on your computer](setup-local.md).
2. Write one report tool against a small sample database. See [Add your own tool](code-guide.md#add-your-own-tool).
3. Run the server on machine B and connect one other machine. See [Remote connectivity](remote-connectivity.md).
4. Add a key for each person, and HTTPS.
5. Get approval, then connect the real database with a read-only user.

---

Next: [Remote connectivity](remote-connectivity.md)
