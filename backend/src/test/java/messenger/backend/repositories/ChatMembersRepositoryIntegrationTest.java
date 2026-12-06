package messenger.backend.repositories;

import messenger.backend.dtos.User;
import messenger.backend.support.BaseDatabaseIntegrationTest;
import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.DatabaseTearDown;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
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

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ChatMembersRepositoryIntegrationTest  extends BaseDatabaseIntegrationTest {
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
    ChatMembersRepository chatMembersRepository;

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase(value = "/datasets/chat_members/after-insert.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewChatMember() throws SQLException {
        chatMembersRepository.insertNewChatMember(1L, 1L);
        chatMembersRepository.insertNewChatMember(1L, 2L);
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void insertingNewChatMember_insertingSameDataTwice_throwsSQLException() throws SQLException {
        assertThrows(SQLException.class, () -> {
            chatMembersRepository.insertNewChatMember(1L, 1L);
            chatMembersRepository.insertNewChatMember(1L, 1L);
        });
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void getAllMembersOfTheChat() throws SQLException {
        Set<Long> expected = Set.of(1L, 2L);
        Set<Long> actual = chatMembersRepository.getAllMembersOfTheChat(1L);

        assertEquals(expected, actual);
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void getAllChatsOfTheMember() throws SQLException {
        Set<Long> expected = Set.of(1L);
        Set<Long> actual = chatMembersRepository.getAllChatsOfTheMember(1L);

        assertEquals(expected, actual);
    }
}
