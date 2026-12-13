# InsureX — Insurance Management System

A desktop **Insurance Management System** built in **Java (Swing + JDBC)** backed by the embedded **H2** relational database. InsureX replaces paper agency registers with a searchable, validated, multi-threaded desktop application featuring live SQL analytics, CSV import/export, binary database backup, and asynchronous audit logging.

---

## Objectives
- Replace manual paper/spreadsheet tracking with a structured, persistent relational database system.
- Provide complete **CRUD** (Create, Read, Update, Delete) operations across **Customers**, **Policies**, and **Claims**.
- Enforce strict input validation and insurance business rules before any invalid data reaches the database.
- Keep the Swing UI responsive by executing database and file I/O operations off the Event Dispatch Thread (EDT).
- Support portable data exchange (**CSV Import/Export**) and **binary database backups**.

---

## Features
- **Dashboard (`DashboardPanel`)**:
  - 6 live SQL aggregate KPI cards (*Total Customers*, *Active Policies*, *Total Coverage*, *Yearly Premium*, *Pending Claims*, *Approved Claims*).
  - Custom `Graphics2D` rounded bar chart (*Policies by type*).
  - **Summary Matrix** dialog displaying a 2D `Object[][]` report grouped by policy type.
  - **Backup DB** button creating a byte-for-byte backup (`data/insurex-backup.mv.db`) and metadata file (`data/backup.properties`).
- **Customers, Policies & Claims Screens (`CustomerPanel`, `PolicyPanel`, `ClaimPanel`)**:
  - Live keyword search (`LIKE` SQL queries), column header sorting (`TableRowSorter`), and click-row-to-edit forms.
  - **Export CSV** & **Import CSV** with `JFileChooser`, `StreamTokenizer` parsing, and row-level validation.
  - Color-coded `Status` badges (*Active/Approved* green, *Pending* orange, *Expired/Rejected/Cancelled* red).
- **Business Rules**:
  - Claim amount cannot exceed the policy's coverage.
  - New claims can only be filed against **Active** policies.
  - Policy end date must be after start date.
  - Customer phone must be 10 digits, email must match valid format, and DOB must be in the past.
  - Deleting a customer cascades (`ON DELETE CASCADE`) to their policies and claims after user confirmation.
- **Project Info Tab (`InfoPanel`)**: Built-in documentation tab summarizing objectives, functionality, architecture, and future scope.

---

## System Architecture

```text
src/com/insurex/
├── Main.java                 # EDT startup, DB initialization, global styling
├── db/Database.java          # H2 JDBC connection, DDL schema, seed data, scalar() helper
├── model/                    # Immutable Java records (Customer, Policy, Claim)
├── dao/                      # SQL & PreparedStatement DAOs (CustomerDao, PolicyDao, ClaimDao)
├── service/                  # Concurrency & I/O services
│   ├── ActivityLogger.java   # Producer-consumer audit logger (Thread, wait/notifyAll, StringBuffer)
│   ├── CsvService.java       # CSV export/import (FileWriter/FileReader, StreamTokenizer, StringBuilder)
│   └── BackupService.java    # Binary DB backup (FileInputStream/FileOutputStream)
└── ui/                       # Swing screens (MainFrame, DashboardPanel, generic CrudPanel<D>,
                              # CustomerPanel, PolicyPanel, ClaimPanel, InfoPanel, Ui, Validator, Refreshable)

test/com/insurex/
└── ProjectTestRunner.java    # Standalone unit & integration test suite
```

### Database Schema (H2 Embedded)
- `customers` (`id` PK, `name`, `phone`, `email`, `address`, `dob`)
- `policies` (`id` PK, `customer_id` FK -> `customers.id ON DELETE CASCADE`, `policy_type`, `premium`, `coverage`, `start_date`, `end_date`, `status`)
- `claims` (`id` PK, `policy_id` FK -> `policies.id ON DELETE CASCADE`, `claim_date`, `amount`, `reason`, `status`)

---

## Java Concepts Implementation Map

| Concept | Implementation Location |
|---|---|
| **OOP (Inheritance, Abstraction, Polymorphism, Interfaces, Records)** | `CrudPanel<D>`, `CustomerPanel`, `PolicyPanel`, `ClaimPanel`, `Refreshable`, `Customer`, `Policy`, `Claim` |
| **Generics** | `CrudPanel<D>` generic base class, `Ui.combo(T[] items)`, parameterized `List<T>` / `Map<K,V>` |
| **JDBC & PreparedStatement CRUD** | `Database.java`, `CustomerDao.java`, `PolicyDao.java`, `ClaimDao.java` |
| **Multithreading (`SwingWorker`)** | `DashboardPanel.java` (`refresh`, `runBackup`), `CrudPanel.java` (`runWorker`) |
| **Explicit `Thread` / `Runnable` / `synchronized` / `wait()` & `notifyAll()` / `interrupt()`** | `ActivityLogger.java` + graceful shutdown hook in `MainFrame.java` |
| **Character Streams & `StreamTokenizer` (CSV I/O)** | `CsvService.java` (`FileWriter`/`BufferedWriter`, `FileReader`/`BufferedReader`, `StreamTokenizer`) |
| **Byte Streams (`FileInputStream` / `FileOutputStream`)** | `BackupService.java` (`copyBinary`, `backupDatabase`) |
| **`StringBuilder` & `StringBuffer`** | `CsvService.java` (`StringBuilder`), `ActivityLogger.java` (thread-safe `StringBuffer`) |
| **2D Arrays (`String[][]` / `Object[][]`)** | `CrudPanel.rowsToMatrix()`, `PolicyDao.summaryMatrix()`, `DashboardPanel` Summary Matrix |
| **Lambdas & Streams** | Swing listeners in `MainFrame`/`CrudPanel`, `DashboardPanel` `BarChart` (`stream().mapToInt(...).max()`) |
| **Exception Handling & Validation** | `Validator.java`, `CrudPanel.runWorker(...)`, panel business rules |

---

## Setup & Run Instructions

### Prerequisites
- **Java JDK 17+** (tested on **JDK 25.0.3**)
- **H2 JDBC Driver** (`lib/h2.jar` — included in repository)

### Run the Application
- **Windows (Command Prompt / PowerShell):**
  ```powershell
  .\run.bat
  ```
- **Git Bash / Linux / macOS:**
  ```bash
  ./run.sh
  ```
- **Direct `java` command (after compiling into `bin/`):**
  ```powershell
  & "C:\Program Files\Java\jdk-25.0.3\bin\java.exe" -cp "bin;lib\h2.jar" com.insurex.Main
  ```

### Run the Test Suite
- **Windows:**
  ```powershell
  .\run-tests.bat
  ```
- **Git Bash / Linux / macOS:**
  ```bash
  ./run-tests.sh
  ```
