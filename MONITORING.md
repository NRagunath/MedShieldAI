# Monitoring and Logging Guide

This guide covers the monitoring and logging infrastructure for MedShieldAI.

## Overview

MedShieldAI uses a comprehensive monitoring stack:

- **Prometheus** - Metrics collection and alerting
- **Grafana** - Metrics visualization and dashboards
- **Loki** - Log aggregation
- **Promtail** - Log collection agent
- **Alertmanager** - Alert routing and notification

## Prometheus Setup

### Installation

```bash
# Add Prometheus Helm repository
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update

# Install Prometheus
helm install prometheus prometheus-community/kube-prometheus-stack \
  --namespace monitoring \
  --create-namespace \
  --values monitoring/prometheus-values.yaml
```

### Configuration

The Prometheus configuration is in `monitoring/prometheus-config.yaml`.

**Key features:**
- Automatic service discovery for Kubernetes pods
- Scrapes metrics from backend `/actuator/prometheus` endpoint
- Monitors PostgreSQL and Redis (if exporters are deployed)
- Collects Nginx Ingress Controller metrics
- 15-second scrape interval

### Accessing Prometheus

```bash
# Port forward to Prometheus
kubectl port-forward -n monitoring svc/prometheus-kube-prometheus-prometheus 9090:9090

# Access at http://localhost:9090
```

## Grafana Dashboards

### Installation

Grafana is included with the kube-prometheus-stack installation.

### Accessing Grafana

```bash
# Get admin password
kubectl get secret -n monitoring prometheus-grafana -o jsonpath="{.data.admin-password}" | base64 -d

# Port forward to Grafana
kubectl port-forward -n monitoring svc/prometheus-grafana 3000:80

# Access at http://localhost:3000
# Username: admin
# Password: (from above command)
```

### Pre-configured Dashboards

Import the dashboard from `monitoring/grafana-dashboards.json`:

1. Login to Grafana
2. Go to Dashboards > Import
3. Upload `grafana-dashboards.json`
4. Select Prometheus data source

**Dashboard includes:**
- Request rate and response time
- Error rate by endpoint
- CPU and memory usage
- Database connection pool metrics
- JVM heap usage
- Active pods count

### Creating Custom Dashboards

Example queries:

```promql
# Request rate
rate(http_server_requests_seconds_count{namespace="medshield"}[5m])

# 95th percentile response time
histogram_quantile(0.95, rate(http_server_requests_seconds_bucket{namespace="medshield"}[5m]))

# Error rate
rate(http_server_requests_seconds_count{namespace="medshield",status=~"5.."}[5m])

# CPU usage
rate(container_cpu_usage_seconds_total{namespace="medshield"}[5m])

# Memory usage
container_memory_usage_bytes{namespace="medshield"}
```

## Alerting

### Alert Rules

Alert rules are defined in `monitoring/alerting-rules.yaml`.

**Configured alerts:**
- High CPU usage (>80% for 5 minutes)
- High memory usage (>85% for 5 minutes)
- Pod restarting frequently
- Backend service down
- High API error rate (>5%)
- Database connection pool exhausted
- Low disk space (<15%)
- PostgreSQL/Redis down
- High response time (>2 seconds)
- Pod not ready for 10 minutes

### Alertmanager Configuration

```bash
# Install Alertmanager (included with Prometheus stack)
# Configure notification channels in alertmanager-config.yaml

kubectl apply -f monitoring/alertmanager-config.yaml -n monitoring
```

### Notification Channels

Configure notifications via:

**Slack:**
```yaml
receivers:
  - name: 'slack'
    slack_configs:
      - api_url: 'https://hooks.slack.com/services/YOUR/WEBHOOK/URL'
        channel: '#medshield-alerts'
```

**Email:**
```yaml
receivers:
  - name: 'email'
    email_configs:
      - to: 'ops@medshield.example.com'
        from: 'alertmanager@medshield.example.com'
        smarthost: 'smtp.gmail.com:587'
```

**PagerDuty:**
```yaml
receivers:
  - name: 'pagerduty'
    pagerduty_configs:
      - service_key: 'YOUR_PAGERDUTY_SERVICE_KEY'
```

## Log Aggregation with Loki

### Installation

```bash
# Add Loki Helm repository
helm repo add grafana https://grafana.github.io/helm-charts
helm repo update

# Install Loki
helm install loki grafana/loki-stack \
  --namespace monitoring \
  --set grafana.enabled=false \
  --set prometheus.enabled=false \
  --set loki.persistence.enabled=true \
  --set loki.persistence.size=50Gi
```

### Configuration

Loki configuration is in `monitoring/loki-config.yaml`.

**Features:**
- 14-day log retention
- Filesystem storage (can be changed to S3/GCS)
- 10MB/s ingestion rate limit
- Automatic log compaction

### Promtail Configuration

Promtail collects logs from Kubernetes pods.

