package messenger.backend.repositories;

import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.*;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.dtos.User;
import messenger.backend.exceptions.repostitories.NoSuchUserException;
import messenger.backend.generated.model.UserSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestExecutionListeners;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Import(DbUnitTestConfig.class)
@TestExecutionListeners(value = DbUnitTestExecutionListener.class, mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class UserRepositoryIntegrationTest {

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
    UserRepository userRepository;

    @Test
    @DatabaseSetup(value = "/datasets/user/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase(value = "/datasets/user/after-insert.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewUser() throws SQLException {
        User newUser = new User(1L, "meow", "", LocalDate.of(2000, 1, 1));
        userRepository.insertNewUser(newUser);
    }

    @Test
    @DatabaseSetup(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void getUserById()throws SQLException, NoSuchUserException {
        User expected = new User (1L, "meow", "", LocalDate.of(2000, 1, 1));
        User actual = userRepository.getUserByID(1L);

        assertEquals(expected, actual);
    }

    @Test
    void getUserByIDTest_incorrectID_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> userRepository.getUserByID(67L));
    }

    @Test
    @DatabaseSetup(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void getUserSummaryByID() throws SQLException, NoSuchUserException {
        UserSummary expected = new UserSummary (1L, "meow");
        UserSummary actual = userRepository.getUserSummaryByID(1L);

        assertEquals(expected, actual);
    }

    @Test
    void getUserSummaryByIDTest_incorrectID_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> userRepository.getUserSummaryByID(13L));
    }

    @Test
    @DatabaseSetup(value = "/datasets/user/get-user-summaries.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/user/get-user-summaries.xml", type = DatabaseOperation.DELETE_ALL)
    void getUserSummariesByIDs() throws SQLException, NoSuchUserException {
        List<UserSummary> expected = List.of(
                new UserSummary(1L, "meow"),
                new UserSummary(2L, "woof"),
                new UserSummary(3L, "oink")
        );
        List<UserSummary> actual = userRepository.getUserSummariesByIDs(Set.of(1L, 2L, 3L));

        assertEquals(expected, actual);
    }

    @Test
    @DatabaseSetup(value = "/datasets/user/get-n-user-summaries-starting-with-substring.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/user/get-n-user-summaries-starting-with-substring.xml", type = DatabaseOperation.DELETE_ALL)
    void getNUserSummariesStartingWithSubstring() throws SQLException, NoSuchUserException {
        List<UserSummary> expected = new ArrayList<>(List.of(
                new UserSummary(3L, "123meow-meow"),
                new UserSummary(1L, "meow"),
                new UserSummary(2L, "meow-meow"),
                new UserSummary(4L, "meow-meow-meow"))
        );
        List<UserSummary> actual = userRepository.getNUserSummariesOfUsersWithSubstringInUsername("meow", 5);

        assertEquals(expected, actual);
    }

    //TODO: странное поведение, чёт фигню я делал тогда видимо надо поправить потом
    @Test
    void getNUserSummariesStartingWithSubstring_noUsersWithSimilarUsername_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> userRepository.getNUserSummariesOfUsersWithSubstringInUsername("oink", 13));
    }

    @Test
    @DatabaseSetup(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/user/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void changeUserBioByIDReturnsUser() throws SQLException, NoSuchUserException {
        User expected = new User(1L, "meow", "meow-meow-meow", LocalDate.of(2000, 1, 1));
        User actual = userRepository.changeUserBioByIDReturnsUser(1L, "meow-meow-meow");

        assertEquals(expected, actual);
    }

    @Test
    void changeUserBioByID_editingNotExistingUser_throwsNoSuchUserException() {
        assertThrows(NoSuchUserException.class, () -> userRepository.changeUserBioByIDReturnsUser(52L, "meow-meow-meow"));
    }
}
