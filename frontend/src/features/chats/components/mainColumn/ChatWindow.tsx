import styles from '../../styles/ChatWindow.module.scss'
import ChatWindowHeader from './ChatWindowHeader'
import MessagesList from './MessagesList'
import MessageInput from './MessageInput'
import type { Chat, ChatMessageUI, UserSummary } from '../../types'
import { useEffect } from 'react'

interface ChatWindowProps {
    chat: Chat | null
    draftUser?: UserSummary | null
    messages: ChatMessageUI[]
    hasMoreHistory: boolean
    isLoadingOlder: boolean
    onLoadMore: () => void
    onSend: (content: string) => void
    onClose: () => void
    onEditMessage: (message: ChatMessageUI) => void
    onDeleteMessage: (messageId: string) => void
    editingMessage: ChatMessageUI | null
    onSubmitEdit: (content: string) => void
    onCancelEdit: () => void
}

function ChatWindow({ chat, draftUser, messages, hasMoreHistory, isLoadingOlder, onLoadMore, onSend, onClose, onEditMessage, onDeleteMessage, editingMessage, onSubmitEdit, onCancelEdit }: ChatWindowProps) {
    const isOpen = !!chat || !!draftUser;

    useEffect(() => {
        if (!isOpen) return;

        const handleKeyDown = (e: KeyboardEvent) => {
            if (e.key === 'Escape' && !editingMessage) {
                onClose();
            }
        };

        document.addEventListener('keydown', handleKeyDown);
        return () => document.removeEventListener('keydown', handleKeyDown);
    }, [isOpen, onClose, editingMessage]);

    if (!isOpen) {
        return (
            <div className={styles.chatWindow}>
                <div className={styles.emptyState}>
                    <span className={styles.emptyStateTitle}>Выберите чат</span>
                    <span className={styles.emptyStateSubtitle}>
                        Начните переписку из списка слева или найдите собеседника через поиск
                    </span>
                </div>
            </div>
        )
    }

    const headerChat: Chat = chat ?? {
        id: `draft-${draftUser!.id}`,
        name: draftUser!.username,
        lastMessage: '',
        time: '',
        lastMessageAt: null,
        lastMessageId: null,
    };

    return (
        <div className={styles.chatWindow}>
            <ChatWindowHeader chat={headerChat} />
            <MessagesList
                chatId={headerChat.id}
                messages={messages}
                hasMore={hasMoreHistory}
                isLoadingOlder={isLoadingOlder}
                onLoadMore={onLoadMore}
                onEditMessage={onEditMessage}
                onDeleteMessage={onDeleteMessage}
            />
            <MessageInput
                onSend={onSend}
                editingMessage={editingMessage}
                onSubmitEdit={onSubmitEdit}
                onCancelEdit={onCancelEdit}
            />
        </div>
    )
}

export default ChatWindow;