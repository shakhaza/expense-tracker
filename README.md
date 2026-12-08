# Expense Tracker (RK2 project)

## Topic and purpose

Expense Tracker is a small web application for a person who wants to record everyday
expenses and see where the money goes. The user adds expenses (description, amount, date,
category) in the browser, and the application shows the total spending for each category.

- **User:** a student or any person who tracks personal spending.
- **Data:** expenses and categories. Only fictional data is used.
- **Stack:** HTML/CSS/JavaScript page → Spring Boot REST API → PostgreSQL (Spring Data JPA).

## Team members and contributions

> TODO: replace the placeholders with the real names and with what each member really did.

| Member | Area | Contribution |
|--------|------|--------------|
| Full name 1 | Frontend and visualization | Page layout and styles (`index.html`, `style.css`), forms and table, `fetch` requests and messages in `script.js`, summary chart |
| Full name 2 | Backend and database | Controllers, services, server-side validation and status codes, entities, repositories, relationship, PostgreSQL setup, summary endpoint |

Testing and the README: both members.

## Prerequisites

- JDK 17 or later
- PostgreSQL (tested with version 16), installed locally or started in Docker
- A web browser

## PostgreSQL setup

Use one of the two options.

### Option A: local PostgreSQL

Create an empty database named `expense_db` in pgAdmin or psql:

```sql
CREATE DATABASE expense_db;
```

### Option B: PostgreSQL in Docker (optional)

Copy `docker.local.env.example` to a new file named `docker.local.env` and replace the
placeholders with your own username and password. `docker.local.env` is listed in
`.gitignore`, do not commit it.

```bash
docker volume create expense_pgdata
```

```bash
docker run -d --name expense-postgres --env-file docker.local.env -p 127.0.0.1:5434:5432 -v expense_pgdata:/var/lib/postgresql/data postgres:16
```

The container port 5432 is published on port 5434 of this computer. The volume
`expense_pgdata` keeps the database files, so the data stays when the container is
stopped (`docker stop expense-postgres`) and started again (`docker start expense-postgres`).
With this option also set `DB_URL` (see below).

In both options the tables `categories` and `expenses` are created automatically when the
application starts (`spring.jpa.hibernate.ddl-auto=update`).

## Environment variables

Passwords are not stored in the repository. The application reads the database settings
from environment variables:

| Variable | Required | Meaning |
|----------|----------|---------|
| `DB_USER` | yes | PostgreSQL username |
| `DB_PASSWORD` | yes | PostgreSQL password |
| `DB_URL` | no | JDBC URL. Default: `jdbc:postgresql://localhost:5432/expense_db`. For the Docker option use `jdbc:postgresql://localhost:5434/expense_db` |

## How to run

Linux / macOS:

```bash
export DB_USER=your_user
export DB_PASSWORD=your_password
./gradlew bootRun
```

Windows PowerShell:

```powershell
$env:DB_USER="your_user"
$env:DB_PASSWORD="your_password"
.\gradlew.bat bootRun
```

IntelliJ IDEA: Run → Edit Configurations → Environment variables:
`DB_USER=your_user;DB_PASSWORD=your_password`

Then open http://localhost:8080 in the browser. Add a category first, then add expenses.

## Data model and relationship

Two related entities, each mapped to its own table:

```
categories                      expenses
----------                      --------
id    (primary key)   1 ---- *  id           (primary key)
name  (unique)                  description
                                amount       numeric(12,2)
                                expense_date
                                category_id  (foreign key -> categories.id)
```

- **Primary keys:** `categories.id` and `expenses.id`. The database generates them
  (`@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`).
- **Foreign key:** `expenses.category_id` refers to `categories.id`.
- **Relationship:** one category has many expenses, each expense belongs to exactly one
  category. In the code it is `@ManyToOne` + `@JoinColumn(name = "category_id")` in `Expense`.
- Because of the foreign key, a category that is used by expenses cannot be deleted
  (the API answers 409).

SQL to see the related rows:

```sql
SELECT e.id, e.description, e.amount, e.expense_date, c.name AS category
FROM expenses e JOIN categories c ON c.id = e.category_id;
```

## API endpoints

Expenses (main resource, full CRUD):

