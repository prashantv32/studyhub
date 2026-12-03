# StudyHub: Study Group and Notes Sharing Platform

Spring Boot 3 + Thymeleaf + Spring Security + JPA. Runs with only Java 17 (embedded H2 database, no MySQL needed).

## Run

macOS / Linux:
    chmod +x mvnw
    ./mvnw spring-boot:run

Windows (PowerShell or cmd):
    .\mvnw.cmd spring-boot:run

macOS with Homebrew Java 17:
    JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./mvnw spring-boot:run

Open http://localhost:8080 (first run downloads dependencies, so it needs internet).
Port busy? Add:  -Dspring-boot.run.arguments=--server.port=8081

## Demo accounts
| Role    | Email                 | Password   |
|---------|-----------------------|------------|
| Admin   | admin@studyhub.edu    | admin123   |
| Student | aarav@studyhub.edu    | student123 |
| Student | priya@studyhub.edu    | student123 |
| Student | rohan@studyhub.edu    | student123 |
| Student | meera@studyhub.edu    | student123 |

New registrations are always students. Demo data is created on first start only.
To reset everything, stop the app and delete the `data/` and `uploads/` folders.

## Switch to MySQL (optional)
Create nothing by hand; the database is created automatically. Edit `application-mysql.properties` if your password differs, then:
    ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql

## Features
- Notes: upload PDF/DOCX/PPTX/JPG/PNG (max 10 MB), search, filter by subject and semester, sort, PDF preview, download, 1-5 star rating, comments, bookmarks, reports
- Study groups: public (instant join) and private (owner approves), discussion, shared notes, scheduled sessions with attendance, member management
- Reputation: +10 per upload, +2 per download received, +5 per 5-star rating; badges and a leaderboard; trending notes on the home page
- Admin: review reports, remove notes, enable/disable users, manage subjects

## Structure
    config/      security, demo data, current-user helper
    controller/  web layer (thin)
    service/     business rules (points, access checks, joining, uploads)
    repository/  Spring Data JPA
    model/       entities and enums
    dto/         form objects
    resources/templates  Thymeleaf pages   |   resources/static/css  styling
