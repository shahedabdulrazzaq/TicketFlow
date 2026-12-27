# TicketFlow

Campus IT Helpdesk & Support Ticketing System (Topic T03)
Course: CS 302 Advanced Java Programming

A Java client-server desktop application for managing IT support tickets
(hardware/software), with concurrent technician assignment and a JDBC database.

## Team Members

| Name | Student ID | Role |
|------|-----------|------|
| رغد أحمد ابومنيار | 2231807344 | Database & JDBC |
| شهد عبدالرزاق أبوكراع | 2231809374 | OOP, Exceptions & Logging |
| رزان أبوعجيلة شعبان الطويري | 2231805976 | Networking & Concurrency |
| تقوى حسين الفيتوري | 2221805222 | GUI, Client & QA |
## Features

- OOP hierarchy: `SupportTicket` > `HardwareTicket`, `SoftwareTicket`
- Ticket status flow: OPEN > ASSIGNED > IN_PROGRESS > RESOLVED > CLOSED
- Multithreaded TCP server handling concurrent clients
- Thread-safe collections and atomic technician assignment
- JDBC with PreparedStatement and transactions
- Swing GUI client
- Custom exceptions: `InvalidTicketException`, `InvalidStatusTransitionException`, `TicketAlreadyClaimedException`, `TechnicianBusyException`
- File logging via `java.util.logging` (`logs/app.log`)

## Project Structure

```
TicketFlow/
├── sql/schema.sql
├── logs/
└── src/main/java/com/helpdesk/
    ├── exceptions/
    ├── model/
    ├── util/        (AppLogger)
    └── Main.java
```

## Requirements

- JDK 21 or later
- <MySQL / PostgreSQL / SQLite> + JDBC driver

## Database Setup

1. Create the database: `CREATE DATABASE ticketflow;`
2. Run `sql/schema.sql`
3. Set the DB URL, user and password in `<config file>`

## How to Run

1. Start the server
2. Start one or more clients

## Git Workflow

Each member works on a `feature/*` branch and opens a Pull Request into `dev`.