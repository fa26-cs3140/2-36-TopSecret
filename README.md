# 2-36-TopSecret

CS 3140 Homework 8. A spy agency program where users log in and manage mission briefs, agents, facilities, countries, and missions stored in a SQLite database. It runs in the terminal or as a web site.

## How to Run

```
./gradlew build
java -jar build/libs/TopSecret.jar
```

- Web view: add `-web`, then open http://localhost:3002/
- Help: add `-h`
- Tests: `./gradlew test`

The first run creates an admin account. Create an account in the terminal before using the web view.

## Features

- User accounts with admin and standard access, and an audit log (filter by user and sort by date on the web)
- Records for briefs, agents, facilities, countries, and missions (admins can add, edit, and delete)
- Messages between agents, with a new message indicator on the next page or menu
- Web sessions that time out after 30 minutes
- Agent mission history and agent portraits (portraits are saved in `portraits/`, not in git)
- Missions have rules (Moscow or London) and a status (Active or Inactive); inactive missions cannot take new agents
- Admins can add a brief straight from a mission's web page
- Mission briefs can be downloaded as JSON from a mission's web page
- Agent status (Active, Inactive, or Dead); inactive and dead agents cannot be assigned to missions

## Team

- **Lucas Ung:** (a) mission rules, (b) mission status, (c) add a brief from a mission
- **Lina Toufik:** (d) new message indicator, (e) audit log filter and sort
- **Britney Nguyen:** (f) download a mission's briefs as JSON, (g) agent status
- **Smayan Sangoju:** (h) agent mission history, (i) agent portrait upload

## Folders

- `src/main/java/`: `model`, `view`, `controller` packages and `TopSecret.java`
- `src/test/java/`: JUnit tests
- `database/`: sample data and `missions.db`
- `ciphers/`: cipher key for `users.cip`
- `docs/`: design notes, change notes, schema, UML diagrams, and wireframes
