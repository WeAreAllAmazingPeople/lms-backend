# CLAUDE.md

Shared instructions for everyone on the team who uses Claude Code in this repository.
Personal preferences go in `CLAUDE.local.md` (gitignored).

## Language

**Everything in this repository is in English**, because not everyone on the team speaks Dutch:

- code, identifiers, comments and Javadoc;
- **test names, test data and assertion messages**;
- log messages, exception messages and error messages in API responses;
- commit messages, PR descriptions and documentation.

The language Claude uses in conversation is up to each developer (see their `CLAUDE.local.md`).

## Project context

- **Stack:** Java 25, Spring Boot 4.2, Spring Data JPA, PostgreSQL, Flyway, Spring Security
  with OAuth2 Resource Server (Keycloak), Bean Validation. Built with Maven.
- **Package structure:** by feature (e.g. `user/`, `course/`), with layers inside:
  `api` (controllers, DTOs, mappers) → `service` → `repository` → `domain` (entities, enums).
  Shared code lives in `common/` (config, exceptions).
- **Requirements:** user stories are in `Stories.md` (e.g. ACC-1 = registration).
  Refer to the story's acceptance criteria when building a feature.
- **Domain rules:** `docs/domain-rules.md` holds the clarifications agreed with the coach
  (classes, course structure, visibility, progress, snapshots). **It takes precedence over
  `Stories.md`**: check it before designing any story.

## Team agreements (decided, don't reopen them)

- **Registration and login happen in Keycloak** (hosted pages, Authorization Code + PKCE).
  The backend never logs anyone in; it only validates tokens. `POST /users/me` is provisioning
  (get-or-create), not login. Never use the password grant.
- **No separate username:** a user only has `displayName` and `email`. When a story says
  "username", it means the email address.
- **Errors are always a list of `ErrorResponse`**
- **Authorization and validation live on service methods**, not on controllers or MCP tools: every public
  service method has a `common/security` annotation (`@CoachOnly`, `@StudentOnly`, `@CoachOrStudent`,
  `@AuthenticatedUser`) and its parameters carry the same constraints as the request DTO. Services get the
  caller from `UserService.getCurrentUser()`, never from a parameter.
- **Mappers are Spring beans** (`@Component`), injected through the constructor.
- **Database changes go through Flyway migrations** (`V<n>__description.sql`). Never edit a
  migration that has already run; add a new one. `ddl-auto=validate`.
- **Logging:** every public method in controllers and services logs when called, using a
  `private static final Logger` and `{}` placeholders. **Log ids only, never email, names or other
  personal data.**
- **Tests:** per feature, one end-to-end test for the happy path, plus unit or slice tests for
  edge cases and error handling, in the layer where that logic lives. No excess tests: each case
  once, in the right layer. E2E tests **extend `E2ETestBase`** and never add their own
  configuration (no `@MockitoBean`, `@TestPropertySource`, `@DirtiesContext`, ...), so all E2E tests
  share one Spring context. Full guidelines: `docs/testing.md`.

## Git

- Don't commit or push unless asked.
