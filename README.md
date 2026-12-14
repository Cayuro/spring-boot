# Gym CRM (Spring Boot 3.5 · Java 17)

Guía didáctica de la migración: [`docs/GUIA-MIGRACION-SPRING-BOOT.md`](docs/GUIA-MIGRACION-SPRING-BOOT.md)

## Requisitos
- Java 17, Maven 3.9+, Docker (para PostgreSQL local)

## Ejecutar
```bash
docker compose up -d            # PostgreSQL en localhost:5432 (gymcrm / gym / gym)
mvn clean verify                # tests (H2) + JaCoCo >= 80 %
mvn spring-boot:run             # perfil "local" por defecto
```
Otros entornos: `SPRING_PROFILES_ACTIVE=dev|stg|prod` y variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## URLs
| | |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health |
| Prometheus | http://localhost:8080/actuator/prometheus |

Los endpoints protegidos usan **HTTP Basic** (botón *Authorize* en Swagger UI).

Datos de prueba opcionales: `db/seed/seed_demo.sql`.
