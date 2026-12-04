# ☕ OrgMate

💸 Membership fee management for the CICS student organizations

## ✎ About the Project

**OrgMate** is a Java-based system for managing membership fees of the CICS student organizations:

`🏛 CICS-SC` `💻 ACCESS` `🎓 IINTESS` `🌐 JPCS`

Collecting membership fees by hand is slow and hard to track: receipts get lost, payments are difficult to verify, and nobody can easily see who has already paid. OrgMate brings the whole process into one place, from the moment a student pays to the moment an officer reports on it.

### 🎯 What It Does

- 🎫 **Payment tickets:** students submit a ticket for each payment, with the amount, payment method, reference number, and a receipt.
- 💳 **Multiple payment methods:** payments can be made through GCash, Maya, bank transfer, or cash.
- 🧾 **Treasurer review:** the Treasurer checks each receipt and moves the ticket through its statuses, such as Submitted, Under Review, Reflected, Rejected, or Needs Update, and can leave a note for the student.
- 🔍 **Audit trail:** every submission and status change is saved with who made it and when, so records can always be traced back.
- 📊 **Dashboards and reports:** officers and the faculty adviser each get a dashboard for their own records and reports.
- 🔒 **Secure accounts:** passwords are hashed before they are stored, and each role only sees the tools it needs.

### 👥 Who Uses It

| 👤 Role | 🛠 What they do |
|---|---|
| 🎓 **Student** | Signs up, submits payment tickets with receipts, and checks the status of each payment in their payment history. |
| 💰 **Treasurer** | Reviews receipts and payment details, then verifies, rejects, or requests an update on each ticket. |
| 🕵 **Auditor** | Reads every transaction and its audit history, and checks that generated reports are accurate. |
| 👑 **President** | Views the overall summary, membership report, payment collection, and officer information. |
| 📝 **Secretary** | Keeps the membership records of the organization. |
| 🧑‍🏫 **Adviser** | Monitors the organization's records and reports as the faculty adviser. |

| 🏠 Home / Landing | 🔐 Login |
|---|---|
| ![Home](docs/screenshots/home.png) | ![Login](docs/screenshots/login.png) |

### 🎓 Student: Payment History

![Student: Payment History](docs/screenshots/student-payment-history.png)

### 💰 Treasurer: Review Tickets

![Treasurer: Review Tickets](docs/screenshots/treasurer-review-tickets.png)

### 🕵 Auditor: Review Transactions

![Auditor: Review Transactions](docs/screenshots/auditor-review-transactions.png)

### 👑 President: Overall Summary

![President: Overall Summary](docs/screenshots/president-overall-summary.png)

## ⌂ Project Structure

OrgMate separates its Java source code, web frontend, and documentation. The following is the structure of the project files and classes.

```text
OrgMate/
├── 📄 pom.xml
├── 🙈 .gitignore
├── 📘 README.md
├── 🌐 public/
│   └── index.html
├── ☕ src/main/java/src/
│   ├── Main.java
│   ├── DatabaseConnection.java
│   ├── 🔑 authentication/
│   │   └── Auth.java
│   ├── 🧩 model/
│   │   ├── Student.java
│   │   ├── RegularStudent.java
│   │   ├── ImportedStudent.java
│   │   ├── Officer.java
│   │   ├── President.java
│   │   ├── Secretary.java
│   │   ├── Treasurer.java
│   │   ├── Auditor.java
│   │   ├── Adviser.java
│   │   ├── Account.java
│   │   ├── FacultyAccount.java
│   │   ├── Payment.java
│   │   ├── GCashPayment.java
│   │   ├── MayaPayment.java
│   │   ├── BankPayment.java
│   │   ├── CashPayment.java
│   │   ├── PaymentTicket.java
│   │   └── PaymentAuditLog.java
│   ├── 🛠 services/
│   │   ├── AccountStorage.java
│   │   ├── FacultyAccountStorage.java
│   │   ├── StudentRosterStorage.java
│   │   ├── PaymentStorage.java
│   │   └── MembershipFeeCalculator.java
│   ├── 🖥 ui/
│   │   ├── Login.java
│   │   ├── SignUp.java
│   │   ├── StudentDashboard.java
│   │   ├── PaymentSubmission.java
│   │   ├── PaymentHistory.java
│   │   ├── PresidentDashboard.java
│   │   ├── SecretaryDashboard.java
│   │   ├── TreasurerDashboard.java
│   │   ├── AuditorDashboard.java
│   │   └── AdviserDashboard.java
│   └── 🌍 web/
│       └── ApiServer.java
└── 📚 docs/
    ├── OrgMate-Proposal-javarice.pdf
    ├── Ui-wireframe/
    ├── diagrams/
    └── screenshots/
```

