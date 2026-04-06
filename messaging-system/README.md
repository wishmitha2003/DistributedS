# Fault-Tolerant Distributed Messaging System

This is a **Production-Ready** Java Spring Boot + ZooKeeper fault-tolerant messaging system featuring a unified HTML frontend dashboard.

## System Architecture

Highlights of the underlying architecture satisfying all requirements:

1. **Fault Tolerance**: Achieved via ZooKeeper ephemeral nodes. When a node process dies or loses connection, ZooKeeper immediately removes the ephemeral node. `ZooKeeperService` handles leader election (`LeaderLatch`) allowing seamless automatic failover.
2. **Data Replication & Consistency**: Utilizes ZooKeeper's consensus log to sequence operations (`ConsensusService`). Nodes use `PathChildrenCache` to subscribe to the leader's commits, replicating the `Message` model locally, ensuring Eventual Consistency with "Read-Your-Writes". Messages also feature deduplication checks (`MessageRepository.exists`).
3. **Time Synchronization**: Achieved through ZooKeeper monotonic counters (`DistributedAtomicLong`), giving each message a strictly ordered `logicalSequence` ensuring correct sequence reconstruction irrespective of any possible server clock skews.
4. **Consensus**: Writes must pass through ZooKeeper committing a Znode payload (representing Raft/Paxos consensus implementation backed by ZAB).
5. **Frontend UI**: Integrated tightly with WebSocket status broadcasts. Auto-discovers active nodes and visualizes replication metrics in real-time.

## Setup Instructions

### Pre-Requisites
- Docker & Docker Compose
- Java 17 & Maven (If running locally instead of Docker Compose)
- For the full 1-click experience, simply run `./demo.sh`

### How To Run

**Option 1: Using the provided script (Simplest)**
```bash
./demo.sh
```
*This builds the JARs, boots up ZooKeeper and 3 nodes on ports 8081, 8082, 8083 via Docker Compose, and automatically opens the dashboard.*

**Option 2: Manual Start**
1. Run `mvn clean package -DskipTests` inside `/backend`
2. Run `docker-compose up -d --build`
3. Open `frontend/index.html` in your web browser.

### Demonstration Guide
1. **Send Messages**: Use the "Messaging Center" to send messages. It connects to an active API node, writing to ZooKeeper consensus, which propagates the message sequentially to all nodes.
2. **Failover Demo**: In the dashboard, click **"Kill"** on Node 8081 (the typical initial leader). Watch the dashboard live-reload the node status to "Dead", shift the 👑 symbol to the newly elected leader immediately, and redirect API traffic silently. Click **"Restart"** on Node 8081 for it to recover sequence and rejoin the cluster.
3. **Load Test**: Click the **"Run 1K msg/sec Load Test"** button to view chart telemetry mimicking a huge volume sync.
4. **Time Sync**: Notice the Strictly Ordered Sequence displayed alongside each text message, completely immune to distributed clock drift thanks to ZooKeeper's total order coordination.
