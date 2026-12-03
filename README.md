# OrgMate

*Submit, verify, and track membership fee payments in one place.*

## About the Project

OrgMate is a membership and fee management system for the CICS student organizations (CICS-SC, ACCESS, IINTESS, and JPCS). Students submit payment tickets with receipts, the Treasurer reviews each one and sets its status, and every change is saved to an audit trail. The Secretary, President, Auditor, and Faculty Adviser each have a dashboard for their own records and reports.

It is built with Java and Object-Oriented Programming principles, with PostgreSQL (Supabase) accessed through JDBC, BCrypt password hashing, and Maven. It has both a console interface and a web interface.

## Project Objectives

- Let students register and log in with their SR Code.
- Accept membership fee payments through GCash, Maya, Bank Transfer, or Cash, with a receipt.
- Let the Treasurer review each payment and mark it under review, reflected, rejected, or needing an update.
- Record every action on a payment ticket in an audit trail.
- Give each officer role its own tools for member records and reports.
- Give faculty advisers view-only access to payment logs and the ability to post remarks.

UI designs from our wireframes in `docs/Ui-wireframe`:

<table>
  <tr>
    <td align="center"><b>Home / Landing</b><br><img src="docs/Ui-wireframe/home.png" alt="Home / Landing"></td>
    <td align="center"><b>Login</b><br><img src="docs/Ui-wireframe/login.png" alt="Login"></td>
  </tr>
</table>

<p align="center"><b>Student: Payment History</b><br>
<img src="docs/Ui-wireframe/student-payment-history.png" alt="Student: Payment History" width="640"></p>

<p align="center"><b>Treasurer: Review Tickets</b><br>
<img src="docs/Ui-wireframe/treasurer-review-tickets.png" alt="Treasurer: Review Tickets" width="640"></p>

<p align="center"><b>Auditor: Review Transactions</b><br>
<img src="docs/Ui-wireframe/auditor-review-transactions.png" alt="Auditor: Review Transactions" width="640"></p>

<p align="center"><b>President: Overall Summary</b><br>
<img src="docs/Ui-wireframe/president-overall-summary.png" alt="President: Overall Summary" width="640"></p>

## Project Structure

OrgMate separates its Java source code, web frontend, and documentation. The following is the structure of the project files and classes.

```text
OrgMate/
├── pom.xml
├── .gitignore
├── README.md
├── public/
│   └── index.html
├── src/main/java/src/
│   ├── Main.java
│   ├── DatabaseConnection.java
│   ├── authentication/
│   │   └── Auth.java
│   ├── model/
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
│   ├── services/
│   │   ├── AccountStorage.java
│   │   ├── FacultyAccountStorage.java
│   │   ├── StudentRosterStorage.java
│   │   ├── PaymentStorage.java
│   │   └── MembershipFeeCalculator.java
│   ├── ui/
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
│   └── web/
│       └── ApiServer.java
└── docs/
    ├── OrgMate-Proposal-javarice.pdf
    ├── Ui-wireframe/
    └── diagrams/
```

## Technologies Used

| Technology | Purpose |
| --- | --- |
| Java 21 | Main programming language used to develop the application. |
| Maven | Manages the project build configuration and dependencies through `pom.xml`. |
| PostgreSQL (Supabase) | Stores accounts, the student roster, payment tickets, and audit logs. |
| PostgreSQL JDBC Driver | Connects the Java application to the database. |
| jBCrypt | Hashes passwords before they are stored. |
| dotenv-java | Reads database credentials from the `.env` file. |
| com.sun.net.httpserver | Provides the built-in HTTP server for the web app. |
| HTML | Provides the web frontend in `public/index.html`. |
| Git and GitHub | Support version control and collaborative project development. |

## How to Run the Program

### Prerequisites

Before running OrgMate, make sure you have:

- A Java Development Kit (JDK) 21 or higher.
- Apache Maven installed, or a Java IDE with Maven support.
- The OrgMate project folder, including its `pom.xml`.
- A PostgreSQL database (the project is set up for Supabase, and the connection requires SSL).
- A `.env` file with your database credentials.

### Steps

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

5. Or run the web app, then open <http://localhost:8080>. The port defaults to 8080; pass a different port as an argument to change it.

   ```bash
   mvn compile exec:java -Dexec.mainClass=src.web.ApiServer
   ```

## Project Limitations

The following are practical limitations of the current version of the program:

- OrgMate records and verifies payments submitted by students. It does not process real transactions through GCash, Maya, or a bank.
- The Treasurer checks receipts manually, so the accuracy of verification depends on the reviewer.
- The application needs a PostgreSQL database and a `.env` file with valid credentials before it can run.
- Membership fee calculation currently supports only the BSCS and BSIT programs.
- In the console app, receipts are provided as a file path on the same computer.

## Future Improvements

The following enhancements may be considered for future versions of OrgMate:

- Connect to real payment channels (GCash, Maya, and bank transfer) so payments can be confirmed automatically instead of by manual receipt checking.
- Add notifications that tell students when their ticket status changes.
- Support more programs and organizations beyond BSCS and BSIT.
- Add exporting of membership and payment reports.
- Let students upload receipts directly in the console app instead of typing a file path.
- Improve the web interface and make tickets easier to browse and search.

## Team Members and Contributions

The following contributions are based on the project deliverables.

| Team Member | Assigned Contribution |
| --- | --- |
| Joshua ([@joshuazamora130-cpu](https://github.com/joshuazamora130-cpu)) | Project proposal, ERD, the Officer, President, Secretary, Adviser, and GCashPayment classes, and backend and frontend development. |
| Jay-Z | Project proposal, use case diagram, and the RegularStudent, Treasurer, Auditor, and MayaPayment classes. |
| Venice | Project proposal, system flowchart, the Student, Payment, BankPayment, and CashPayment classes, and backend and frontend development. |

## Acknowledgment

We would like to thank our instructor for the help and guidance throughout OrgMate's development. We also thank our university and the CICS student organizations whose real membership process inspired this project.

Lastly, we are grateful to every member of the OrgMate team for their work in planning, programming, testing, and documentation.

## Thank You

Thank you for checking out OrgMate. We built it to make organization life a little easier for students, officers, and advisers alike. If you have feedback or ideas, we'd love to hear them.
