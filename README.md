# TicketFlow

Campus IT Help Desk & Support Ticketing System (Topic T03)  
Course: ITSE322 Advanced Java Programming

Students and employees open tickets for hardware or software problems. IT technicians claim the tickets
and solve them. It is a desktop client/server application: many clients can work at the same time,
and two technicians can never claim the same ticket.

**Technologies:** Java 17+, TCP sockets, Swing, JDBC, MySQL 8, java.util.logging

## Team members

| Name | Student ID | Role |
|------|-----------|------|
| رغد أحمد ابومنيار | 2231807344 | Database & JDBC |
| شهد عبدالرزاق أبوكراع | 2231809374 | OOP, Exceptions & Logging |
| رزان أبوعجيلة شعبان الطويري | 2231805976 | Networking & Concurrency |
| تقوى حسين الفيتوري | 2221805222 | GUI, Client & QA |

## How it works

```
Client (Swing)  ──┐
                  ├── TCP, port 5000 ──> Server ── JDBC ──> MySQL
Client (Swing)  ──┘
```

| Folder | Content |
|---|---|
| `src/main/java/com/helpdesk/model` | `SupportTicket` with `HardwareTicket` and `SoftwareTicket` |
| `.../exceptions` | Custom exceptions |
| `.../protocol` | Messages between client and server |
| `.../server` | TCP server, client handler, ticket queue and assignment lock |
| `.../dao` | Reads and writes tickets in MySQL |
| `.../client` | Swing windows |
| `.../util` | Logging and database connection |
| `src/test/java` | Concurrency test |
| `database` | SQL script: tables and sample data |
| `docs` | Class diagram and database diagram |

## Run guide

**You need:** JDK 17 or newer, MySQL 8.0.16 or newer, and the
[MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) JAR file (choose "Platform Independent").

### 1. Prepare the database

Run `database/campus_helpdesk.sql` in MySQL Workbench, or in a terminal:

```
mysql -u root -p < database/campus_helpdesk.sql
```

Warning: running the script again deletes all saved data.

### 2. Write your settings

Copy `db.properties.example`, name the copy `db.properties`, and write your MySQL port and password in it.
Without this file the server still runs, but it does not save anything.

### 3. Start the program in IntelliJ IDEA

1. Open the project folder. If `src/main/java` is not blue, right-click it and choose
   **Mark Directory as > Sources Root**.
2. Add the Connector/J JAR: **File > Project Structure > Libraries > + > Java**.
3. Run `HelpDeskServer`. Wait for "Server is listening on port 5000".
4. Run `Main` to open a client. To open several clients, turn on
   **Edit Configurations > Modify options > Allow multiple instances**.

### Or start it from the JAR file

Put `TicketFlow.jar`, `db.properties` and the Connector/J file in one folder.
Rename the Connector/J file to `mysql-connector-j.jar`. Then run:

```
java -jar TicketFlow.jar server
java -jar TicketFlow.jar
```

The first command starts the server. The second opens a client; run it again for each new window.

### 4. Log in

Sample accounts:

| Role | IDs |
|---|---|
| USER | 1, 2 |
| TECHNICIAN | 1, 2, 3 |

The project does not check passwords.

## Rules

- Ticket status: `OPEN` → `ASSIGNED` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`.
  A resolved ticket can go back to `IN_PROGRESS`.
- A technician can have at most 3 active tickets.
- Only the technician who claimed a ticket can change its status.

## Concurrency test

`src/test/java/com/helpdesk/test/ConcurrencyTest.java` starts a real server and connects 50 clients at once.
It does not need MySQL. In IntelliJ, mark `src/test/java` as **Test Sources Root** and run the file.
It checks, among other things:

- 50 technicians claim one ticket together, 100 times: there is always exactly one winner
- 500 tickets are shared by 50 technicians: no ticket is lost or claimed twice
- there is no deadlock

## Logs

Server and client events are written to `logs/app.log`.

## Git workflow

Each member works on a `feature/*` branch and opens a Pull Request into `dev`.
