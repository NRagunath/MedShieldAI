# MedShieldAI Deployment Guide

This guide covers deploying MedShieldAI to production using Docker and Kubernetes.

## Table of Contents

- [Prerequisites](#prerequisites)
- [Local Development with Docker](#local-development-with-docker)
- [Production Deployment to Kubernetes](#production-deployment-to-kubernetes)
- [Environment Configuration](#environment-configuration)
- [Troubleshooting](#troubleshooting)
- [Scaling Guidelines](#scaling-guidelines)

## Prerequisites

### For Local Development
- Docker 20.10+
- Docker Compose 2.0+
- 8GB RAM minimum
- 20GB disk space

### For Production Deployment
- Kubernetes 1.24+
- kubectl configured with cluster access
- Helm 3.0+
- Container registry (Docker Hub, ECR, GCR, ACR)
- Domain name with DNS access
- SSL certificate (or cert-manager for automatic TLS)

## Local Development with Docker

### Quick Start

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/MedShieldAI.git
   cd MedShieldAI
   ```

2. **Create environment file**
   ```bash
   cp .env.example .env
   # Edit .env with your API keys and configuration
   ```

3. **Start all services**
   ```bash
   docker-compose up -d
   ```

4. **Access the application**
   - Frontend: http://localhost
   - Backend API: http://localhost:8080
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - Database: localhost:5432

5. **View logs**
   ```bash
   docker-compose logs -f backend
   docker-compose logs -f frontend
   ```

6. **Stop services**
   ```bash
   docker-compose down
   ```

### Building Docker Images Manually

```bash
# Build backend
cd backend
docker build -t medshield-backend:latest .

# Build frontend
cd frontend
docker build -t medshield-frontend:latest .
```

## Production Deployment to Kubernetes

### Initial Cluster Setup

1. **Run the cluster setup script**
   ```bash
   chmod +x scripts/setup-cluster.sh
   ./scripts/setup-cluster.sh
   ```

   This installs:
   - Nginx Ingress Controller
   - cert-manager for TLS certificates
   - metrics-server for autoscaling

2. **Configure secrets**
   
   **Option A: Using kubectl (Recommended)**
   ```bash
   kubectl create secret generic medshield-secrets \
     --from-literal=POSTGRES_PASSWORD=your-secure-password \
     --from-literal=JWT_SECRET=your-jwt-secret \
     --from-literal=ENCRYPTION_MASTER_KEY=your-encryption-key \
     --from-literal=OPENAI_API_KEY=your-openai-key \
     --from-literal=TWILIO_ACCOUNT_SID=your-twilio-sid \
     --from-literal=TWILIO_AUTH_TOKEN=your-twilio-token \
     --namespace=medshield
   ```

   **Option B: Using secrets management service**
   - AWS Secrets Manager
   - Google Cloud Secret Manager
   - Azure Key Vault
   - HashiCorp Vault

3. **Update configuration**
   
   Edit `k8s/configmap.yaml` and `k8s/ingress.yaml` with your domain names and settings.

4. **Deploy the application**
   ```bash
   chmod +x scripts/deploy.sh
   export REGISTRY=docker.io
   export DOCKER_USERNAME=your-username
   export IMAGE_TAG=latest
   ./scripts/deploy.sh
   ```

### Manual Deployment Steps

If you prefer to deploy manually:

```bash
# Apply namespace
kubectl apply -f k8s/namespace.yaml

# Apply ConfigMap and Secrets
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secrets.yaml

# Deploy database and cache
kubectl apply -f k8s/postgres-deployment.yaml
kubectl apply -f k8s/redis-deployment.yaml

# Wait for database to be ready
kubectl wait --for=condition=ready pod -l app=postgres -n medshield --timeout=300s

# Deploy application
kubectl apply -f k8s/backend-deployment.yaml
kubectl apply -f k8s/frontend-deployment.yaml

# Apply Ingress and HPA
kubectl apply -f k8s/ingress.yaml
kubectl apply -f k8s/hpa.yaml

# Check deployment status
kubectl get pods -n medshield
kubectl get svc -n medshield
kubectl get ingress -n medshield
```

## Environment Configuration

### Required Environment Variables

#### Backend
- `POSTGRES_PASSWORD` - Database password (secret)
- `JWT_SECRET` - JWT signing key (secret, min 32 chars)
- `ENCRYPTION_MASTER_KEY` - Data encryption key (secret, min 32 chars)
- `OPENAI_API_KEY` - OpenAI API key for AI features
- `TWILIO_ACCOUNT_SID` - Twilio account SID for SMS
- `TWILIO_AUTH_TOKEN` - Twilio auth token
- `TWILIO_PHONE_NUMBER` - Twilio phone number

#### Frontend
- `VITE_API_URL` - Backend API URL
- `VITE_MAPBOX_TOKEN` - Mapbox access token
- `VITE_FIREBASE_*` - Firebase configuration

### Optional Environment Variables

- `FIREBASE_CREDENTIALS_PATH` - Path to Firebase service account JSON
- `JITSI_APP_ID` - Jitsi app ID for secure rooms
- `JITSI_APP_SECRET` - Jitsi app secret

## Troubleshooting

### Common Issues

#### Pods not starting
```bash
# Check pod status
kubectl get pods -n medshield

# View pod logs
kubectl logs -f <pod-name> -n medshield

# Describe pod for events
kubectl describe pod <pod-name> -n medshield
```

#### Database connection issues
```bash
# Check PostgreSQL pod
kubectl logs -f -l app=postgres -n medshield

# Test database connection
kubectl exec -it <postgres-pod> -n medshield -- psql -U medshield -d medshield
```

#### Image pull errors
```bash
# Check image pull secrets
kubectl get secrets -n medshield

# Create Docker registry secret if needed
kubectl create secret docker-registry regcred \
  --docker-server=docker.io \
  --docker-username=your-username \
  --docker-password=your-password \
  --namespace=medshield
```

#### Ingress not working
```bash
# Check ingress controller
kubectl get pods -n ingress-nginx

# Check ingress resource
kubectl describe ingress medshield-ingress -n medshield

# View ingress controller logs
kubectl logs -f -n ingress-nginx -l app.kubernetes.io/name=ingress-nginx
```

### Rollback Deployment

```bash
# Rollback backend
./scripts/rollback.sh backend

# Rollback frontend
./scripts/rollback.sh frontend

# Rollback all
./scripts/rollback.sh all
```

## Scaling Guidelines

### Horizontal Scaling

The application uses Horizontal Pod Autoscaler (HPA) to automatically scale based on CPU and memory usage.

**Current configuration:**
- Backend: 3-10 replicas (scales at 70% CPU, 80% memory)
- Frontend: 2-5 replicas (scales at 70% CPU, 80% memory)

**Manual scaling:**
```bash
# Scale backend
kubectl scale deployment backend --replicas=5 -n medshield

# Scale frontend
kubectl scale deployment frontend --replicas=3 -n medshield
```

### Vertical Scaling

Edit resource limits in deployment files:

```yaml
resources:
  requests:
    memory: "512Mi"
    cpu: "250m"
  limits:
    memory: "1Gi"
    cpu: "1000m"
```

### Database Scaling

For production workloads, consider:
- PostgreSQL replication (primary-replica setup)
- Connection pooling (already configured with HikariCP)
- Read replicas for read-heavy workloads
- Managed database services (RDS, Cloud SQL, Azure Database)

## Backup and Restore

### Create Backup
```bash
./scripts/backup.sh
```

### Restore from Backup
```bash
BACKUP_FILE=backups/medshield_backup_20240110_120000.sql.gz
gunzip -c $BACKUP_FILE | kubectl exec -i -n medshield <postgres-pod> -- psql -U medshield medshield
```

## Monitoring

See [MONITORING.md](MONITORING.md) for details on:
- Prometheus metrics
- Grafana dashboards
- Log aggregation with Loki
- Alerting configuration

## Security Best Practices

1. **Use secrets management** - Never commit secrets to version control
2. **Enable TLS** - Use cert-manager for automatic certificate management
3. **Network policies** - Restrict pod-to-pod communication
4. **RBAC** - Use role-based access control for Kubernetes
5. **Image scanning** - Scan Docker images for vulnerabilities
6. **Regular updates** - Keep dependencies and base images updated
7. **Audit logging** - Enable Kubernetes audit logs

## Support

For issues or questions:
- GitHub Issues: https://github.com/yourusername/MedShieldAI/issues
- Documentation: https://docs.medshield.example.com
