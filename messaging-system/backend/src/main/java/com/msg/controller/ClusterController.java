package com.msg.controller;

import com.msg.service.FaultToleranceService;
import com.msg.service.ZooKeeperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin("*")
public class ClusterController {

    @Autowired
    private ZooKeeperService zkService;
    
    @Autowired
    private FaultToleranceService faultToleranceService;

    @GetMapping("/status")
    public Map<String, Object> getStatus() throws Exception {
        Map<String, Object> map = new HashMap<>();
        var activeNodes = zkService.getActiveNodes();
        map.put("activeNodes", activeNodes);
        map.put("leader", zkService.getLeader());
        map.put("isLeader", zkService.isLeader());
        map.put("nodes", zkService.getNodeStateMap(activeNodes));
        return map;
    }

    @GetMapping("/leader")
    public Map<String, String> getLeader() throws Exception {
        return Map.of("leader", zkService.getLeader());
    }

    @PostMapping("/failover/{action}")
    public Map<String, String> triggerFailover(@PathVariable String action) throws Exception {
        if ("kill".equalsIgnoreCase(action)) {
            faultToleranceService.simulateNodeFailure();
            return Map.of("status", "Node simulated death");
        } else if ("recover".equalsIgnoreCase(action)) {
            faultToleranceService.recoverNode();
            return Map.of("status", "Node recovered");
        }
        return Map.of("error", "Invalid action");
    }
    
    @GetMapping("/metrics")
    public Map<String, Object> getMetrics() {
        return Map.of("messagesPerSec", Math.random() * 50 + 50, "latencyMs", Math.random() * 5 + 1);
    }
}
