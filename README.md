# ENTRADA

ENTRADA is an Event Management System developed by a three-member team for a university Object-Oriented Analysis and Design project.

## Technologies

- Java 21
- Maven
- JavaFX 21
- Gson
- JUnit 5

## Folder structure

```text
src/main/java/entrada/   Application source code, organized by layer and feature
src/main/resources/      Images and application resources
src/test/java/entrada/   Automated tests
docs/diagrams/           Class, sequence, and state diagrams
```

The application uses a simple layered structure: models represent data, repositories handle persistence, services contain application logic, controllers coordinate use cases, and UI classes build the JavaFX interface.

Run from the project root. Accounts are stored in data/users.json. The application creates an empty array on first use and uses data/users.json.lock to coordinate writes. Existing entrada.db accounts are not imported. Back up damaged JSON before repairing it.

## Run

Compile the project:

```bash
mvn clean compile
```

Run tests:

```bash
mvn test
```

Run the JavaFX application:

```bash
mvn javafx:run
```
