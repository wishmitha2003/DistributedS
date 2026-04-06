package com.msg.controller;

import com.msg.model.Message;
import com.msg.repository.MessageRepository;
import com.msg.service.MessageReplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/messages")
@CrossOrigin("*")
public class MessageController {

    @Autowired
    private MessageReplicationService replicationService;
    
    @Autowired
    private MessageRepository repository;

    @PostMapping("/send/{receiver}")
    public Message sendMessage(@PathVariable String receiver, @RequestBody Message message) throws Exception {
        if (message.getMessageId() == null) {
            message.setMessageId(UUID.randomUUID().toString());
        }
        message.setReceiver(receiver);
        try {
            return replicationService.handleIncomingMessage(message);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @GetMapping("/{conversationId}")
    public List<Message> getMessages(@PathVariable String conversationId) {
        return repository.findByConversationId(conversationId);
    }

    @GetMapping("/{conversationId}/receiver/{receiver}")
    public List<Message> getMessagesForReceiver(@PathVariable String conversationId, @PathVariable String receiver) {
        return repository.findByConversationId(conversationId).stream()
                .filter(m -> receiver.equals(m.getReceiver()))
                .collect(Collectors.toList());
    }

    @GetMapping("/{conversationId}/sender/{sender}")
    public List<Message> getMessagesFromSender(@PathVariable String conversationId, @PathVariable String sender) {
        return repository.findByConversationId(conversationId).stream()
                .filter(m -> sender.equals(m.getSender()))
                .collect(Collectors.toList());
    }
    
    @GetMapping("/all")
    public List<Message> getAllMessages() {
        return repository.findAll();
    }

    @DeleteMapping("/{conversationId}")
    public Map<String, String> resetConversation(@PathVariable String conversationId) {
        repository.clearConversation(conversationId);
        return Map.of("status", "cleared", "conversationId", conversationId);
    }

    @DeleteMapping("/all")
    public Map<String, String> resetAllMessages() {
        repository.clearAll();
        return Map.of("status", "cleared", "scope", "all");
    }
}
