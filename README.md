<p align="center">
  <img src="./banner.svg" alt="Quiz App Microservices Banner" width="100%"/>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21"/>
  <img src="https://img.shields.io/badge/Spring_Boot-3.3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot"/>
  <img src="https://img.shields.io/badge/Spring_Cloud-2023.0.3-6DB33F?style=for-the-badge&logo=spring&logoColor=white" alt="Spring Cloud"/>
  <img src="https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL"/>
  <img src="https://img.shields.io/badge/Maven-3.8+-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven"/>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Eureka-Service_Discovery-blueviolet?style=flat-square" alt="Eureka"/>
  <img src="https://img.shields.io/badge/OpenFeign-Inter--service_RPC-blue?style=flat-square" alt="OpenFeign"/>
  <img src="https://img.shields.io/badge/Spring_Gateway-API_Gateway-brightgreen?style=flat-square" alt="Gateway"/>
  <img src="https://img.shields.io/badge/Lombok-Boilerplate_Reduction-pink?style=flat-square" alt="Lombok"/>
</p>

---

# Quiz App — Spring Boot Microservices

A fully distributed quiz application built with **Spring Boot 3.3.5** and **Spring Cloud 2023.0.3**. The system is composed of four independent services that communicate via Eureka service discovery, OpenFeign, and a reactive API Gateway.

---

## Architecture Overview

```
Client
  │
  ▼
┌─────────────────────────────┐
│       API Gateway           │  :8765
│  (Spring Cloud Gateway)     │
└────────────┬────────────────┘
             │  routes by service name
     ┌───────┴────────┐
     ▼                ▼
┌──────────────┐  ┌──────────────┐
│ Quiz Service │  │Question Svc  │
│   :8090      │  │   dynamic    │
└──────┬───────┘  └──────┬───────┘
       │   Feign RPC      │
       └──────────────────┘
             │
             ▼ (service discovery)
┌───────────────────────────┐
│     Service Registry      │  :8761
│    (Eureka Server)        │
└───────────────────────────┘
```

All four services register with Eureka. The API Gateway resolves service names dynamically from the registry, so no hard-coded URLs are needed anywhere.

---

## Services

### 1. Service Registry (`service-registry`) — Port 8761
The Eureka Server. Every other service registers here on startup.

- Annotated with `@EnableEurekaServer`
- Self-registration and registry fetching are disabled (it is the registry)
- Dashboard available at `http://localhost:8761`

### 2. Question Service (`question-service`) — Dynamic Port
Manages the question bank backed by a MySQL database (`questiondb`).

**Responsibilities:**
- CRUD operations on questions
- Fetching questions by category
- Randomly selecting question IDs for quiz generation
- Scoring a submitted set of answers

**Data Model — `Question`:**
| Field | Type | Description |
|---|---|---|
| `id` | Integer | Auto-generated PK |
| `questionTitle` | String | The question text |
| `option1–4` | String | Multiple choice options |
| `rightAnswer` | String | Correct option value |
| `difficultyLevel` | String | e.g. Easy, Medium, Hard |
| `category` | String | Topic (e.g. Java, Python) |

**REST Endpoints:**

| Method | Path | Description |
|---|---|---|
| `GET` | `/question/all-questions` | Fetch all questions |
| `GET` | `/question/category/{categoryId}` | Questions by category |
| `POST` | `/question/add` | Add a new question |
| `GET` | `/question/generate?category=&numQ=` | Get N random question IDs for a quiz |
| `POST` | `/question/getQuestions` | Fetch question details by a list of IDs |
| `POST` | `/question/getScore` | Calculate score from submitted responses |

### 3. Quiz Service (`quiz-service`) — Port 8090
Orchestrates quiz creation and submission. Delegates question retrieval and scoring to the Question Service via **OpenFeign**.

**Responsibilities:**
- Create a named quiz by selecting random questions from a category
- Serve quiz questions to a user (without revealing correct answers)
- Accept and score a quiz submission

**Data Model — `Quiz`:**
| Field | Type | Description |
|---|---|---|
| `id` | Integer | Auto-generated PK |
| `title` | String | Quiz name |
| `questionIds` | List\<Integer\> | IDs of included questions |

**REST Endpoints:**

| Method | Path | Description |
|---|---|---|
| `POST` | `/quiz/create` | Create a quiz (`{ category, numQ, title }`) |
| `GET` | `/quiz/get/{id}` | Get quiz questions (no answers) |
| `POST` | `/quiz/submit/{id}` | Submit answers and receive a score |

**Feign Client (`QuizInterface`):**
Communicates with `question-service` by name — Eureka resolves the actual host/port at runtime:
- `GET /question/generate` — fetch question IDs
- `POST /question/getQuestions` — fetch question wrappers
- `POST /question/getScore` — delegate scoring

### 4. API Gateway (`api-gateway`) — Port 8765
A Spring Cloud Gateway instance that acts as the single entry point for all clients.

