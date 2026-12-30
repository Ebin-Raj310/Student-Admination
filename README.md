# Student Admission Management System

A beginner-friendly Spring Boot + MySQL web application. Students submit an admission form; administrators can view/search/edit/delete submissions and export all records to an Excel `.xlsx` file.

## Requirements
- Java 17 or later
- MySQL Server 8+
- IntelliJ IDEA or VS Code
- Internet access on the first Maven build so dependencies can be downloaded

## Run the project
1. Extract this ZIP file.
2. In IntelliJ: **File > Open** and select the `pom.xml` (the folder that directly contains `pom.xml`). Do NOT open the outer parent folder. Use JDK 17 or 21 (not JDK 27).
3. Start MySQL Server.
4. Open `src/main/resources/application.properties` and change the default password in `${DB_PASSWORD:root}` to your MySQL root password (e.g. `${DB_PASSWORD:mypass123}`). Change `root` in `${DB_USERNAME:root}` if your username is different.
5. Create the database in MySQL Workbench by running `database.sql`. JPA creates the `students` table automatically.
6. Run `src/main/java/com/student/AdmissionForm/AdmissionFormApplication.java`.
7. Open http://localhost:8080 in your browser.

## Pages
- Student login (any email + any password): http://localhost:8080/login
- Student form (opens after student login): http://localhost:8080/admission
- Admin login: http://localhost:8080/admin/login
- Admin dashboard: http://localhost:8080/admin/dashboard (after login)

## Demo admin login
- Username: `admin`
- Password: `admin123`

Change the demo credentials in `application.properties` before deploying. This is a learning/demo login implementation; use Spring Security and hashed passwords for a production system.

## Excel export
Log in as admin and click **Export Excel**. The application downloads `student-admissions.xlsx` with all submitted student records.
