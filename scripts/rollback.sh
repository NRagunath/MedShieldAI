#!/bin/bash

# MedShieldAI Rollback Script
# This script rolls back deployments to the previous version

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
NAMESPACE="${NAMESPACE:-medshield}"
COMPONENT="${1:-all}"

echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}MedShieldAI Rollback Script${NC}"
echo -e "${YELLOW}========================================${NC}"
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

# Function to rollback deployment
rollback_deployment() {
    local deployment=$1
    print_status "Rolling back ${deployment}..."
    
    if kubectl rollout undo deployment/${deployment} -n ${NAMESPACE}; then
        print_success "${deployment} rollback initiated"
        kubectl rollout status deployment/${deployment} -n ${NAMESPACE} --timeout=300s
        print_success "${deployment} rollback completed"
    else
        print_error "Failed to rollback ${deployment}"
        return 1
    fi
}

# Perform rollback based on component
case ${COMPONENT} in
    backend)
        rollback_deployment "backend"
        ;;
    frontend)
        rollback_deployment "frontend"
        ;;
    all)
        rollback_deployment "backend"
        rollback_deployment "frontend"
        ;;
    *)
        print_error "Invalid component: ${COMPONENT}"
        echo "Usage: $0 [backend|frontend|all]"
        exit 1
        ;;
esac

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Rollback completed successfully!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# Display current status
print_status "Current deployment status:"
kubectl get pods -n ${NAMESPACE}
