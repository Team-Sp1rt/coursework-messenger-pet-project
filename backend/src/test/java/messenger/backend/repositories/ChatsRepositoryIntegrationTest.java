package messenger.backend.repositories;

import messenger.backend.support.BaseDatabaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;


public class ChatsRepositoryIntegrationTest  extends BaseDatabaseIntegrationTest {
    @Autowired
    ChatsRepository chatsRepository;

    @Test
    void insertNewChatReturnsChatID_IDsShouldBeIncrementing() throws SQLException {
        Long firstID = chatsRepository.insertNewChatReturnsChatID();
        Long secondID = chatsRepository.insertNewChatReturnsChatID();

        assertEquals(firstID + 1, secondID);
    }
}
