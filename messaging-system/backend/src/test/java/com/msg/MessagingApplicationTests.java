package com.msg;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MessagingApplicationTests {

    @Container
    public static GenericContainer<?> zookeeper = new GenericContainer<>(DockerImageName.parse("zookeeper:3.8.3"))
            .withExposedPorts(2181)
            .withEnv("ZOO_MY_ID", "1");

    @DynamicPropertySource
    static void zookeeperProperties(DynamicPropertyRegistry registry) {
        registry.add("zk.servers", () -> zookeeper.getHost() + ":" + zookeeper.getMappedPort(2181));
    }

    @Test
    void contextLoads() {
        // Assert that context loads and ZooKeeper is running
        assertThat(zookeeper.isRunning()).isTrue();
    }
}
