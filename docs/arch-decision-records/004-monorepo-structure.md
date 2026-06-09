# ADR 004 — Monorepo Structure

**Date**: 2024  
**Status**: Accepted

## Context
The project has 5 backend microservices, 1 frontend, infrastructure code, and documentation. A decision was needed on whether to use a monorepo or polyrepo.

## Decision
Use a **monorepo** with path-filtered GitHub Actions pipelines per service.

```
barf-store/
  services/
    api-gateway/
    product-service/
    order-service/
    customer-service/
    notification-service/
  frontend/
  infra/
    helm/
    k8s/
  docs/
  .github/workflows/
```

## Reasons
- Solo developer — one repo to clone, one PR to review, one place for everything
- Shared visibility of all services simultaneously
- GitHub Actions path filters (`on: push: paths: services/product-service/**`) ensure only the changed service's pipeline runs
- Easier to keep Helm charts and service code in sync
- Simpler to enforce consistent conventions across services

## Trade-offs
- Repo grows larger over time (acceptable at this scale)
- All services share one git history (acceptable for solo project)

## CI/CD Path Filter Example
```yaml
on:
  push:
    branches: [main]
    paths:
      - 'services/product-service/**'
```
This ensures pushing a change to `order-service` does not trigger the `product-service` pipeline.
