package com.msg.service;

import org.apache.curator.framework.CuratorFramework;
import org.apache.zookeeper.CreateMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.msg.model.Message;

import java.util.List;

@Service
public class ConsensusService {

    private static final Logger log = LoggerFactory.getLogger(ConsensusService.class);

    @Autowired
    private CuratorFramework zkClient;

    private final ObjectMapper mapper = new ObjectMapper();

    public void commitMessage(Message message) throws Exception {
        if (zkClient.checkExists().forPath("/messaging/consensus/log") == null) {
            zkClient.create().creatingParentsIfNeeded().forPath("/messaging/consensus/log");
        }
        
        String payload = mapper.writeValueAsString(message);
        zkClient.create().withMode(CreateMode.PERSISTENT_SEQUENTIAL)
                .forPath("/messaging/consensus/log/commit-", payload.getBytes());
        log.info("Message committed to consensus log: {}", message.getMessageId());
    }
    
    public List<String> getCommittedMessages() throws Exception {
        if (zkClient.checkExists().forPath("/messaging/consensus/log") == null) {
            return List.of();
        }
        return zkClient.getChildren().forPath("/messaging/consensus/log");
    }
}
