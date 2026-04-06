package com.msg.config;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZooKeeperConfig {

    private static final Logger log = LoggerFactory.getLogger(ZooKeeperConfig.class);

    @Value("${zk.servers}")
    private String zkServers;

    @Bean(initMethod = "start", destroyMethod = "close")
    public CuratorFramework curatorFramework() {
        log.info("Connecting to ZooKeeper at {}", zkServers);
        return CuratorFrameworkFactory.builder()
                .connectString(zkServers)
                .sessionTimeoutMs(5000)
                .connectionTimeoutMs(2000)
                .retryPolicy(new ExponentialBackoffRetry(1000, 3))
                .build();
    }
}
