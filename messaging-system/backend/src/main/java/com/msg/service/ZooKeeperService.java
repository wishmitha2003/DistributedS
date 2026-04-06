package com.msg.service;

import com.msg.controller.StatusWebSocketHandler;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.leader.LeaderLatch;
import org.apache.zookeeper.CreateMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ZooKeeperService {

    private static final Logger log = LoggerFactory.getLogger(ZooKeeperService.class);
    
    @Autowired
    private CuratorFramework zkClient;
    
    @Autowired
    private StatusWebSocketHandler webSocketHandler;
    
    @Value("${server.port}")
    private String serverPort;

    private static final List<String> KNOWN_PORTS = Arrays.asList("8081", "8082", "8083");
    
    private LeaderLatch leaderLatch;
    private String nodeId;
    private String nodePath;

    @PostConstruct
    public void init() throws Exception {
        this.serverPort = this.serverPort == null ? "" : this.serverPort.trim();
        this.nodeId = InetAddress.getLocalHost().getHostAddress() + ":" + serverPort;
        this.nodePath = "/messaging/nodes/" + serverPort;
        
        if (zkClient.checkExists().forPath("/messaging/nodes") == null) {
            zkClient.create().creatingParentsIfNeeded().forPath("/messaging/nodes");
        }
        if (zkClient.checkExists().forPath("/messaging/leader") == null) {
            zkClient.create().creatingParentsIfNeeded().forPath("/messaging/leader");
        }

        registerNode();

        leaderLatch = new LeaderLatch(zkClient, "/messaging/leader", nodeId);
        leaderLatch.start();
        
        log.info("Started ZooKeeperService for node {}", nodeId);
    }
    
    public void registerNode() throws Exception {
        if (zkClient.checkExists().forPath(nodePath) == null) {
            zkClient.create().withMode(CreateMode.EPHEMERAL).forPath(nodePath, "ACTIVE".getBytes());
        } else {
            zkClient.setData().forPath(nodePath, "ACTIVE".getBytes());
        }
    }

    @PreDestroy
    public void cleanup() {
        try {
            if (leaderLatch != null) {
                leaderLatch.close();
            }
            if (zkClient.checkExists().forPath(nodePath) != null) {
                zkClient.delete().forPath(nodePath);
            }
        } catch (Exception e) {
            log.error("Error during cleanup", e);
        }
    }

    public boolean isLeader() {
        return leaderLatch.hasLeadership();
    }
    
    public String getLeader() throws Exception {
        try {
            return leaderLatch.getLeader().getId().trim();
        } catch (Exception e) {
            return "UNKNOWN";
        }
    }
    
    public List<String> getActiveNodes() throws Exception {
        List<String> raw = zkClient.getChildren().forPath("/messaging/nodes");
        List<String> clean = new ArrayList<>();
        for (String node : raw) {
            if (node != null && !node.trim().isEmpty()) {
                clean.add(node.trim());
            }
        }
        return clean;
    }

    public Map<String, String> getNodeStateMap(List<String> activeNodes) {
        List<String> normalized = activeNodes.stream().map(String::trim).collect(Collectors.toList());
        Map<String, String> nodesMap = new HashMap<>();
        for (String port : KNOWN_PORTS) {
            nodesMap.put(port, normalized.contains(port) ? "ACTIVE" : "DEAD");
        }
        return nodesMap;
    }
    
    public void simulateFailure() throws Exception {
        if (zkClient.checkExists().forPath(nodePath) != null) {
            zkClient.delete().forPath(nodePath);
            if (leaderLatch != null && leaderLatch.hasLeadership()) {
                leaderLatch.close();
                leaderLatch = new LeaderLatch(zkClient, "/messaging/leader", nodeId);
            }
        }
    }
    
    public void recover() throws Exception {
        registerNode();
        if (leaderLatch.getState() != LeaderLatch.State.STARTED) {
            leaderLatch.start();
        }
    }

    @Scheduled(fixedRate = 2000)
    public void broadcastStatus() {
        try {
            Map<String, Object> status = new HashMap<>();
            status.put("leader", getLeader());
            status.put("isLeader", isLeader());
            status.put("nodeId", nodeId);
            status.put("port", serverPort);
            
            List<String> activeNodes = getActiveNodes();
            status.put("activeNodes", activeNodes);

            status.put("nodes", getNodeStateMap(activeNodes));
            
            webSocketHandler.broadcastStatus(status);
        } catch (Exception e) {
            log.warn("Cluster status check failed: {}", e.getMessage());
        }
    }
}
