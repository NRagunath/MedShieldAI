# MediShieldAI - Quick Start Guide

## 🚀 Get Started in 5 Minutes

### Prerequisites
- Docker Desktop installed
- Java 17+ and Maven (or use Docker only)
- Node.js 18+ (or use Docker only)

---

## Option 1: Docker Compose (Easiest)

```bash
# 1. Clone and navigate
git clone <your-repo-url>
cd MedShieldAI

# 2. Start database services
docker-compose up -d

# 3. Wait 30 seconds for services to start
# Check status: docker-compose ps
```

---

## Option 2: Manual Setup

### Backend

```bash
cd backend

# Run the application (includes database migration)
mvn spring-boot:run
```

Backend will start on **http://localhost:8080**

### Frontend

```bash
cd frontend

# Install dependencies
npm install

# Start development server
npm run dev
```

Frontend will start on **http://localhost:5173**

---

## 🎯 Test the Application

### 1. Register a New User

1. Open http://localhost:5173
2. Click "Register here"
3. Fill in:
   - Full Name: Test User
   - Email: test@example.com
   - Phone: +1234567890
   - Password: password123
4. Click "Create Account"

### 2. Explore the Dashboard

You'll see:
- ✅ Emergency SOS button
- ✅ Quick action cards (AI First-Aid, Find Hospital, etc.)
- ✅ Nearby medical facilities
- ✅ Online/Offline indicator

### 3. Test API Endpoints

**Swagger UI**: http://localhost:8080/swagger-ui.html

**Test Authentication:**
```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "password123",
    "fullName": "Test User",
    "phoneNumber": "+1234567890"
  }'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "password123"
  }'
```

**Test AI First-Aid:**
```bash
# Get cached guidance
curl http://localhost:8080/api/firstaid/cached/choking
```

**Test Medical Resources:**
```bash
# Find nearby hospitals (Delhi coordinates)
curl -X POST http://localhost:8080/api/resources/nearby \
  -H "Content-Type: application/json" \
  -d '{
    "latitude": 28.6139,
    "longitude": 77.2090,
    "radiusKm": 10,
    "type": "HOSPITAL"
  }'
```

---

## 🔑 Default Credentials

**Admin User:**
- Email: `admin@medshield.com`
- Password: `admin123`

---

## 📊 What's Implemented

### ✅ Backend (Spring Boot)
- JWT authentication & role-based access
- User management APIs
- AI First-Aid chatbot integration
- Medical resource geospatial queries
- Emergency SOS with Twilio SMS
- Database migrations with sample data

### ✅ Frontend (React)
- Login & Registration
- Patient Dashboard
- API client with token refresh
- Responsive UI with Tailwind CSS

### 🚧 Coming Soon
- AI chatbot UI component
- Interactive maps with Leaflet
- Telemedicine video calls
- Doctor & Admin dashboards
- Offline sync implementation

---

## 🛠️ Configuration

### Add API Keys (Optional for Full Features)

Edit `backend/src/main/resources/application.properties`:

```properties
# OpenAI (for AI chatbot)
openai.api.key=sk-your-key-here

# Twilio (for SMS)
twilio.account.sid=your-sid
twilio.auth.token=your-token
twilio.phone.number=+1234567890
```

---

## 🐛 Troubleshooting

**Backend won't start:**
```bash
# Check if PostgreSQL is running
docker-compose ps

# View logs
docker-compose logs postgres
```

**Frontend can't connect:**
- Ensure backend is running on port 8080
- Check browser console for errors
- Verify CORS settings in SecurityConfig.java

**Port already in use:**
```bash
# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F

# Linux/Mac
lsof -ti:8080 | xargs kill -9
```

---

## 📚 Next Steps

1. **Explore the API**: http://localhost:8080/swagger-ui.html
2. **Read Full Setup**: See [SETUP.md](SETUP.md)
3. **View Architecture**: See documentation in `.gemini/antigravity/brain/`
4. **Add Features**: Implement AI chatbot UI, maps, telemedicine

---

## 🎥 Demo

The application includes:
- **3 sample medical facilities** in Delhi, India
- **Admin user** for testing admin features
- **Offline fallback responses** for AI first-aid

---

## 💡 Tips

- Use **Swagger UI** to test all API endpoints
- Check **browser DevTools** for frontend debugging
- View **backend logs** for API request details
- Use **Postman** for advanced API testing

---

**Need Help?** Check [SETUP.md](SETUP.md) for detailed instructions!
