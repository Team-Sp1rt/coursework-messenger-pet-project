package messenger.backend.repositories;

import messenger.backend.support.BaseDatabaseIntegrationTest;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.sql.SQLException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ChatMembersRepositoryIntegrationTest  extends BaseDatabaseIntegrationTest {
    @Autowired
    ChatMembersRepository chatMembersRepository;

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    @ExpectedDatabase(value = "/datasets/chat_members/after-insert.xml", assertionMode = DatabaseAssertionMode.NON_STRICT)
    void insertNewChatMember() throws SQLException {
        chatMembersRepository.insertNewChatMember(1L, 1L);
        chatMembersRepository.insertNewChatMember(1L, 2L);
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/before-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    void insertingNewChatMember_insertingSameDataTwice_throwsSQLException() {
        assertThrows(SQLException.class, () -> {
            chatMembersRepository.insertNewChatMember(1L, 1L);
            chatMembersRepository.insertNewChatMember(1L, 1L);
        });
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    void getAllMembersOfTheChat() throws SQLException {
        Set<Long> expected = Set.of(1L, 2L);
        Set<Long> actual = chatMembersRepository.getAllMembersOfTheChat(1L);

        assertEquals(expected, actual);
    }

    @Test
    @DatabaseSetup(value = "/datasets/chat_members/after-insert.xml", type = DatabaseOperation.CLEAN_INSERT)
    void getAllChatsOfTheMember() throws SQLException {
        Set<Long> expected = Set.of(1L);
        Set<Long> actual = chatMembersRepository.getAllChatsOfTheMember(1L);

        assertEquals(expected, actual);
    }
}
