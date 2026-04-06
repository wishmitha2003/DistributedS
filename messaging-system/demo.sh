#!/bin/bash

echo "Starting Fault-Tolerant Distributed Messaging System..."

# Build the backend application
echo "Building Spring Boot application..."
cd backend
# If on windows use mvnw.cmd if available, else mvn
if command -v mvn.cmd &> /dev/null; then
    mvn.cmd clean package -DskipTests
else
    mvn clean package -DskipTests
fi
cd ..

# Start Docker Compose
echo "Starting ZooKeeper and 3 Nodes via Docker Compose..."
docker-compose up -d --build

# Wait for services to be ready
echo "Waiting for services to initialize (15 seconds)..."
sleep 15

# Open Frontend
echo "Opening Frontend..."
if [[ "$OSTYPE" == "msys" || "$OSTYPE" == "win32" ]]; then
    start frontend/index.html
elif [[ "$OSTYPE" == "darwin"* ]]; then
    open frontend/index.html
else
    xdg-open frontend/index.html
fi

echo "Demo is ready!"
