# MediShieldAI - Rural Emergency Health Assistant

A production-grade rural emergency health assistant enabling offline-first emergency support, AI-powered first-aid guidance, and real-time doctor consultation.

## 🚀 Features

- **AI First-Aid Assistant**: GPT-powered chatbot for emergency guidance (CPR, bleeding, choking, burns)
- **Offline Maps**: Pre-loaded medical facilities with GPS navigation
- **Emergency SOS**: SMS broadcast with GPS and medical info
- **Telemedicine**: Video/voice/chat consultations with doctors
- **AI Triage**: Symptom assessment and urgency scoring
- **Disease Outbreak Detection**: Geospatial clustering of symptoms
- **Offline-First**: Works without internet for critical features

## 🛠️ Technology Stack

### Backend
- Java 17 + Spring Boot 3
- PostgreSQL 15 + PostGIS
- Redis for caching
- JWT authentication

### Frontend
- React 18 + Vite
- Tailwind CSS
- Leaflet.js for maps
- IndexedDB for offline storage

### Integrations
- OpenAI GPT-4 (AI guidance)
- Twilio (SMS/Voice calls)
- Jitsi Meet (Video conferencing)
- Mapbox/OSM (Offline maps)
- Firebase Storage (File storage)

## 📋 Prerequisites

- Java 17 or higher
- Node.js 18 or higher
- PostgreSQL 15 with PostGIS extension
- Redis (optional, for caching)
- Docker & Docker Compose (recommended)

## 🚀 Quick Start

### Using Docker Compose (Recommended)

```bash
# Clone the repository
git clone https://github.com/yourusername/MedShieldAI.git
cd MedShieldAI

# Create .env file
cp .env.example .env
# Edit .env with your API keys

# Start all services
docker-compose up -d

# Access the application
# Frontend: http://localhost
# Backend: http://localhost:8080
# Database: localhost:5432
```

### Manual Setup

#### Backend Setup

```bash
cd backend

# Install dependencies and build
mvn clean install

# Run the application
mvn spring-boot:run
```

#### Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Start development server
npm run dev
```

## 🔧 Configuration

### Backend Configuration

Create `backend/src/main/resources/application.properties`:

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/medshield
spring.datasource.username=medshield
spring.datasource.password=changeme

# OpenAI
openai.api.key=your-openai-api-key
openai.api.url=https://api.openai.com/v1/chat/completions

# Twilio
twilio.account.sid=your-twilio-sid
twilio.auth.token=your-twilio-token
twilio.phone.number=your-twilio-phone

# JWT
jwt.secret=your-secret-key-change-in-production
jwt.expiration=86400000
```

### Frontend Configuration

Create `frontend/.env`:

```env
VITE_API_URL=http://localhost:8080
VITE_MAPBOX_TOKEN=your-mapbox-token
```

## 📚 API Documentation

Once the backend is running, access Swagger UI at:
```
http://localhost:8080/swagger-ui.html
```

## 🧪 Testing

### Backend Tests
```bash
cd backend
mvn test
```

### Frontend Tests
```bash
cd frontend
npm test
```

## 📦 Deployment

### Local Development with Docker Compose

```bash
# Start all services
docker-compose up -d

# Access the application
# Frontend: http://localhost
# Backend: http://localhost:8080
```

### Production Deployment

See [DEPLOYMENT.md](DEPLOYMENT.md) for comprehensive deployment guide including:
- Kubernetes deployment
- Cloud deployment scripts
- Environment configuration
- Scaling guidelines
- Backup and restore procedures

### Build Docker Images

```bash
# Backend
docker build -t medshield-backend ./backend

# Frontend
docker build -t medshield-frontend ./frontend
```

### CI/CD Pipeline

See [CI_CD.md](CI_CD.md) for details on:
- Automated testing and building
- Docker image publishing
- Deployment to staging/production
- Rollback procedures

### Monitoring

See [MONITORING.md](MONITORING.md) for:
- Prometheus metrics setup
- Grafana dashboards
- Log aggregation with Loki
- Alerting configuration

## 📖 Documentation

- [Deployment Guide](DEPLOYMENT.md) - Complete deployment instructions
- [CI/CD Pipeline](CI_CD.md) - Continuous integration and deployment
- [Monitoring Guide](MONITORING.md) - Monitoring and logging setup
- [Implementation Status](IMPLEMENTATION_STATUS.md) - Feature completion status
- [Security Testing](SECURITY_TESTING_GUIDE.md) - Security testing procedures
- [Third-Party Integrations](THIRD_PARTY_INTEGRATIONS.md) - Integration setup
- [Quick Start](QUICKSTART.md) - Quick start guide
- [Setup Guide](SETUP.md) - Detailed setup instructions

## 🤝 Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👥 Authors

- Your Name - Initial work

## 🙏 Acknowledgments

- OpenAI for GPT-4 API
- Twilio for messaging services
- Jitsi for video conferencing
- OpenStreetMap contributors
