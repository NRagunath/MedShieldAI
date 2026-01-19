#!/bin/bash

echo "========================================"
echo "MediShieldAI - Quick Start Script"
echo "========================================"
echo ""

echo "Step 1: Starting Docker services..."
docker-compose up -d

echo ""
echo "Step 2: Waiting for services to be ready (30 seconds)..."
sleep 30

echo ""
echo "Step 3: Checking service health..."
docker-compose ps

echo ""
echo "========================================"
echo "Services are ready!"
echo "========================================"
echo ""
echo "Next steps:"
echo "1. Start the backend:"
echo "   cd backend"
echo "   mvn spring-boot:run"
echo ""
echo "2. In a new terminal, start the frontend:"
echo "   cd frontend"
echo "   npm install"
echo "   npm run dev"
echo ""
echo "3. Access the application:"
echo "   Frontend: http://localhost:5173"
echo "   Backend API: http://localhost:8080"
echo "   Swagger UI: http://localhost:8080/swagger-ui.html"
echo ""
echo "========================================"
