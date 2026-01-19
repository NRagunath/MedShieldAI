#!/bin/bash

# MedShieldAI Cluster Setup Script
# This script sets up the initial Kubernetes cluster infrastructure

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
NAMESPACE="${NAMESPACE:-medshield}"

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}MedShieldAI Cluster Setup${NC}"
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

# Check prerequisites
print_status "Checking prerequisites..."

if ! command -v kubectl &> /dev/null; then
    print_error "kubectl is not installed"
    exit 1
fi

if ! command -v helm &> /dev/null; then
    print_error "helm is not installed"
    exit 1
fi

print_success "Prerequisites check passed"

# Create namespace
print_status "Creating namespace: ${NAMESPACE}"
kubectl create namespace ${NAMESPACE} --dry-run=client -o yaml | kubectl apply -f -
print_success "Namespace created"

# Install Nginx Ingress Controller
print_status "Installing Nginx Ingress Controller..."
if ! helm list -n ingress-nginx | grep -q ingress-nginx; then
    helm repo add ingress-nginx https://kubernetes.github.io/ingress-nginx
    helm repo update
    helm install ingress-nginx ingress-nginx/ingress-nginx \
        --namespace ingress-nginx \
        --create-namespace \
        --set controller.metrics.enabled=true \
        --set controller.podAnnotations."prometheus\.io/scrape"=true \
        --set controller.podAnnotations."prometheus\.io/port"=10254
    print_success "Nginx Ingress Controller installed"
else
    print_success "Nginx Ingress Controller already installed"
fi

# Install cert-manager for TLS certificates
print_status "Installing cert-manager..."
if ! kubectl get namespace cert-manager &> /dev/null; then
    kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.13.0/cert-manager.yaml
    print_success "cert-manager installed"
else
    print_success "cert-manager already installed"
fi

# Wait for cert-manager to be ready
print_status "Waiting for cert-manager to be ready..."
kubectl wait --for=condition=ready pod -l app.kubernetes.io/instance=cert-manager -n cert-manager --timeout=300s
print_success "cert-manager is ready"

# Create ClusterIssuer for Let's Encrypt
print_status "Creating Let's Encrypt ClusterIssuer..."
cat <<EOF | kubectl apply -f -
apiVersion: cert-manager.io/v1
kind: ClusterIssuer
metadata:
  name: letsencrypt-prod
spec:
  acme:
    server: https://acme-v02.api.letsencrypt.org/directory
    email: admin@medshield.example.com
    privateKeySecretRef:
      name: letsencrypt-prod
    solvers:
    - http01:
        ingress:
          class: nginx
EOF
print_success "ClusterIssuer created"

# Install metrics-server (if not already installed)
print_status "Checking for metrics-server..."
if ! kubectl get deployment metrics-server -n kube-system &> /dev/null; then
    print_status "Installing metrics-server..."
    kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
    print_success "metrics-server installed"
else
    print_success "metrics-server already installed"
fi

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Cluster setup completed!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

print_status "Next steps:"
echo "1. Update k8s/secrets.yaml with your actual secrets"
echo "2. Update k8s/ingress.yaml with your domain names"
echo "3. Run ./scripts/deploy.sh to deploy the application"
