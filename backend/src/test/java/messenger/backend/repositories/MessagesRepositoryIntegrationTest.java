package messenger.backend.repositories;

import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.DatabaseTearDown;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.dtos.MessageDto;
import messenger.backend.dtos.NewMessage;
import messenger.backend.exceptions.repostitories.ReposException;
import messenger.backend.exceptions.repostitories.NoSuchMessageException;
import messenger.backend.support.BaseDatabaseIntegrationTest;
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

import static org.junit.jupiter.api.Assertions.*;

public class MessagesRepositoryIntegrationTest extends BaseDatabaseIntegrationTest {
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
    MessagesRepository messagesRepository;

    @Test
    @DatabaseSetup (value = "/datasets/messages/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-insert.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown (value = "/datasets/messages/after-insert.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewMessageReturnsMessage() throws SQLException {
        NewMessage expected = new NewMessage(1L, 1L, "meow");
        MessageDto actual = messagesRepository.insertNewMessageReturnsMessage(expected);

        thenMessageShouldBeCorrect(expected, actual);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-insert-two.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown (value = "/datasets/messages/after-insert-two.xml", type = DatabaseOperation.DELETE_ALL)
    void insertNewMessageReturnsMessage_insertingTwoMessages_returnsMessagesWithIncreasingIDsAndCreatedAt() throws SQLException {
        NewMessage message = new NewMessage(1L, 1L, "meow");

        MessageDto firstMessage = messagesRepository.insertNewMessageReturnsMessage(message);
        MessageDto secondMessage = messagesRepository.insertNewMessageReturnsMessage(message);

        thenIDsAndCreatedAtShouldBeIncreasing(firstMessage, secondMessage);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/after-insert-two.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown (value = "/datasets/messages/after-insert-two.xml", type = DatabaseOperation.DELETE_ALL)
    void getLastNMessagesInTheChat() throws SQLException {
        List<NewMessage> expected = List.of(
                new NewMessage(1L, 1L, "meow"),
                new NewMessage(1L, 1L, "meow")
        );
        List<MessageDto> actual = messagesRepository.getLastNMessagesInTheChat(10, 1L);

        thenMessagesListShouldBeCorrect(expected, actual);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.DELETE_ALL)
    void getNMessagesInTheChatBeforeMessageWithID() throws SQLException {
        List<NewMessage> expected = List.of(
                new NewMessage(1L, 1L, "meow"),
                new NewMessage(1L, 1L, "meow")
        );
        List<MessageDto> actual = messagesRepository.getNMessagesInTheChatBeforeMessageWithID(10, 1L, 3L);

        thenMessagesListShouldBeCorrect(expected, actual);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.CLEAN_INSERT)
    @DatabaseTearDown (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.DELETE_ALL)
    void getUserIDByMessageID_ReturnsCorrectUserID() throws SQLException, ReposException {
        Long expected = 1L;
        Long actual = messagesRepository.getUserIDByMessageID(1L);

        assertEquals(expected, actual);
    }

    @Test
    void getUserIDByMessageID_noMessageWithSuchID_ThrowsNoSuchMessageException() {
        assertThrows(NoSuchMessageException.class, () -> messagesRepository.getUserIDByMessageID(67L));
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-update.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown (value = "/datasets/messages/after-update.xml", type = DatabaseOperation.DELETE_ALL)
    void editMessageReturnsMessage_returnsCorrectMessage() throws SQLException, NoSuchMessageException {
        NewMessage expected = new NewMessage(1L, 1L, "woof");
        MessageDto actual = messagesRepository.editMessageReturnsMessage(1L, "woof");

        thenMessageShouldBeCorrect(expected, actual);
    }

    @Test
    void editMessageReturnsMessage_editingNonExistingMessage_throwsNoSuchMessageException() {
        assertThrows(NoSuchMessageException.class, () -> messagesRepository.editMessageReturnsMessage(1L, "woof"));
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/get-user.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-delete.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    @DatabaseTearDown (value = "/datasets/messages/after-delete.xml", type = DatabaseOperation.DELETE_ALL)
    void deleteMessage() throws SQLException {
        messagesRepository.deleteMessage(1L);
    }

    //TODO: ай гес странно, потом разберёмся
    @Test
    void deleteMessage_deletingNonExistingMessage_doesNotThrow() {
        assertDoesNotThrow(() -> messagesRepository.deleteMessage(1L));
    }

    private void thenMessageShouldBeCorrect(NewMessage expected, MessageDto actual) {
        assertEquals(expected.chatID(), actual.chatID());
        assertEquals(expected.userID(), actual.userID());
        assertEquals(expected.content(), actual.content());
    }

    private void thenIDsAndCreatedAtShouldBeIncreasing(MessageDto firstMessage, MessageDto secondMessage) {
        assertTrue(firstMessage.id() < secondMessage.id());
        assertTrue(firstMessage.createdAt().before(secondMessage.createdAt()));
    }

    private void thenMessagesListShouldBeCorrect(List<NewMessage> expected, List<MessageDto> actual) {
        assertEquals(expected.size(), actual.size());
        thenMessageShouldBeCorrect(expected.getFirst(), actual.getFirst());
        thenMessageShouldBeCorrect(expected.getLast(), actual.getLast());
    }
}
