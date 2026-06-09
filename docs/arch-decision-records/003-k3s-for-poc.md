# ADR 003 — K3s on EC2 for POC

**Date**: 2024  
**Status**: Accepted

## Context
The project needs a Kubernetes environment for the POC that is cost-effective for a solo developer with no budget, while still being real Kubernetes (so knowledge and manifests transfer directly to production).

## Decision
Use **K3s on a single EC2 instance** for the POC deployment.

## Reasons
- K3s is a CNCF-certified, fully conformant Kubernetes distribution — all `kubectl` and Helm commands work identically
- A single t3.medium EC2 instance costs ~$30/month, well within a POC budget
- Helm charts and manifests written for K3s require zero changes to run on EKS
- Traefik is bundled as the default ingress controller — no extra setup needed

## Migration Path to Production
1. Provision EKS cluster
2. Push same Helm charts with `values-prod.yaml`
3. Point DNS to new ingress
4. Done — no manifest rewrites needed

## Trade-offs
- Single node = no HA for POC (acceptable)
- Traefik replaces ALB ingress controller (swap when moving to EKS if preferred)
