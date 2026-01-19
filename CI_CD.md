# CI/CD Pipeline Documentation

This document describes the Continuous Integration and Continuous Deployment pipelines for MedShieldAI.

## Overview

MedShieldAI uses GitHub Actions for automated CI/CD with two main workflows:

1. **CI (Continuous Integration)** - Runs on every push and pull request
2. **CD (Continuous Deployment)** - Deploys to staging/production on main branch

## CI Workflow

**File:** `.github/workflows/ci.yml`

### Triggers
- Push to `main`, `develop`, or `feature/**` branches
- Pull requests to `main` or `develop`

### Jobs

#### 1. Backend Build & Test
- Sets up Java 17 with Maven
- Runs PostgreSQL and Redis test containers
- Executes Maven build and tests
- Generates code coverage reports
- Uploads coverage to Codecov

#### 2. Frontend Build & Test
- Sets up Node.js 18
- Installs dependencies
- Runs ESLint
- Builds production bundle
- Archives build artifacts

#### 3. Docker Build Test
- Validates Docker builds for both services
- Uses BuildKit cache for faster builds
- Does not push images (validation only)

#### 4. Security Scanning
- Runs Trivy vulnerability scanner
- Scans both backend and frontend code
- Uploads results to GitHub Security

### Required Secrets

None required for CI workflow (uses default GitHub token).

## CD Workflow

**File:** `.github/workflows/cd.yml`

### Triggers
- Push to `main` branch (automatic staging deployment)
- Manual workflow dispatch (for production deployment)

### Jobs

#### 1. Build and Push Docker Images
- Builds multi-platform images (amd64, arm64)
- Tags images with:
  - Branch name
  - Git commit SHA
  - Semantic version (if tagged)
  - `latest` for main branch
- Pushes to Docker registry
- Scans images for vulnerabilities

#### 2. Deploy to Staging
- Runs automatically on main branch pushes
- Updates Kubernetes deployments
- Waits for rollout completion
- Runs smoke tests
- Rolls back on failure

#### 3. Deploy to Production
- Requires manual approval
- Only runs when explicitly triggered
- Includes additional health checks
- Notifies on completion

### Required Secrets

Configure these in GitHub repository settings:

#### Docker Registry
- `DOCKER_USERNAME` - Docker Hub username
- `DOCKER_PASSWORD` - Docker Hub password or access token

#### Kubernetes Access
- `KUBE_CONFIG_STAGING` - Base64-encoded kubeconfig for staging cluster
- `KUBE_CONFIG_PRODUCTION` - Base64-encoded kubeconfig for production cluster

### Creating Kubernetes Secrets

```bash
# Encode kubeconfig
cat ~/.kube/config | base64 -w 0

# Add to GitHub Secrets:
# Settings > Secrets and variables > Actions > New repository secret
```

## Deployment Process

### Automatic Staging Deployment

1. Developer pushes to `main` branch
2. CI workflow runs (tests, builds, scans)
3. If CI passes, CD workflow starts
4. Docker images are built and pushed
5. Staging deployment updates automatically
6. Smoke tests verify deployment
7. Rollback occurs if tests fail

### Manual Production Deployment

1. Go to Actions tab in GitHub
2. Select "CD - Continuous Deployment" workflow
3. Click "Run workflow"
4. Select `production` environment
5. Confirm deployment
6. Monitor deployment progress
7. Verify health checks pass

## Rollback Procedures

### Automatic Rollback

The CD workflow automatically rolls back if:
- Deployment fails to complete within timeout
- Smoke tests fail
- Health checks fail

### Manual Rollback

#### Using GitHub Actions
1. Go to Actions tab
2. Find the last successful deployment
3. Click "Re-run jobs"

#### Using kubectl
```bash
# Rollback to previous version
kubectl rollout undo deployment/backend -n medshield
kubectl rollout undo deployment/frontend -n medshield

# Rollback to specific revision
kubectl rollout undo deployment/backend --to-revision=2 -n medshield
```

#### Using Rollback Script
```bash
./scripts/rollback.sh all
```

## Monitoring Deployments

### View Deployment Status
```bash
# Check rollout status
kubectl rollout status deployment/backend -n medshield

# View deployment history
kubectl rollout history deployment/backend -n medshield

# View current pods
kubectl get pods -n medshield
```

### View Logs
```bash
# Backend logs
kubectl logs -f deployment/backend -n medshield

# Frontend logs
kubectl logs -f deployment/frontend -n medshield

# Previous pod logs
kubectl logs <pod-name> --previous -n medshield
```

## Build Optimization

### Docker Layer Caching

The workflows use GitHub Actions cache to speed up builds:
- Maven dependencies cached between runs
- npm packages cached
- Docker layers cached with BuildKit

### Build Times

Typical build times:
- CI workflow: 5-8 minutes
- CD workflow: 10-15 minutes
- Deployment to staging: 3-5 minutes
- Deployment to production: 5-8 minutes

## Security Scanning

### Vulnerability Scanning

Trivy scans for:
- Known CVEs in dependencies
- Misconfigurations
- Secrets in code
- License compliance issues

### Scan Results

Results are uploaded to:
- GitHub Security tab
- Workflow artifacts
- SARIF format for integration with other tools

## Environment-Specific Configuration

### Staging Environment
- Namespace: `medshield-staging`
- URL: `https://staging.medshield.example.com`
- Auto-deployed from `main` branch
- Lower resource limits
- Shorter retention periods

### Production Environment
- Namespace: `medshield-production`
- URL: `https://medshield.example.com`
- Manual deployment only
- Higher resource limits
- Longer retention periods
- Additional monitoring

## Troubleshooting

### CI Failures

#### Tests Failing
```bash
# Run tests locally
cd backend && mvn test
cd frontend && npm test
```

#### Docker Build Failing
```bash
# Build locally
docker build -t test ./backend
docker build -t test ./frontend
```

### CD Failures

#### Image Push Failing
- Verify Docker credentials in GitHub Secrets
- Check Docker Hub rate limits
- Ensure repository exists and is accessible

#### Deployment Failing
- Verify kubeconfig is correct and not expired
- Check Kubernetes cluster connectivity
- Review pod events: `kubectl describe pod <pod-name> -n medshield`

#### Smoke Tests Failing
- Check application logs
- Verify database connectivity
- Ensure all secrets are configured correctly

## Best Practices

1. **Always run CI locally** before pushing
   ```bash
   # Backend
   cd backend && mvn clean test
   
   # Frontend
   cd frontend && npm run lint && npm run build
   ```

2. **Use feature branches** for development
   ```bash
   git checkout -b feature/my-feature
   ```

3. **Keep main branch stable** - only merge tested code

4. **Monitor deployments** - don't just merge and forget

5. **Test in staging first** before production deployment

6. **Use semantic versioning** for releases
   ```bash
   git tag -a v1.2.3 -m "Release version 1.2.3"
   git push origin v1.2.3
   ```

## Notifications

Configure notifications for:
- Failed CI builds
- Deployment failures
- Security vulnerabilities

Options:
- GitHub notifications (default)
- Slack integration
- Email notifications
- PagerDuty for production alerts

## Future Enhancements

Planned improvements:
- [ ] Automated performance testing
- [ ] Canary deployments
- [ ] Blue-green deployment strategy
- [ ] Automated database migrations
- [ ] Integration with APM tools
- [ ] Automated security compliance checks