| Method | URL | What it does | Status codes |
|--------|-----|--------------|--------------|
| GET | `/api/expenses` | Returns all expenses, newest first | 200 |
| GET | `/api/expenses/{id}` | Returns one expense | 200, 404 |
| POST | `/api/expenses` | Creates an expense | 201, 400 |
| PUT | `/api/expenses/{id}` | Replaces the fields of an expense | 200, 400, 404 |
| DELETE | `/api/expenses/{id}` | Deletes an expense | 204, 404 |
| GET | `/api/expenses/summary` | Returns the total amount for each category | 200 |

Categories:

| Method | URL | What it does | Status codes |
|--------|-----|--------------|--------------|
| GET | `/api/categories` | Returns all categories | 200 |
| POST | `/api/categories` | Creates a category | 201, 400, 409 (name already exists) |
| PUT | `/api/categories/{id}` | Renames a category | 200, 400, 404, 409 (name already exists) |
| DELETE | `/api/categories/{id}` | Deletes a category | 204, 404, 409 (category has expenses) |

Errors are returned as JSON with a message, for example
`{"message": "Amount must be greater than 0"}`.

### Sample requests

`POST /api/categories` (the same body is used for `PUT /api/categories/1`)

```json
{ "name": "Food" }
```

Response `201`: `{"id":1,"name":"Food"}`

`POST /api/expenses` (the same body is used for `PUT /api/expenses/1`)

```json
{
  "description": "Lunch",
  "amount": 2500,
  "date": "2026-11-28",
  "categoryId": 1
}
```

Response `201`:

```json
{"amount":2500.00,"category":{"id":1,"name":"Food"},"date":"2026-11-28","description":"Lunch","id":1}
```

`GET /api/expenses/summary`

```json
[{"category":"Food","total":9900.25},{"category":"Transport","total":1000.50}]
```

## Data processing and visualization

- **What is calculated:** the total amount of money spent in each category.
  The server takes all expenses and adds up their amounts by category
  (`ExpenseService.getTotalsByCategory`, endpoint `GET /api/expenses/summary`).
- **How it is shown:** the page draws a bar chart "Spending by category". Each bar shows the
  category total and its share (%) of all spending. Above the chart the page shows the total
  spent and the number of expenses.
- The summary is loaded again after every add, edit and delete, so it always matches the table.

The same totals can be checked directly in the database:

```sql
SELECT c.name AS category, SUM(e.amount) AS total
FROM expenses e JOIN categories c ON c.id = e.category_id
GROUP BY c.name;
```

## Validation, error handling and security

- **Server-side validation** (`ExpenseService.validate`, `CategoryService.validate`):
  description and category name must not be blank or too long; amount must be greater than 0,
  not greater than 1,000,000,000 and have at most 2 decimal places; date is required;
  the category must exist. Invalid data returns 400 and nothing is saved.
- **Client-side checks:** the page checks the form before sending a request and shows a message.
- **Error handling on the page:** every request checks `response.ok`. Server errors
  (400, 404, 409, 500) and an unavailable backend are shown as a readable message.
- **Security:** no passwords or tokens in the repository (environment variables, `docker.local.env`
  is ignored by Git); text typed by the user is rendered with `textContent`, so HTML is not executed;
  the database is accessed only through Spring Data JPA (no SQL built from user input).
- The application has no login. It is meant for local use with fictional data.

## Project structure

```
src/main/java/kz/iitu/expenses/
  ExpenseTrackerApplication.java   main class
  controller/                      ExpenseController, CategoryController: HTTP requests and status codes
  service/                         ExpenseService, CategoryService: validation, operations, summary
  repository/                      ExpenseRepository, CategoryRepository: Spring Data JPA
  model/                           Expense, Category (entities), request records, CategoryTotal
src/main/resources/
  application.properties           database settings (placeholders only)
  static/                          index.html, style.css, script.js (frontend)
```

Request flow: browser (`script.js`, `fetch`) → controller → service → repository → PostgreSQL.

## Sources and assistance

> TODO: check this section against the course rules and complete it honestly before submission.

- Course laboratory works 6–9 (Event Registration API): the project structure and the
  controller → service → repository approach were reused and adapted to the new topic.
- Documentation: Spring Boot, Spring Data JPA, MDN Web Docs (`fetch`, DOM).
- AI assistance: an AI coding assistant was used to help write and test the code.
  Describe here how it was used, as required by the instructor.