- Routes are discovered automatically from Eureka (`discovery.locator.enabled=true`)
- Service names are lower-cased in URLs (`lower-case-service-id=true`)
- All traffic proxied: `http://localhost:8765/question-service/**` → question-service, etc.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.5 |
| Service Discovery | Spring Cloud Netflix Eureka |
| API Gateway | Spring Cloud Gateway (reactive) |
| Inter-service calls | Spring Cloud OpenFeign |
| Persistence | Spring Data JPA + Hibernate |
| Database | MySQL 8 |
| Boilerplate reduction | Lombok |
| Build tool | Apache Maven |

---

## Prerequisites

- **Java 21** or later
- **Maven 3.8+** (or use the included `mvnw` wrapper)
- **MySQL 8** running locally on port `3306`

---

## Database Setup

Create two databases in MySQL before starting the services:

```sql
CREATE DATABASE questiondb;
CREATE DATABASE quizdb;
```

The services use `spring.jpa.hibernate.ddl-auto=update`, so tables are created automatically on first startup.

> **Note:** The `application.properties` files currently contain a hardcoded password (`Dheeru`). Update the credentials in each service before running, or better yet, use environment variables (see Configuration section below).

---

## Configuration

Each service has an `application.properties` file under `src/main/resources/`. Key properties to review:

**`question-service` and `quiz-service`:**
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/<db>
spring.datasource.username=root
spring.datasource.password=<your_password>
```

**`service-registry`:**
```properties
server.port=8761
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false
```

**`api-gateway`:**
```properties
server.port=8765
spring.cloud.gateway.discovery.locator.enabled=true
spring.cloud.gateway.discovery.locator.lower-case-service-id=true
```

For production or shared environments, override sensitive values via environment variables instead of editing the files:
```bash
export SPRING_DATASOURCE_PASSWORD=your_secure_password
```

---

## Running the Application

Services **must be started in this order** — the registry must be up before any client registers, and the gateway should come last.

**Step 1 — Service Registry**
```bash
cd service-registry
./mvnw spring-boot:run
```
Verify at: `http://localhost:8761`

**Step 2 — Question Service**
```bash
cd question-service
./mvnw spring-boot:run
```

**Step 3 — Quiz Service**
```bash
cd quiz-service
./mvnw spring-boot:run
```

**Step 4 — API Gateway**
```bash
cd api-gateway
./mvnw spring-boot:run
```

Once all four services are running, all API calls can go through the gateway on port **8765**.

---

## Example API Calls

All examples use the API Gateway as the entry point.

**Add a question:**
```http
POST http://localhost:8765/question-service/question/add
Content-Type: application/json

{
  "questionTitle": "Which keyword is used to define a class in Java?",
  "option1": "class",
  "option2": "define",
  "option3": "struct",
  "option4": "object",
  "rightAnswer": "class",
  "difficultyLevel": "Easy",
  "category": "Java"
}
```

**Create a quiz:**
```http
POST http://localhost:8765/quiz-service/quiz/create
Content-Type: application/json

{
  "category": "Java",
  "numQ": 5,
  "title": "Java Basics Quiz"
}
```

**Get quiz questions (no answers):**
```http
GET http://localhost:8765/quiz-service/quiz/get/1
```

**Submit answers:**
```http
POST http://localhost:8765/quiz-service/quiz/submit/1
Content-Type: application/json

[
  { "id": 1, "response": "class" },
  { "id": 2, "response": "extends" }
]
```
Response: `2` (score out of total submitted)

---

## Project Structure

```
Microservices/
├── service-registry/          # Eureka Server
│   └── src/main/java/.../ServiceRegistryApplication.java
│
├── question-service/          # Question bank microservice
│   └── src/main/java/.../
│       ├── controller/QuestionController.java
│       ├── service/QuestionService.java
│       ├── dao/QuestionDao.java
│       └── model/
│           ├── Question.java
│           ├── QuestionWrapper.java  # DTO (no answer field)
│           └── Response.java         # User's answer
│
├── quiz-service/              # Quiz orchestration microservice
│   └── src/main/java/.../
│       ├── controller/QuizController.java
│       ├── service/QuizService.java
│       ├── dao/QuizDao.java
│       ├── feign/QuizInterface.java  # Feign client for question-service
│       └── model/
│           ├── Quiz.java
│           ├── QuizDto.java          # Create quiz request body
│           ├── QuestionWrapper.java
│           └── Response.java
│
└── api-gateway/               # Single entry point
    └── src/main/resources/application.properties
```

---

## Key Design Decisions

**Service discovery over hardcoded URLs** — The Feign client in `quiz-service` references `question-service` by its registered name. Eureka resolves the actual host at runtime, making the system resilient to port changes and easy to scale.

**QuestionWrapper DTO** — When the quiz service asks for questions to show a user, the question service returns `QuestionWrapper` objects that omit the `rightAnswer` field. This prevents answer leakage through the API.

**Gateway discovery locator** — The gateway automatically creates routes for every registered Eureka service. Adding a new microservice requires zero gateway configuration changes.

**`ddl-auto=update`** — Hibernate auto-manages the schema, which is convenient for development but should be changed to `validate` or managed migrations (e.g. Flyway) before going to production.

---