## ⚙ Technologies Used

| 🧰 Technology | 🎯 Purpose |
|---|---|
| ☕ **Java 21** | Main programming language used to develop the application. |
| 📦 **Maven** | Manages the project build configuration and dependencies through `pom.xml`. |
| 🐘 **PostgreSQL (Supabase)** | Stores accounts, the student roster, payment tickets, and audit logs. |
| 🔌 **PostgreSQL JDBC Driver** | Connects the Java application to the database. |
| 🔒 **jBCrypt** | Hashes passwords before they are stored. |
| 🔐 **dotenv-java** | Reads database credentials from the `.env` file. |
| 🌐 **com.sun.net.httpserver** | Provides the built-in HTTP server for the web app. |
| 🎨 **HTML** | Provides the web frontend in `public/index.html`. |
| 🐙 **Git and GitHub** | Support version control and collaborative project development. |

## ✔ How to Run the Program

### 📋 Prerequisites

Before running OrgMate, make sure you have:

- ☕ A Java Development Kit (JDK) 21 or higher.
- 📦 Apache Maven installed, or a Java IDE with Maven support.
- 📁 The OrgMate project folder, including its `pom.xml`.
- 🐘 A PostgreSQL database (the project is set up for Supabase, and the connection requires SSL).
- 🔑 A `.env` file with your database credentials.

### 🚀 Steps

1. Clone the repository.

   ```bash
   git clone https://github.com/joshuazamora130-cpu/OrgMate.git
   cd OrgMate
   ```

2. Create a `.env` file in the project root (it is git-ignored).

   ```env
   DB_HOST=your-db-host
   DB_PORT=5432
   DB_NAME=postgres
   DB_USER=your-db-user
   DB_PASSWORD=your-db-password
   ```

3. Check the database connection.

   ```bash
   mvn compile exec:java -Dexec.mainClass=src.DatabaseConnection
   ```

4. Run the console app.

   ```bash
   mvn compile exec:java -Dexec.mainClass=src.Main
   ```

5. Or run the web app, then open http://localhost:8080.

   ```bash
   mvn compile exec:java -Dexec.mainClass=src.web.ApiServer
   ```

> **TIP:** The port defaults to `8080`; pass a different port as an argument to change it.

## ★ Team Members and Roles

The following roles and contributions are based on the project deliverables.

| 👤 Team Member | 🎭 Role | 🛠 What They Did |
|---|---|---|
| **Joshua** ([@joshuazamora130-cpu](https://github.com/joshuazamora130-cpu)) | 💻 Backend and Frontend Developer · 🗄 ERD Designer | 📝 Project proposal<br>🗄 ERD<br>🧩 `Officer`, `President`, `Secretary`, `Adviser`, and `GCashPayment` classes<br>💻 Backend and frontend development |
| **Jay-Z** | 🧩 Model Developer · 📐 Use Case and UML Class Diagram Designer | 📝 Project proposal<br>📐 Use case diagram and UML class diagram<br>🧩 `RegularStudent`, `Treasurer`, `Auditor`, and `MayaPayment` classes |
| **Venice** | 💻 Backend and Frontend Developer · 🔀 System Flowchart Designer | 📝 Project proposal<br>🔀 System flowchart<br>🧩 `Student`, `Payment`, `BankPayment`, and `CashPayment` classes<br>💻 Backend and frontend development |

## ♥ Acknowledgment

We would like to thank our instructor for the help and guidance throughout OrgMate's development. We also thank our university and the CICS student organizations whose real membership process inspired this project.

Lastly, we are grateful to every member of the OrgMate team for their work in planning, programming, testing, and documentation.

## ✦ Thank You

Thank you for checking out OrgMate. We built it to make organization life a little easier for students, officers, and advisers alike. If you have feedback or ideas, we'd love to hear them. 💙

☕ Made with Java and a lot of coffee.
