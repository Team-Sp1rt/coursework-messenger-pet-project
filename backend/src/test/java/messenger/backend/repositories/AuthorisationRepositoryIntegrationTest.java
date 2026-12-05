package messenger.backend.repositories;

import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.DatabaseTearDown;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.exceptions.repostitories.NoSuchUserException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestExecutionListeners;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@TestExecutionListeners(
        value = DbUnitTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS
)
@SpringBootTest
@Testcontainers
public class AuthorisationRepositoryIntegrationTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withDatabaseName("messenger")
            .withUsername("messenger")
            .withPassword("messenger");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    AuthorisationRepository authorisationRepository;

    @Test
    @ExpectedDatabase(value = "/datasets/auth/auth-after.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown(value = "/datasets/auth/auth-after.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewAuthorisation() throws SQLException {
        String login = "meow";
        String passwordHash = "meow-meow";
        authorisationRepository.insertNewAuthorisationReturnsUserID(login, passwordHash);
    }

    @Test
    @DatabaseSetup(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewAuthorisation_SpecifiedLoginIsAlreadyInDB_throwsSQLException() {
        assertThrows(SQLException.class, () -> {
            authorisationRepository.insertNewAuthorisationReturnsUserID("meow", "meow-meow");
        });
    }

    @Test
    @DatabaseSetup(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.DELETE_ALL)
    void getUserIDByLogin() throws SQLException, NoSuchUserException {
        Long expected = 1L;
        Long actual = authorisationRepository.getUserIDByLogin("meow");
        assertEquals(expected, actual);
    }

    @Test
    void getUserIDByLogin_noUserWithSpecifiedLogin_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> authorisationRepository.getUserIDByLogin("meow"));
    }

    @Test
    @DatabaseSetup(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.DELETE_ALL)
    void getPasswordHashByLogin() throws SQLException, NoSuchUserException {
        String expected = "meow-meow";
        String actual = authorisationRepository.getPasswordHashByLogin("meow");
        assertEquals(expected, actual);
    }

    @Test
    void getPasswordHashByLogin_noUserWithSpecifiedLogin_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> authorisationRepository.getPasswordHashByLogin("meow"));
    }
}
