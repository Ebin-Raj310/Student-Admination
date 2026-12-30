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
4. Set `DB_USERNAME` and `DB_PASSWORD` in your IDE run configuration or shell. Keep credentials out of Git.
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

This is a learning project. Student login accepts any nonblank password. Use synthetic data until real authentication and access controls are in place.

## Deploy directly to Vercel

The Vercel deployment uses Node.js Functions, EJS views and PostgreSQL. The original Spring Boot application remains available locally with MySQL. The two versions do not share data. Use synthetic data only. Student access on Vercel uses an email address for prefilling the form and does not verify identity.

1. In the existing Vercel project, use the repository root with preset **Other**. Clear custom build and output overrides. The output directory in vercel.json contains only CSS and images. Restrict old static deployments that exposed source files and rotate any exposed credentials.
2. Connect PostgreSQL to the project and set DATABASE_URL or POSTGRES_URL to its pooled connection string. The first database request creates the admissions table. Use separate databases for preview and production.
3. Set ADMIN_PASSWORD to a unique high-entropy secret in Vercel. ADMIN_USERNAME defaults to admin. Without the password the admin dashboard remains locked. Without a database the form can open but submissions cannot be saved.
4. Run npm ci and npm test with Node 24. Tests use an isolated in-memory database. Link the existing project with vercel link and deploy with vercel --prod. Redeploy after changing environment variables.
5. Check /login, /admission and /admin/login over HTTPS. Check that /pom.xml and /src/main/resources/application.properties return 404. Keep future Git deployments synced with the Vercel files or a subsequent push may restore an older version.

## Excel export
Log in as admin and click **Export Excel**. The application downloads `student-admissions.xlsx` with all submitted student records.
