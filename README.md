# Online Examination System

A JavaFX-based Online Examination System developed using Java, JavaFX, Maven, and MySQL.

This project provides a complete desktop examination platform that allows administrators to manage exams and students to take online examinations with secure authentication, automatic grading, AI assistance, and webcam monitoring.

---

## 📌 Project Overview

The Online Examination System is designed to simplify the process of creating, managing, and conducting online exams.

The system follows a layered architecture based on **MVC (Model-View-Controller)** and **DAO (Data Access Object)** patterns to ensure clean organization and maintainability.

---

## ✨ Features

## 👨‍💼 Administrator Features

- Secure administrator login
- Create, edit, publish, and delete exams
- Manage examination questions
- Support MCQ and TEXT question types
- Upload question files and images
- Review student submissions
- Grade text answers manually
- Manage examination results

---

## 👨‍🎓 Student Features

- Student registration and login
- View available examinations
- Start and complete online exams
- Answer MCQ and TEXT questions
- Submit answers
- Upload answer images
- View examination results

---

## 🤖 AI Assistant

The system integrates an AI Study Assistant to support students during learning.

Supported AI providers:

- OpenAI
- OpenRouter
- Ollama

The AI assistant is designed to provide explanations and learning support without directly providing examination answers.

---

## 📷 Webcam Monitoring

The examination system includes webcam monitoring functionality:

- Live webcam preview
- Recording during examination sessions
- Local frame storage
- Automatic start and stop with the exam session

---

## 🛠 Technology Stack

| Technology | Usage |
|------------|-------|
| Java 17 | Application development |
| JavaFX | Desktop user interface |
| FXML | UI layout design |
| CSS | Interface styling |
| MySQL | Database management |
| JDBC | Database connection |
| Maven | Project management |
| BCrypt | Password encryption |

---

## 🏗 System Architecture

The project follows a layered architecture:

```
JavaFX / FXML Interface
          |
     Controller Layer
          |
     Service Layer
          |
        DAO Layer
          |
      MySQL Database
```

Architecture patterns:

- MVC Pattern
- DAO Pattern

---

## 📂 Project Structure

```
OnlineExaminationSystem

├── src
│   └── main
│       ├── java
│       │   └── com.exam
│       │       ├── controller
│       │       ├── dao
│       │       ├── model
│       │       ├── service
│       │       └── util
│       │
│       └── resources
│           ├── fxml
│           ├── css
│           └── database files
│
├── report_assets
├── report_diagrams
├── pom.xml
└── README.md
```

---

## 🚀 How to Run

### Requirements

- Java JDK 17 or later
- MySQL 8+
- Maven

### Database Setup

1. Create a MySQL database.
2. Import the database script:

```
src/main/resources/database.sql
```

3. Configure database connection in:

```
database.properties
```

---

## 🔐 Security

Implemented security features:

- BCrypt password hashing
- Prepared SQL statements
- Role-based authentication
- Session management
- Protected configuration files

---

## 📊 Documentation

The project includes documentation files:

- System Architecture
- Class Diagram
- ER Diagram
- Database Design
- Functional Modules
- Testing Documentation

Available in:

```
report_assets/
report_diagrams/
```

---

## 🔮 Future Improvements

Possible future extensions:

- Web-based version
- Cloud database integration
- Advanced cheating detection
- More question types
- Detailed learning analytics

---

## 👨‍💻 Author

**Mohamed Benjari**

Computer Science and Technology Student

---

## 📄 License

This project is developed for educational purposes.
## 📄 Project Report

The complete project report is available here:

**➡️ [Online Examination System Report](Online_Examination_System_Report.pdf)**
