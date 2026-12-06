package messenger.backend.repositories;

import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.exceptions.repostitories.NoSuchUserException;
import messenger.backend.support.BaseDatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AuthorisationRepositoryIntegrationTest extends BaseDatabaseIntegrationTest {
    @Autowired
    AuthorisationRepository authorisationRepository;

    @Test
    @ExpectedDatabase(value = "/datasets/auth/auth-after.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    void insertNewAuthorisation() throws SQLException {
        String login = "meow";
        String passwordHash = "meow-meow";
        authorisationRepository.insertNewAuthorisationReturnsUserID(login, passwordHash);
    }

    @Test
    @DatabaseSetup(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.CLEAN_INSERT)
    void insertNewAuthorisation_SpecifiedLoginIsAlreadyInDB_throwsSQLException() {
        assertThrows(SQLException.class, () -> {
            authorisationRepository.insertNewAuthorisationReturnsUserID("meow", "meow-meow");
        });
    }

    @Test
    @DatabaseSetup(value = "/datasets/auth/auth-before.xml", type = DatabaseOperation.CLEAN_INSERT)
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
