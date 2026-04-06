package com.msg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.msg.model.Message;
import com.msg.repository.MessageRepository;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.cache.CuratorCache;
import org.apache.curator.framework.recipes.cache.CuratorCacheListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MessageReplicationService {

    private static final Logger log = LoggerFactory.getLogger(MessageReplicationService.class);

    @Autowired
    private CuratorFramework zkClient;
    
    @Autowired
    private MessageRepository repository;
    
    @Autowired
    private ConsensusService consensusService;

    @Autowired
    private TimeSyncService timeSyncService;

    @Value("${server.port}")
    private String serverPort;

    private CuratorCache logCache;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Pattern PORT_PATTERN = Pattern.compile("(\\d{4,5})");

    @PostConstruct
    public void init() throws Exception {
        if (zkClient.checkExists().forPath("/messaging/consensus/log") == null) {
            zkClient.create().creatingParentsIfNeeded().forPath("/messaging/consensus/log");
        }

        logCache = CuratorCache.build(zkClient, "/messaging/consensus/log");
        CuratorCacheListener listener = CuratorCacheListener.builder()
            .forCreates(childData -> {
                String path = childData.getPath();
                if (path == null || !path.contains("/commit-")) {
                    return;
                }

                byte[] data = childData.getData();
                if (data != null && data.length > 0) {
                    try {
                        Message msg = mapper.readValue(data, Message.class);
                        // Deduplication check
                        if (!repository.exists(msg.getConversationId(), msg.getMessageId())) {
                            repository.save(msg);
                            log.info("Replicated and saved message: {}", msg.getMessageId());
                        } else {
                            log.info("Duplicate message ignored: {}", msg.getMessageId());
                        }
                    } catch (Exception e) {
                        log.warn("Skipping malformed replicated entry at {}", path);
                    }
                }
            })
            .build();
        logCache.listenable().addListener(listener);
        logCache.start();
    }
    
    public Message handleIncomingMessage(Message msg) throws Exception {
        if (!isPortActive(serverPort)) {
            throw new IllegalStateException("Sender node is unavailable and cannot send messages until recovered");
        }

        String senderPort = extractPort(msg.getSender());
        if (senderPort != null && !isPortActive(senderPort)) {
            throw new IllegalStateException("Selected sender is unavailable and cannot send messages until recovered");
        }

        String receiverPort = msg.getReceiver() == null ? null : msg.getReceiver().trim();
        if (receiverPort != null && !receiverPort.isEmpty() && !isPortActive(receiverPort)) {
            throw new IllegalStateException("Recipient is unavailable and cannot receive messages until recovered");
        }

        msg.setLogicalSequence(timeSyncService.getNextLogicalTimestamp());
        msg.setTimestamp(System.currentTimeMillis());
        consensusService.commitMessage(msg);
        return msg;
    }

    private boolean isPortActive(String port) throws Exception {
        if (port == null) {
            return false;
        }
        List<String> activeNodes = zkClient.getChildren().forPath("/messaging/nodes");
        String normalizedPort = port.trim();
        for (String node : activeNodes) {
            if (node != null && normalizedPort.equals(node.trim())) {
                return true;
            }
        }
        return false;
    }

    private String extractPort(String sender) {
        if (sender == null) {
            return null;
        }
        Matcher matcher = PORT_PATTERN.matcher(sender);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