Configuration in `monitoring/promtail-config.yaml`:
- Scrapes all pods in `medshield` namespace
- Parses JSON logs from Spring Boot
- Extracts timestamp, level, logger, message
- Adds labels: namespace, pod, container, app

### Viewing Logs in Grafana

1. Add Loki as a data source in Grafana
2. Go to Explore
3. Select Loki data source
4. Use LogQL queries:

```logql
# All logs from backend
{namespace="medshield", app="backend"}

# Error logs only
{namespace="medshield", app="backend"} |= "ERROR"

# Logs from specific pod
{namespace="medshield", pod="backend-xyz"}

# Logs with specific logger
{namespace="medshield", logger="com.medshield.controller"}

# Count errors in last hour
count_over_time({namespace="medshield", level="ERROR"}[1h])
```

## Application Metrics

### Spring Boot Actuator

The backend exposes metrics at `/actuator/prometheus`.

**Available metrics:**
- HTTP request metrics (rate, duration, errors)
- JVM metrics (heap, threads, GC)
- Database connection pool (HikariCP)
- Custom business metrics
- System metrics (CPU, memory)

### Custom Metrics

Add custom metrics in your code:

```java
@Component
public class CustomMetrics {
    private final Counter triageRequests;
    
    public CustomMetrics(MeterRegistry registry) {
        this.triageRequests = Counter.builder("medshield.triage.requests")
            .description("Number of AI triage requests")
            .tag("type", "symptom_assessment")
            .register(registry);
    }
    
    public void recordTriageRequest() {
        triageRequests.increment();
    }
}
```

## Common Queries and Dashboards

### Performance Monitoring

```promql
# Average response time by endpoint
avg(rate(http_server_requests_seconds_sum[5m])) by (uri) / 
avg(rate(http_server_requests_seconds_count[5m])) by (uri)

# Request rate by status code
sum(rate(http_server_requests_seconds_count[5m])) by (status)

# Top 10 slowest endpoints
topk(10, histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[5m])))
```

### Resource Monitoring

```promql
# Pod CPU usage
sum(rate(container_cpu_usage_seconds_total{namespace="medshield"}[5m])) by (pod)

# Pod memory usage
sum(container_memory_usage_bytes{namespace="medshield"}) by (pod)

# Disk usage
(node_filesystem_size_bytes - node_filesystem_avail_bytes) / node_filesystem_size_bytes * 100
```

### Database Monitoring

```promql
# Active database connections
hikaricp_connections_active{namespace="medshield"}

# Connection pool usage percentage
hikaricp_connections_active / hikaricp_connections_max * 100

# Database query duration
rate(hikaricp_connections_acquire_seconds_sum[5m]) / 
rate(hikaricp_connections_acquire_seconds_count[5m])
```

## Troubleshooting

### High Memory Usage

1. Check Grafana dashboard for memory trends
2. View JVM heap usage metrics
3. Check for memory leaks:
   ```promql
   increase(jvm_memory_used_bytes{area="heap"}[1h])
   ```
4. Review application logs for OutOfMemoryError

### High Error Rate

1. Check error rate dashboard
2. View logs for specific errors:
   ```logql
   {namespace="medshield", level="ERROR"} | json
   ```
3. Check alert history in Alertmanager
4. Review stack traces in logs

### Slow Response Times

1. Check 95th percentile response time
2. Identify slow endpoints:
   ```promql
   topk(10, histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[5m])))
   ```
3. Review database query performance
4. Check for high CPU/memory usage

## Best Practices

1. **Set up alerts** for critical metrics
2. **Monitor trends** not just current values
3. **Use dashboards** for quick health checks
4. **Correlate metrics with logs** for debugging
5. **Set appropriate retention** periods
6. **Regular review** of alert rules
7. **Document** custom metrics and their meaning
8. **Test alerts** to ensure they work

## Retention Policies

### Metrics (Prometheus)
- Default: 15 days
- Adjust in Prometheus configuration:
  ```yaml
  storage:
    tsdb:
      retention.time: 30d
  ```

### Logs (Loki)
- Default: 14 days (336 hours)
- Configured in `loki-config.yaml`:
  ```yaml
  limits_config:
    retention_period: 336h
  ```

## Backup and Disaster Recovery

### Prometheus Data
```bash
# Backup Prometheus data
kubectl exec -n monitoring prometheus-0 -- tar czf /tmp/prometheus-backup.tar.gz /prometheus

# Copy backup
kubectl cp monitoring/prometheus-0:/tmp/prometheus-backup.tar.gz ./prometheus-backup.tar.gz
```

### Grafana Dashboards
```bash
# Export dashboards via API
curl -H "Authorization: Bearer YOUR_API_KEY" \
  http://localhost:3000/api/dashboards/db/medshield > dashboard-backup.json
```

## Support and Resources

- Prometheus Documentation: https://prometheus.io/docs/
- Grafana Documentation: https://grafana.com/docs/
- Loki Documentation: https://grafana.com/docs/loki/
- PromQL Cheat Sheet: https://promlabs.com/promql-cheat-sheet/
