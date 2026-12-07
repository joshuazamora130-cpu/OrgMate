<div align="center">

#  ━━━ ORGMATE ━━━

### Organization Membership Administration & Transaction Engine

**A centralized membership-fee and payment-tracking system for CICS student organizations.**

[Overview](#-problem-statement) · [Features](#-what-you-can-do) · [User Roles](#-meet-the-users) · [Preview](#-take-a-look-inside) · [Architecture](#-under-the-hood) · [Setup](#-get-started)

<br>

![Java](https://img.shields.io/badge/Java-21-0B5CAD?style=for-the-badge&logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-1976D2?style=for-the-badge&logo=apachemaven&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-2563A6?style=for-the-badge&logo=postgresql&logoColor=white)
![License](https://img.shields.io/badge/Project-Academic%20Project-4C8EDA?style=for-the-badge)

**Built by Team Javarice · CICS · Batangas State University**

</div>

---

## 🧭 Problem Statement

Collecting organization membership fees manually can mean scattered receipts, time-consuming verification, and uncertainty about who has already paid. **OrgMate brings the process into one system**—from a student's payment submission to the officers' records, review, and reporting.

The project supports the CICS student organizations:

`🏛 CICS-SC`　`💻 ACCESS`　`🎓 IINTESS`　`🌐 JPCS`

> 💡 **The idea:** make membership payments easier to submit, easier to verify, and easier to trace.

## ✨ What you can do

<details open>
<summary><strong>🎫 Submit and track payment tickets</strong></summary>

Students can submit a payment ticket with its amount, payment method, reference number, and receipt, then check the ticket's progress through their payment history.
</details>

<details>
<summary><strong>💳 Support multiple payment methods</strong></summary>

OrgMate includes payment types for **GCash, Maya, bank transfer, and cash**.
</details>

<details>
<summary><strong>🧾 Review payments</strong></summary>

The Treasurer reviews payment details and receipts. Tickets can move through statuses including **Submitted, Under Review, Reflected, Rejected,** and **Needs Update**. A note can be provided when an update is needed.
</details>

<details>
<summary><strong>🔍 Keep an audit trail</strong></summary>

Payment submissions and status changes are recorded with information about who performed the action and when it happened.
</details>

<details>
<summary><strong>📊 View role-based records and reports</strong></summary>

Different roles have their own dashboards and responsibilities, helping keep membership and payment information organized.
</details>

<details>
<summary><strong>🔐 Protect account credentials</strong></summary>

The project uses jBCrypt to hash passwords before storage. Access to system functions is organized by user role.
</details>

## 👥 Meet the users

| Role | Their part in the process |
|---|---|
| 🎓 **Student / Member** | Creates an account, submits payment tickets and receipts, and checks payment history and status. |
| 💰 **Treasurer** | Reviews receipts and payment details; verifies, rejects, or requests ticket updates. |
| 🕵️ **Auditor** | Reviews transactions and audit history, and checks report accuracy. |
| 👑 **President** | Views organization summaries, membership reports, payment collection, and officer information. |
| 📝 **Secretary** | Manages membership records and related organization information. |
| 🧑‍🏫 **Faculty Adviser** | Monitors organization records and reports. |

## 🖼️ Take a look inside

The repository includes UI wireframes for the main user journeys. These are **design previews**, not a claim that every screen is a deployed production interface.

### Start here

| Home / Landing | Login |
|---|---|
| ![OrgMate home wireframe](docs/Ui-wireframe/00_home_landing.png) | ![OrgMate login wireframe](docs/Ui-wireframe/01_login_modal.png) |

### Student journey

| Student information | Membership requirements | Payment details |
|---|---|---|
| ![Student information](docs/Ui-wireframe/04_member_student_information.png) | ![Membership fee requirements](docs/Ui-wireframe/05_member_membership_fee_requirements.png) | ![Payment details](docs/Ui-wireframe/06_member_payment_details.png) |

| Review payment | Payment history | Ticket details |
|---|---|---|
| ![Review payment](docs/Ui-wireframe/07_member_review_payment.png) | ![Payment history](docs/Ui-wireframe/08_member_payment_history.png) | ![Payment ticket details](docs/Ui-wireframe/09_member_payment_ticket_details.png) |

### Officer and adviser views

<details>
<summary><strong>💰 Treasurer screens</strong></summary>

| All payment tickets | Review tickets | Payment report |
|---|---|---|
| ![Treasurer tickets](docs/Ui-wireframe/10_treasurer_all_payment_tickets.png) | ![Treasurer review](docs/Ui-wireframe/12_treasurer_review_tickets.png) | ![Treasurer report](docs/Ui-wireframe/13_treasurer_payment_report.png) |
</details>

<details>
<summary><strong>📝 Secretary screens</strong></summary>

| Register member | Member records | Membership report |
|---|---|---|
| ![Register member](docs/Ui-wireframe/14_secretary_register_member.png) | ![Member records](docs/Ui-wireframe/15_secretary_member_records.png) | ![Membership report](docs/Ui-wireframe/17_secretary_membership_report.png) |
</details>

<details>
<summary><strong>🕵️ Auditor screens</strong></summary>

| Review transactions | Payment report | Report accuracy |
|---|---|---|
| ![Auditor transactions](docs/Ui-wireframe/19_auditor_review_transactions.png) | ![Auditor payment report](docs/Ui-wireframe/20_auditor_payment_report.png) | ![Auditor report accuracy](docs/Ui-wireframe/21_auditor_report_accuracy.png) |
</details>

<details>
<summary><strong>👑 President screens</strong></summary>

| Overall summary | Membership report | Payment collection |
|---|---|---|
| ![President summary](docs/Ui-wireframe/22_president_overall_summary.png) | ![President membership report](docs/Ui-wireframe/23_president_membership_report.png) | ![President payment collection](docs/Ui-wireframe/24_president_payment_collection.png) |
</details>

<details>
<summary><strong>🧑‍🏫 Faculty Adviser screens</strong></summary>

| Payment logs | Remarks | Adviser information |
|---|---|---|
| ![Adviser payment logs](docs/Ui-wireframe/26_adviser_payment_logs.png) | ![Adviser remarks](docs/Ui-wireframe/27_adviser_remarks.png) | ![Adviser information](docs/Ui-wireframe/28_adviser_information.png) |
</details>

## 🔄 How the payment journey works

```mermaid
flowchart TD
    A([Student]) --> B[Submit payment ticket]
    B --> C[Attach receipt and payment details]
    C --> D[Ticket submitted]
    D --> E[Treasurer reviews ticket]
    E --> F{Review result}
    F -->|Verified| G[Reflected]
    F -->|Cannot verify| H[Rejected]
    F -->|More information needed| I[Needs Update]
    I --> J[Student resubmits]
    J --> E
    G --> K[Payment activity is recorded]
    H --> K
    E --> K
    K --> L[Officer reports and audit review]
```

<sub>The diagram summarizes the documented payment-ticket workflow; the application also uses an Under Review status during review.</sub>

## 🏗️ Under the hood

### System diagrams

These diagrams are included in [`docs/diagrams/`](docs/diagrams/):

<details>
<summary><strong>🗃️ Entity Relationship Diagram (ERD)</strong></summary>

![OrgMate ERD](docs/diagrams/OrgMate-ERD%20diagram.png)
</details>

<details>
<summary><strong>🧩 UML Class Diagram</strong></summary>

![OrgMate UML Class Diagram](docs/diagrams/OrgMate-UML-Class%20(FINAL).png)

</details>

<details>
<summary><strong>🧑‍🤝‍🧑 Use Case Diagram</strong></summary>

![OrgMate Use Case Diagram](docs/diagrams/OrgMate_UseCase_Diagram_v5.png)
</details>

<details>
<summary><strong>📝 User Registration Validation Flow</strong></summary>

![User registration validation flowchart](docs/diagrams/OrgMate-Flowchart-UserRegistrationValidation.png)
</details>

<details>
<summary><strong>💸 Payment Flowchart</strong></summary>

![Payment flowchart](docs/diagrams/OrgMate-Payment-Flowchart.png)
</details>

### Technology stack

| Technology / Library | What it is used for |
|---|---|
| **Java 21** | Main programming language. |
| **Apache Maven** | Project build configuration and dependency management. |
| **PostgreSQL** | Relational database; the project is configured to connect to Supabase-hosted PostgreSQL. |
| **PostgreSQL JDBC Driver** | Database connectivity from Java. |
| **dotenv-java** | Loads database configuration from a `.env` file. |
| **jBCrypt** | Password hashing. |
| **`com.sun.net.httpserver`** | Built-in Java HTTP server used by the web application. |
| **HTML** | Web interface served from `public/index.html`. |
| **Git & GitHub** | Version control and collaboration. |

### Project structure

```text
OrgMate/
├── pom.xml
├── README.md
├── .gitignore
├── public/
│   └── index.html
├── src/main/java/src/
│   ├── Main.java
│   ├── DatabaseConnection.java
│   ├── authentication/       # Authentication and validation
│   ├── model/                # Accounts, roles, payments, audit logs
│   ├── services/             # Storage and membership-fee services
│   ├── ui/                   # Role-based application screens
│   └── web/                  # HTTP server and API
└── docs/
    ├── diagrams/
    └── Ui-wireframe/
```

## 🚀 Get started

### Before you begin

Make sure you have:

- **JDK 21** (the Maven compiler is configured for Java 21)
- **Apache Maven**
- Access to a **PostgreSQL** database (the project is configured for Supabase PostgreSQL and uses SSL)
- The project repository cloned to your computer

### 1. Clone the repository

```bash
git clone https://github.com/joshuazamora130-cpu/OrgMate.git
cd OrgMate
```

### 2. Configure your database connection

Create a `.env` file in the project root. The `.env` file is ignored by Git; **do not commit database credentials or passwords**.

```env
DB_HOST=your-db-host
DB_PORT=5432
DB_NAME=postgres
DB_USER=your-db-user
DB_PASSWORD=your-db-password
```

Replace the example values with the credentials for your own database.

### 3. Check the database connection

```bash
mvn compile exec:java -Dexec.mainClass=src.DatabaseConnection
```

### 4. Run the application

**Console application:**

```bash
mvn compile exec:java -Dexec.mainClass=src.Main
```

**Web application:**

```bash
mvn compile exec:java -Dexec.mainClass=src.web.ApiServer
```

Then open **http://localhost:8080** in your browser. The web server uses port `8080` by default; a different port can be supplied as a command-line argument.

<details>
<summary><strong>🛠️ Useful Maven commands</strong></summary>

```bash
# Compile the project
mvn compile

# Run the console application
mvn compile exec:java -Dexec.mainClass=src.Main

# Run the web application
mvn compile exec:java -Dexec.mainClass=src.web.ApiServer
```
</details>

## 👩‍💻 Meet Team Javarice

| Team Member | Role and Contributions |
|---|---|
| **Manacop, Venice Anne** | **Project & System/Design Lead, Lead Programmer.** Backend and frontend development; system flowchart; project proposal; `Student`, `Payment`, `BankPayment`, and `CashPayment` classes. |
| **Zamora, Emmanuel Joshua** | **Testing & Development Lead, Program Developer.** Backend and frontend development; ERD design; project proposal; `Officer`, `President`, `Secretary`, `Adviser`, and `GCashPayment` classes. |
| **Malabanan, Jay-Z** | **Testing & Development Lead, Program Developer.** Model development; Use Case and UML Class Diagram design; project proposal; `RegularStudent`, `Treasurer`, `Auditor`, and `MayaPayment` classes. |

## 🙌 Acknowledgments

OrgMate would not have been possible without the guidance, encouragement, and contributions of the people who became part of its journey. 

First and foremost, we give our deepest thanks to God, for granting us the strength, patience, wisdom, and perseverance to overcome challenges throughout the development process. His love and guidance kept us motivated and gave us the eagerness to continue, even during the most demanding moments.

We would also like to express our sincere gratitude to our instructor, Ma'am Fatima Marie, whose guidance challenged us to go beyond the boundaries of a typical classroom requirement. By encouraging us to think critically, identify real-world problems, and develop meaningful solutions, our instructor helped us see programming not just as an academic exercise, but as a way to address challenges in the community.

Finally, to every member of Team Javarice, thank you for the time, dedication, creativity, patience, and hard work contributed throughout the project. From planning and programming to designing, testing, and documenting, every contribution played an important role in bringing OrgMate to life. Beyond the code, this project represents our shared effort, collaboration, and growth as aspiring developers.

OrgMate is more than a programming project; it is a product of faith, learning, teamwork, and the desire to create something meaningful.

---

<div align="center">

### Thanks for stopping by! 💙

We built OrgMate to make organization membership transactions more organized, transparent, and traceable.

**☕ Made with Java, patience, and eagerness to provide quality solutions.**

</div>
