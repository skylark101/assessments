# Report Service (Student PDF)

Generates a downloadable student PDF report by calling the existing Node.js backend API.

## Setup

1. Start the Node backend on `http://localhost:5007`.
2. From `Java-service/`, run:

```bash
mvn clean compile
```

## Run

```bash
mvn spring-boot:run
```

## Test (download PDF)

```bash
curl http://localhost:8080/api/v1/students/1/report --output report.pdf
```

## How it works

- The service calls: `GET http://localhost:5007/api/v1/students/{id}`
- If the backend requires auth, the service minimally logs in via:
  `POST http://localhost:5007/api/v1/auth/login`

