#!/bin/bash

# MedShieldAI Database Backup Script
# This script creates a backup of the PostgreSQL database

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
NAMESPACE="${NAMESPACE:-medshield}"
BACKUP_DIR="${BACKUP_DIR:-./backups}"
RETENTION_DAYS="${RETENTION_DAYS:-7}"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)
BACKUP_FILE="medshield_backup_${TIMESTAMP}.sql.gz"

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}MedShieldAI Database Backup${NC}"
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

# Create backup directory
mkdir -p ${BACKUP_DIR}

# Get PostgreSQL pod name
print_status "Finding PostgreSQL pod..."
POSTGRES_POD=$(kubectl get pod -n ${NAMESPACE} -l app=postgres -o jsonpath="{.items[0].metadata.name}")

if [ -z "${POSTGRES_POD}" ]; then
    print_error "PostgreSQL pod not found"
    exit 1
fi

print_success "Found PostgreSQL pod: ${POSTGRES_POD}"

# Get database credentials from secrets
print_status "Retrieving database credentials..."
POSTGRES_USER=$(kubectl get secret medshield-secrets -n ${NAMESPACE} -o jsonpath="{.data.POSTGRES_USER}" | base64 -d)
POSTGRES_DB=$(kubectl get configmap medshield-config -n ${NAMESPACE} -o jsonpath="{.data.POSTGRES_DB}")

# Create backup
print_status "Creating database backup..."
kubectl exec -n ${NAMESPACE} ${POSTGRES_POD} -- pg_dump -U ${POSTGRES_USER} ${POSTGRES_DB} | gzip > ${BACKUP_DIR}/${BACKUP_FILE}

if [ -f "${BACKUP_DIR}/${BACKUP_FILE}" ]; then
    BACKUP_SIZE=$(du -h ${BACKUP_DIR}/${BACKUP_FILE} | cut -f1)
    print_success "Backup created: ${BACKUP_FILE} (${BACKUP_SIZE})"
else
    print_error "Backup failed"
    exit 1
fi

# Clean up old backups
print_status "Cleaning up old backups (older than ${RETENTION_DAYS} days)..."
find ${BACKUP_DIR} -name "medshield_backup_*.sql.gz" -type f -mtime +${RETENTION_DAYS} -delete
print_success "Old backups cleaned up"

# Optional: Upload to cloud storage (uncomment and configure as needed)
# print_status "Uploading backup to cloud storage..."
# aws s3 cp ${BACKUP_DIR}/${BACKUP_FILE} s3://your-bucket/medshield-backups/
# print_success "Backup uploaded to S3"

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Backup completed successfully!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

print_status "Backup location: ${BACKUP_DIR}/${BACKUP_FILE}"
print_status "To restore, run:"
echo "  gunzip -c ${BACKUP_DIR}/${BACKUP_FILE} | kubectl exec -i -n ${NAMESPACE} ${POSTGRES_POD} -- psql -U ${POSTGRES_USER} ${POSTGRES_DB}"
