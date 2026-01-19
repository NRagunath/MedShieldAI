# MediShieldAI - Setup Guide

## Prerequisites

Before you begin, ensure you have the following installed:

- **Java 17 or higher** - [Download](https://adoptium.net/)
- **Maven 3.6+** - [Download](https://maven.apache.org/download.cgi)
- **Node.js 18+** - [Download](https://nodejs.org/)
- **PostgreSQL 15+** - [Download](https://www.postgresql.org/download/)
- **Docker & Docker Compose** (recommended) - [Download](https://www.docker.com/products/docker-desktop/)

## Quick Start with Docker (Recommended)

### 1. Clone the Repository

```bash
git clone https://github.com/yourusername/MedShieldAI.git
cd MedShieldAI
```

### 2. Set Up Environment Variables

```bash
# Copy the example environment file
cp .env.example .env

# Edit .env and add your API keys
# Required: OPENAI_API_KEY, TWILIO credentials
```

### 3. Start Services with Docker Compose

```bash
# Start PostgreSQL and Redis
docker-compose up -d

# Wait for services to be healthy (about 30 seconds)
docker-compose ps
```

### 4. Run Backend

```bash
cd backend

# Install dependencies and run
mvn clean install
mvn spring-boot:run
```

The backend will start on `http://localhost:8080`

### 5. Run Frontend

```bash
# Open a new terminal
cd frontend

# Install dependencies
npm install

# Start development server
npm run dev
```

The frontend will start on `http://localhost:5173`

### 6. Access the Application

- **Frontend**: http://localhost:5173
- **Backend API**: http://localhost:8080
- **API Documentation**: http://localhost:8080/swagger-ui.html

---

## Manual Setup (Without Docker)

### 1. Set Up PostgreSQL

```bash
# Create database and user
psql -U postgres

CREATE DATABASE medshield;
CREATE USER medshield WITH PASSWORD 'changeme';
GRANT ALL PRIVILEGES ON DATABASE medshield TO medshield;

# Enable PostGIS extension
\c medshield
CREATE EXTENSION postgis;
\q
```

### 2. Configure Backend

Edit `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/medshield
spring.datasource.username=medshield
spring.datasource.password=changeme

# Add your API keys
openai.api.key=sk-your-key-here
twilio.account.sid=your-sid
twilio.auth.token=your-token
twilio.phone.number=+1234567890
```

### 3. Run Database Migrations

```bash
cd backend
mvn flyway:migrate
```

### 4. Start Backend

```bash
mvn spring-boot:run
```

### 5. Start Frontend

```bash
cd frontend
npm install
npm run dev
```

---

## Configuration

### Backend Configuration

Key configuration files:
- `backend/src/main/resources/application.properties` - Main configuration
- `backend/pom.xml` - Maven dependencies

### Frontend Configuration

Create `frontend/.env`:

```env
VITE_API_URL=http://localhost:8080
VITE_MAPBOX_TOKEN=your-mapbox-token-here
```

---

## Testing the Application

### 1. Register a New User

1. Open http://localhost:5173
2. Click "Register here"
3. Fill in the registration form
4. Submit to create a patient account

### 2. Login

Use the credentials you just created to login.

### 3. Explore the Dashboard

- View the emergency SOS button
- Check nearby medical facilities
- Explore quick action cards

---

## API Testing with Swagger

1. Open http://localhost:8080/swagger-ui.html
2. Test authentication endpoints:
   - POST `/api/auth/register` - Register new user
   - POST `/api/auth/login` - Login and get JWT token
3. Use the JWT token for authenticated requests

---

## Default Credentials

**Admin User** (created by migration):
- Email: `admin@medshield.com`
- Password: `admin123`

**Sample Medical Facilities** are pre-loaded in Delhi, India.

---

## Troubleshooting

### Backend won't start

**Issue**: Database connection error

**Solution**:
```bash
# Check if PostgreSQL is running
docker-compose ps

# Or if using local PostgreSQL
sudo service postgresql status

# Check database exists
psql -U postgres -c "\l" | grep medshield
```

### Frontend can't connect to backend

**Issue**: CORS or connection refused

**Solution**:
1. Ensure backend is running on port 8080
2. Check `frontend/vite.config.js` proxy configuration
3. Verify CORS settings in `SecurityConfig.java`

### Database migration fails

**Issue**: Flyway migration error

**Solution**:
```bash
# Reset database (WARNING: deletes all data)
psql -U postgres -c "DROP DATABASE medshield;"
psql -U postgres -c "CREATE DATABASE medshield;"
psql -U medshield -d medshield -c "CREATE EXTENSION postgis;"

# Run migrations again
cd backend
mvn flyway:migrate
```

### Port already in use

**Issue**: Port 8080 or 5173 already in use

**Solution**:
```bash
# Find and kill process using port 8080
# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F

# Linux/Mac
lsof -ti:8080 | xargs kill -9
```

---

## Next Steps

1. **Configure API Keys**: Add your OpenAI and Twilio credentials to `.env`
2. **Customize**: Modify medical facilities in the database for your region
3. **Add Features**: Implement AI first-aid chatbot, maps, and telemedicine
4. **Deploy**: Follow the deployment guide for production deployment

---

## Development Workflow

### Backend Development

```bash
# Run with hot reload (using Spring Boot DevTools)
mvn spring-boot:run

# Run tests
mvn test

# Build JAR
mvn clean package
```

### Frontend Development

```bash
# Development server with hot reload
npm run dev

# Build for production
npm run build

# Preview production build
npm run preview
```

---

## Project Structure

```
MedShieldAI/
├── backend/
│   ├── src/main/java/com/medshield/
│   │   ├── config/          # Security, CORS config
│   │   ├── controller/      # REST controllers
│   │   ├── service/         # Business logic
│   │   ├── model/           # JPA entities
│   │   ├── repository/      # Data access
│   │   ├── dto/             # Data transfer objects
│   │   └── security/        # JWT filters
│   ├── src/main/resources/
│   │   ├── db/migration/    # Flyway migrations
│   │   └── application.properties
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── components/      # React components
│   │   ├── pages/           # Page components
│   │   ├── context/         # Context providers
│   │   ├── services/        # API clients
│   │   └── App.jsx
│   ├── package.json
│   └── vite.config.js
│
└── docker-compose.yml
```

---

## Support

For issues or questions:
1. Check the troubleshooting section above
2. Review the API documentation at `/swagger-ui.html`
3. Check application logs for error messages

---

## License

MIT License - See LICENSE file for details
