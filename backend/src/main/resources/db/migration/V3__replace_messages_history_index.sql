CREATE INDEX idx_messages_chat_message_id
    ON messages (chat_id, id DESC);

DROP INDEX idx_messages_chat_created_at_id;