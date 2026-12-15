package be.winx.lms_backend.common;

import be.winx.lms_backend.user.service.KeycloakUserService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;

/**
 * Shared setup for all end-to-end tests: the whole application against an in-memory
 * database, with only the Keycloak signature check replaced by a mocked {@link JwtDecoder}.
 * <p>
 * Because every subclass has exactly the same configuration, Spring starts the application
 * context once and reuses it for all end-to-end tests. Do not add configuration
 * (e.g. {@code @MockitoBean}, {@code @TestPropertySource}, {@code @DirtiesContext}) to a subclass:
 * that creates a separate context and undoes the reuse.
 * <p>
 * The database is shared between tests, so it is emptied before every test
 * (see {@link #cleanDatabase()}): each test starts from an empty database and creates the data it needs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class E2ETestBase {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected TransactionTemplate transactionTemplate;

    // Only one JwtDecoder exists at runtime (issuer-uri); IntelliJ does not evaluate @Conditional.
    @SuppressWarnings("SpringTestingOverridenBeanResolveInspection")
    @MockitoBean
    protected JwtDecoder jwtDecoder;


    @MockitoBean
    protected KeycloakUserService keycloakUserService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Empties every table except Flyway's history, so no test sees data left behind by another.
     * <p>
     * JUnit runs this before the {@code @BeforeEach} methods of the subclass, so a subclass can still
     * create its own test data there. Referential integrity is switched off while truncating, so the
     * order of the tables does not matter and new tables are picked up automatically.
     * The statements are H2-specific: the test profile always runs on H2.
     */
    @BeforeEach
    void cleanDatabase() {
        List<String> tables = jdbcTemplate.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_type = 'BASE TABLE'
                  AND table_name <> 'flyway_schema_history'
                """, String.class);

        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        try {
            tables.forEach(table -> jdbcTemplate.execute("TRUNCATE TABLE " + table));
        } finally {
            jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }
    }

    /**
     * Makes the mocked decoder accept a token for the given user with the given Keycloak role,
     * in the same shape Keycloak issues it, and returns the matching Authorization header value.
     */
    protected String bearerTokenFor(UUID keycloakId, String role) {
        String tokenValue = "token-" + keycloakId;
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "none")
                .subject(keycloakId.toString())
                .claim("display_name", role + " " + keycloakId)
                .claim("email", keycloakId + "@test.test")
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();

        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
        return "Bearer " + tokenValue;
    }
}
