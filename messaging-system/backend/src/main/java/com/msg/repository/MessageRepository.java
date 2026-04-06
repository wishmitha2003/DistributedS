package com.msg.repository;

import com.msg.model.Message;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class MessageRepository {
    // conversationId -> list of messages
    private final Map<String, List<Message>> store = new ConcurrentHashMap<>();

    public synchronized void save(Message message) {
        store.computeIfAbsent(message.getConversationId(), k -> new ArrayList<>()).add(message);
    }

    public List<Message> findByConversationId(String conversationId) {
        return store.getOrDefault(conversationId, new ArrayList<>());
    }
    
    public List<Message> findAll() {
        return store.values().stream().flatMap(List::stream).collect(Collectors.toList());
    }
    
    public boolean exists(String conversationId, String messageId) {
        return findByConversationId(conversationId).stream()
                .anyMatch(m -> m.getMessageId().equals(messageId));
    }

    public synchronized void clearConversation(String conversationId) {
        store.remove(conversationId);
    }

    public synchronized void clearAll() {
        store.clear();
    }
}
