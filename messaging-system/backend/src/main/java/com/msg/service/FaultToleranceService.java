package com.msg.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class FaultToleranceService {

    @Autowired
    private ZooKeeperService zooKeeperService;

    public void simulateNodeFailure() throws Exception {
        zooKeeperService.simulateFailure();
    }
    
    public void recoverNode() throws Exception {
        zooKeeperService.recover();
    }
}
