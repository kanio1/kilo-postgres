# Kilo BSS / kilo-postgres

Monorepo dla szkieletu systemu BSS opartego na:
- Backend: Java 21, Spring Boot, PostgreSQL 18, Keycloak (OIDC), OpenTelemetry
- Frontend: Nuxt 3, TypeScript, PrimeVue, Zod, pnpm
- Infra: Docker Compose, Caddy (reverse proxy), Keycloak, Postgres

Struktura:
- infra/ - docker-compose, Caddy, konfiguracja infrastruktury dev
- backend/bss-api/ - API BSS (Customer, Account, ServiceDefinition, Product, Subscription)
- frontend/bss-portal/ - panel operatorski (Nuxt + Keycloak)

## Quick start (dev)

```bash
cd infra
docker compose up -d
```

Następne kroki:
- dodać szkielet backendu (Spring Boot) jako serwis `bss-api` w docker-compose,
- dodać szkielet frontendu (Nuxt) i podpiąć pod Caddy,
- zaimportować konfigurację Keycloak (realm `kilo-bss`, role, client).
```
