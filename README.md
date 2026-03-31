# Smart Library Circulation & Automation System

The **Smart Library Circulation & Automation System (SLCAS)** is a plain-Java Swing desktop application I built for a university library. I designed it to manage library items, user accounts, borrowing and returning workflows, reservation queues, reports, and JSON-based persistence in one interactive system.

What I especially wanted to show in this project is how **data structures and algorithms** can be used in a real application. Instead of treating DSA as theory only, I applied `ArrayList`, `Queue`, `Stack`, arrays, searching algorithms, sorting algorithms, and recursion directly inside the library workflow.

## Project Highlights

- I used an abstract `LibraryItem` class with `Book`, `Magazine`, and `Journal` subclasses.
- I used a `Borrowable` interface for circulation behaviour.
- I used `ArrayList` for the main item, user, and transaction collections.
- I used a `Queue` for reservation and waitlist handling.
- I used a `Stack` to support undo for admin operations.
- I used a fixed-size array for the most-accessed-items cache.
- I implemented linear search, binary search, and recursive search.
- I implemented insertion sort and merge sort.
- I built the GUI with Java Swing using tabs, forms, tables, dialogs, menus, and a status bar.
- I added JSON save/load, import/export, and report generation.

## Technologies Used

- Java
- Java Swing
- Object-Oriented Programming
- Data Structures and Algorithms
- JSON file persistence
- Mermaid for the class diagram
- Markdown for documentation

## Project Structure

```text
src/
  model/
  controller/
  gui/
  utils/
  tests/
docs/
  class-diagram.md
  report.md
  screenshots/
data/
```

## Screenshot Showcase

### 1. Dashboard

This screen gives an overview of the whole library system, including summary cards, most borrowed items, overdue users, and category distribution.

![Dashboard Screenshot](docs/screenshots/dashboard.png)

### 2. View Items

This screen shows the catalogue table, item details, and quick filtering for browsing the available library resources.

![View Items Screenshot](docs/screenshots/view-items.png)

### 3. Borrow Workflow

This screen demonstrates the borrowing section, where I can select a borrower, view item availability, and manage reservation queues.

![Borrow Workflow Screenshot](docs/screenshots/borrow-return.png)

### 4. Return Workflow

This screen shows the return process and active loan handling inside the circulation workflow.

![Return Workflow Screenshot](docs/screenshots/return-borrow.png)

### 5. Admin Item Management

This screen shows the admin section for managing library items, including the dynamic fields for different item types like books, magazines, and journals.

![Admin Items Screenshot](docs/screenshots/admin-items.png)

### 6. Admin User Management

This screen shows the user management part of the admin section, where user accounts can be added, updated, or removed.

![Admin Users Screenshot](docs/screenshots/admin-users.png)

### 7. Search and Sort

This screen is one of the most important parts of the project because it showcases the DSA focus. It shows the search options, sorting options, and result table.

![Search and Sort Screenshot](docs/screenshots/search-sort.png)


## Running the Project

If a full JDK is available, run:

```bash
javac -d out $(find src -name "*.java")
java -cp out App
```

The application automatically loads saved data from `data/`. If the files are missing or invalid, it creates sample data so the system can still run.

## Manual Test Harness

To run the manual verification class:

```bash
javac -d out $(find src -name "*.java")
java -cp out tests.ManualTests
```

## Documentation

- Class diagram: [docs/class-diagram.md](docs/class-diagram.md)
- Project report: [docs/report.md](docs/report.md)
- Screenshot files: [docs/screenshots](docs/screenshots)

## Submission Note

This project was built to demonstrate:

- advanced object-oriented programming
- efficient use of data structures
- searching and sorting algorithms
- recursion
- event-driven GUI programming
- persistence and reporting in a complete desktop application
