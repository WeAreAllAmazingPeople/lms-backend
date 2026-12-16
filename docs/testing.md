# Testing guidelines

## Which test goes where

Per feature we write **one end-to-end (E2E) test for the happy path**, plus slice or unit tests
for edge cases and error handling **in the layer where that logic lives**. Each case is tested once.

| Test type | Annotation | Use it for | Example |
|---|---|---|---|
| E2E | `extends E2ETestBase` | The happy path through the whole application: HTTP → security → controller → service → database | `CourseCreationE2ETest` |
| Controller slice | `@WebMvcTest` | Web-layer logic: request validation (`@Valid`), 401 without a token, status codes, JSON shape | `CourseControllerTest` |
| Service guards | `@SpringJUnitConfig({ServiceGuardsTestConfig.class, XService.class})` | Who may call each service method (`@PreAuthorize`) and which arguments it refuses (`@Validated`) | `ModuleServiceGuardsTest` |
| Service unit | plain JUnit + Mockito | Business logic in the service (get-or-create, uniqueness checks, ...) | `UserServiceTest` |

### Why authorization is tested on the service

Role checks (`@PreAuthorize`) and parameter validation live on the **service**, not the controller, because
the REST controllers and the MCP tools both call the service: a check on the controller would not protect the
MCP path. Controllers therefore have no role tests; a controller slice test only checks that a request without
a token gets 401.

Both checks only work through the proxy Spring puts around the bean, so a plain Mockito test cannot test them.
A **guards test** starts a minimal Spring context with only the service, method security, method validation
(`ServiceGuardsTestConfig`) and `@MockitoBean`s for its dependencies. It is a table of calls:

- `deniedCalls()`: every public method once, called by the closest role that may **not** call it
  (a student for coach-only methods, an admin for coach-or-student methods, ...).
- `invalidCalls()`: every parameter constraint once.

`Callers.assertDenied` / `Callers.assertRejected` (in `src/test/.../common/security`) run a call as a user with
a given role. After each call the test checks that the service touched none of its dependencies.

`ServiceAuthorizationCoverageTest` scans every `@Service` and fails when a public method has no
`@PreAuthorize`, so a method (and therefore an MCP tool) cannot be left open by accident.

How an MCP tool returns a refused call (a tool result with `isError: true`) is tested once, end to end,
in `McpEndpointE2ETest`.

### Adding a service method

1. Put one of the `common/security` annotations on it: `@CoachOnly`, `@StudentOnly`, `@CoachOrStudent` or
   `@AuthenticatedUser`. The coverage test fails without one.
2. Put the same constraints on its parameters as on the request DTO (`@NotBlank`, `@Size`, ...); the class
   is `@Validated`.
3. Need the caller? Call `userService.getCurrentUser()`; never take a `keycloakId` parameter.
4. Add a row to `deniedCalls()` (and to `invalidCalls()` for each constraint) of the service's guards test.

## Writing an E2E test

Every E2E test **extends `E2ETestBase`** (`src/test/java/be/winx/lms_backend/common/`).
The base class holds the complete configuration, so you only write the test itself:

```java
class CourseCreationE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;   // feature-specific beans: autowire them here

    @Test
    void coach_canCreateCourse() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Java Fundamentals"}
                                """))
                .andExpect(status().isCreated());
        // ... then check the database by id
    }
}
```

What the base class gives you:

- **`mockMvc`**: sends requests through the real filter chain, controllers and exception handlers.
- **`bearerTokenFor(keycloakId, role)`**: returns an `Authorization` header value for a user with
  that Keycloak role. Use the role **as Keycloak sends it** (lowercase: `"coach"`, `"student"`),
  so the real role converter in `SecurityConfig` is tested too.
- **`CLIENT_ID`**: the Keycloak client id the fake tokens use.
- An in-memory H2 database with the real Flyway migrations (profile `test`), emptied before every test.

Only the signature check of the token is replaced (by a mocked `JwtDecoder`); everything else is real.

### Why one base class?

Spring caches the application context between test classes and reuses it when the configuration
is **exactly the same**. Starting the full application is the slowest part of the test suite, so
all E2E tests share one context. Any difference in configuration in one test class
(an extra mock, an extra property) makes Spring start a second application for that class.

## Rules

1. **Do not add configuration to an E2E test class.** No `@MockitoBean`, `@TestPropertySource`,
   `@ActiveProfiles`, `@Import` or `@DirtiesContext` on a subclass. See "Changing the configuration".
2. **Every test starts from an empty database.** All E2E tests share one database, so `E2ETestBase`
   empties every table before each test. Don't write your own cleanup (`deleteAll()`, `@AfterEach`, ...)
   in a test class: deleting a subset of tables breaks on foreign keys as soon as another test leaves
   rows behind that point to them. New tables are cleaned up automatically.
3. **Don't depend on other tests.** Every test creates the data it needs in the test itself or in
   its own `@BeforeEach` (which runs after the cleanup). The order in which test classes run is not
   fixed and differs between Windows and Linux (CI).
4. **Assert on what you control.** Status codes, field names and your own messages, not default
   validation messages: those depend on the machine's locale.

## Changing the configuration

You need something extra in an E2E test (a mock, a property, ...). Go through these questions in order:

**1. Is it a property?**
- A general test setting (database, logging, a feature flag) → `src/test/resources/application-test.properties`.
- Only relevant to how the base class works (like `CLIENT_ID`) → `@TestPropertySource` on `E2ETestBase`.

**2. Is it an external system** (Keycloak Admin API, mail server, another HTTP API)?
Add the `@MockitoBean` to **`E2ETestBase`**, not to your test class. External systems are never
called for real in tests, so every E2E test can share the mock. Mocks are reset after every test,
so stubbing it in one test does not affect another.

**3. Do you want to mock one of our own beans** (a service, a repository)?
Then it is no longer an end-to-end test. Test that case in a controller slice test or a service
unit test instead.

**4. Do you really need a different setup** (another profile, a different database)?
This should be rare. Create a **second, separately named base class** (e.g. `E2EWithXTestBase`)
with a Javadoc that explains why, and discuss it with the team first. It costs one extra
application start for every test run.

Changes to `E2ETestBase` affect every E2E test: mention them in the PR description and run the full
test suite before pushing.

## Checking that the context is reused

Run the full test suite (`./mvnw test`) and look for lines like
`Started CourseCreationE2ETest in 3.2 seconds`. For all E2E tests together there should be
**only one** such line. If an E2E test class has its own `Started ...` line, it has a different
configuration than `E2ETestBase`: check it against the rules above.

For more detail, add `logging.level.org.springframework.test.context.cache=DEBUG` to
`application-test.properties` temporarily: Spring then logs the cache statistics.

Further reading: [Spring docs – Context caching](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/ctx-management/caching.html)
