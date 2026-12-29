# PlanTogether

**Advanced Web Engineering · M.Sc. Digital Transformation · FH Dortmund · Winter Semester 2026/27**

PlanTogether is a collaborative academic web application for organizing group events, managing invitations and participant responses, and coordinating availability. This repository is a portfolio snapshot of the team's university project, not a production service. The original project was developed collaboratively in the university GitLab workspace (VirtualVanguards).

## Technology stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 25, Spring Boot, Spring MVC, Spring Data JPA, Hibernate |
| Data | H2, relational domain model |
| APIs | REST (JSON/XML), Spring for GraphQL |
| Web | Thymeleaf server-side rendering, HTML, JavaScript, Sass |
| Frontend prototype | Vue 3, Vite, Pinia, Vue Router |
| Development & validation | Maven, JUnit, Spring Boot test tooling, Postman, Git/GitLab |

## My individual contribution — Oscar Daniel De La Cruz Jara

My main responsibility was **participant and invitation management**. Within the team project, I worked on the backend invitation workflow, its REST and GraphQL interfaces, persistence, and participant-facing web views.

- Implemented inviting users to events and retrieving participants and user invitations.
- Implemented acceptance and rejection of pending invitations, including protection against duplicate invitations and repeated responses.
- Worked with JPA entities, repositories, DTOs, mapping, transactional services and validation.
- Exposed event participant operations as REST endpoints with appropriate HTTP methods and status codes.
- Implemented GraphQL queries, mutations and relationship resolvers for events, users and participants.
- Developed a Thymeleaf participant view with filtering of available users, and worked on JavaScript integration with REST and GraphQL.
- Practiced endpoint verification with Postman and GraphiQL during course labs.

### Representative code

- [Invitation business logic and validation](backend/src/main/java/de/fhdo/PlanTogether/services/eventparticipant/EventParticipantService.java)
- [JPA participant entity](backend/src/main/java/de/fhdo/PlanTogether/entities/eventparticipant/EventParticipant.java)
- [Participant repository](backend/src/main/java/de/fhdo/PlanTogether/repositories/EventParticipantRepository.java)
- [REST controller](backend/src/main/java/de/fhdo/PlanTogether/controllers/rest/EventParticipantRestController.java)
- [GraphQL controller and relationship resolvers](backend/src/main/java/de/fhdo/PlanTogether/controllers/graphql/EventParticipantGraphQlController.java)
- [GraphQL schema](backend/src/main/resources/graphql/eventparticipant.graphqls)
- [Thymeleaf view controller](backend/src/main/java/de/fhdo/PlanTogether/controllers/EventParticipantViewController.java)
- [Participant page](backend/src/main/resources/templates/event-participants.html)
- [REST/GraphQL client](frontend/js/api/event-participant-api.js)

## Example: invitation lifecycle

`PENDING` → `CONFIRMED` or `DECLINED`

The service checks that the referenced event and user exist, prevents duplicate invitations, and allows only pending invitations to be answered. REST and GraphQL controllers share the same service logic.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/events/{eventId}/participants` | List event participants |
| POST | `/api/events/{eventId}/participants` | Invite a user |
| PATCH | `/api/events/{eventId}/participants/{userId}` | Accept or decline |
| GET | `/api/users/{userId}/event-invitations` | List a user's invitations |

GraphQL queries and mutations include `getParticipants`, `getUserInvitations`, `inviteParticipant`, `acceptInvitation` and `declineInvitation`.

## Local development

The project POM specifies Java 25 and Spring Boot 4.1.2. Use a matching JDK.

Start the backend with the Maven Wrapper:

```bash
cd backend
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. GraphiQL is configured for local development at `http://localhost:8080/graphiql`. Demo data is initialized by the application.

Run the included backend tests:

```bash
cd backend
./mvnw test
```

The standalone HTML pages in `frontend/` use compiled Sass styles; the original project recommends Dart Sass (or the Live Sass Compiler extension):

```bash
cd frontend
sass --watch scss:generated-styles --no-source-map
```

The separate Vue scaffold in `frontend/vue/` can be run with `npm ci` and `npm run dev` using the Node version required by its package.json. The HTML/JavaScript client is designed for a backend at `http://localhost:8080`.

## Project status and attribution

This is a work-in-progress university team project shared with permission as a portfolio snapshot. The full application is the result of group work; the individual contribution described above concerns invitation and participant management. The GitLab ZIP export represents one source snapshot and does not include original commit history. No new open-source license is claimed for the team code.

For local demonstration and academic review only; the application is not presented as production-ready. The source and test configuration are included as exported; builds should be run using the configured versions.
