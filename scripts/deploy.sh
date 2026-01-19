#!/bin/bash

# MedShieldAI Deployment Script
# This script deploys the MedShieldAI application to Kubernetes

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
NAMESPACE="${NAMESPACE:-medshield}"
REGISTRY="${REGISTRY:-docker.io}"
DOCKER_USERNAME="${DOCKER_USERNAME:-your-username}"
IMAGE_TAG="${IMAGE_TAG:-latest}"
BACKEND_IMAGE="${REGISTRY}/${DOCKER_USERNAME}/medshield-backend:${IMAGE_TAG}"
FRONTEND_IMAGE="${REGISTRY}/${DOCKER_USERNAME}/medshield-frontend:${IMAGE_TAG}"

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}MedShieldAI Deployment Script${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# Function to print status
print_status() {
    echo -e "${YELLOW}>>> $1${NC}"
}

# Function to print success
print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

# Function to print error
print_error() {
    echo -e "${RED}✗ $1${NC}"
}

# Check if kubectl is installed
if ! command -v kubectl &> /dev/null; then
    print_error "kubectl is not installed. Please install kubectl first."
    exit 1
fi

# Check if kubectl can connect to cluster
if ! kubectl cluster-info &> /dev/null; then
    print_error "Cannot connect to Kubernetes cluster. Please check your kubeconfig."
    exit 1
fi

print_success "Connected to Kubernetes cluster"

# Create namespace if it doesn't exist
print_status "Creating namespace: ${NAMESPACE}"
kubectl apply -f k8s/namespace.yaml
print_success "Namespace created/updated"

# Apply ConfigMap
print_status "Applying ConfigMap"
kubectl apply -f k8s/configmap.yaml
print_success "ConfigMap applied"

# Apply Secrets (Note: In production, use a secrets management solution)
print_status "Applying Secrets"
if [ -f "k8s/secrets.yaml" ]; then
    kubectl apply -f k8s/secrets.yaml
    print_success "Secrets applied"
else
    print_error "Secrets file not found. Please create k8s/secrets.yaml"
    exit 1
fi

# Deploy PostgreSQL
print_status "Deploying PostgreSQL"
kubectl apply -f k8s/postgres-deployment.yaml
print_success "PostgreSQL deployed"

# Deploy Redis
print_status "Deploying Redis"
kubectl apply -f k8s/redis-deployment.yaml
print_success "Redis deployed"

# Wait for database to be ready
print_status "Waiting for PostgreSQL to be ready..."
kubectl wait --for=condition=ready pod -l app=postgres -n ${NAMESPACE} --timeout=300s
print_success "PostgreSQL is ready"

print_status "Waiting for Redis to be ready..."
kubectl wait --for=condition=ready pod -l app=redis -n ${NAMESPACE} --timeout=300s
print_success "Redis is ready"

# Update backend deployment with new image
print_status "Updating backend deployment image to: ${BACKEND_IMAGE}"
kubectl set image deployment/backend backend=${BACKEND_IMAGE} -n ${NAMESPACE} || \
    kubectl apply -f k8s/backend-deployment.yaml
print_success "Backend deployment updated"

# Update frontend deployment with new image
print_status "Updating frontend deployment image to: ${FRONTEND_IMAGE}"
kubectl set image deployment/frontend frontend=${FRONTEND_IMAGE} -n ${NAMESPACE} || \
    kubectl apply -f k8s/frontend-deployment.yaml
print_success "Frontend deployment updated"

# Apply Ingress
print_status "Applying Ingress"
kubectl apply -f k8s/ingress.yaml
print_success "Ingress applied"

# Apply HPA
print_status "Applying Horizontal Pod Autoscalers"
kubectl apply -f k8s/hpa.yaml
print_success "HPA applied"

# Wait for backend rollout
print_status "Waiting for backend rollout to complete..."
kubectl rollout status deployment/backend -n ${NAMESPACE} --timeout=600s
print_success "Backend rollout completed"

# Wait for frontend rollout
print_status "Waiting for frontend rollout to complete..."
kubectl rollout status deployment/frontend -n ${NAMESPACE} --timeout=300s
print_success "Frontend rollout completed"

# Display deployment status
echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Deployment Status${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

print_status "Pods:"
kubectl get pods -n ${NAMESPACE}

echo ""
print_status "Services:"
kubectl get svc -n ${NAMESPACE}

echo ""
print_status "Ingress:"
kubectl get ingress -n ${NAMESPACE}

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Deployment completed successfully!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# Run health checks
print_status "Running health checks..."
sleep 10

BACKEND_POD=$(kubectl get pod -n ${NAMESPACE} -l app=backend -o jsonpath="{.items[0].metadata.name}")
if kubectl exec -n ${NAMESPACE} ${BACKEND_POD} -- curl -f http://localhost:8080/actuator/health &> /dev/null; then
    print_success "Backend health check passed"
else
    print_error "Backend health check failed"
fi

echo ""
print_status "To view logs, run:"
echo "  kubectl logs -f deployment/backend -n ${NAMESPACE}"
echo "  kubectl logs -f deployment/frontend -n ${NAMESPACE}"
