# Local Kubernetes demonstration

Requirements: Docker, kubectl and kind. These manifests use ephemeral PostgreSQL storage, demo credentials, no authentication and locally loaded images. Do not expose them publicly. Compose is the default development workflow.

From the repository root:

```bash
kind create cluster --name freight-demo
docker build --build-arg SERVICE=rate-service -t freight-rate-service:dev .
docker build --build-arg SERVICE=import-service -t freight-import-service:dev .
docker build -f frontend/Dockerfile -t freight-frontend:dev .
kind load docker-image freight-rate-service:dev freight-import-service:dev freight-frontend:dev --name freight-demo
kubectl apply -k infrastructure/kubernetes
kubectl -n freight-demo get pods -w
```

After the pods are ready, in separate terminals:

```bash
kubectl -n freight-demo port-forward svc/frontend 8080:8080
kubectl -n freight-demo port-forward svc/rate-service 8081:8081
kubectl -n freight-demo port-forward svc/import-service 8082:8082
```

Open http://localhost:8080. Stop the Compose stack first to avoid port conflicts. Run `./scripts/smoke-test.py` if all three port forwards are active. The AI integration is disabled in this configuration. Startup may require pod restarts while the database becomes ready. Delete with `kind delete cluster --name freight-demo` (destroys demo data).
