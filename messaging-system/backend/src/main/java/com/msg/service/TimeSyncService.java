package com.msg.service;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.atomic.AtomicValue;
import org.apache.curator.framework.recipes.atomic.DistributedAtomicLong;
import org.apache.curator.retry.RetryNTimes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class TimeSyncService {
    
    @Autowired
    private CuratorFramework zkClient;
    
    private DistributedAtomicLong sequenceGenerator;
    
    @PostConstruct
    public void init() {
        sequenceGenerator = new DistributedAtomicLong(zkClient, "/messaging/sequences/global", new RetryNTimes(3, 100));
    }
    
    public long getNextLogicalTimestamp() throws Exception {
        AtomicValue<Long> value = sequenceGenerator.increment();
        if (value.succeeded()) {
            return value.postValue();
        } else {
            throw new RuntimeException("Failed to generate logical clock");
        }
    }
}
