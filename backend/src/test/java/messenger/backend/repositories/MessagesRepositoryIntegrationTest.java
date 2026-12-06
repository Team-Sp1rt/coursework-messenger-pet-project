package messenger.backend.repositories;

import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.dtos.MessageDto;
import messenger.backend.dtos.NewMessage;
import messenger.backend.exceptions.repostitories.ReposException;
import messenger.backend.exceptions.repostitories.NoSuchMessageException;
import messenger.backend.support.BaseDatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MessagesRepositoryIntegrationTest extends BaseDatabaseIntegrationTest {
    @Autowired
    MessagesRepository messagesRepository;

    @Test
    @DatabaseSetup (value = "/datasets/messages/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-insert.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    void insertNewMessageReturnsMessage() throws SQLException {
        NewMessage expected = new NewMessage(1L, 1L, "meow");
        MessageDto actual = messagesRepository.insertNewMessageReturnsMessage(expected);

        thenMessageShouldBeCorrect(expected, actual);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase (value = "/datasets/messages/after-insert-two.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    void insertNewMessageReturnsMessage_insertingTwoMessages_returnsMessagesWithIncreasingIDsAndCreatedAt() throws SQLException {
        NewMessage message = new NewMessage(1L, 1L, "meow");

        MessageDto firstMessage = messagesRepository.insertNewMessageReturnsMessage(message);
        MessageDto secondMessage = messagesRepository.insertNewMessageReturnsMessage(message);

        thenIDsAndCreatedAtShouldBeIncreasing(firstMessage, secondMessage);
    }

    @Test
    @DatabaseSetup (value = "/datasets/messages/after-insert-two.xml", type = DatabaseOperation.CLEAN_INSERT)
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
