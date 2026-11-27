# BookNet — Arquitectura de Microservicios y Despliegue en AWS HOLA

Sistema backend distribuido de gestión bibliotecaria construido con microservicios **Spring Boot**, contenedores **Docker**, despliegue automatizado mediante **GitHub Actions + AWS SSM** y exposición pública a través de **Amazon API Gateway**.

---

## 1. Distribución de Infraestructura y Puertos

El entorno corre sobre dos instancias **AWS EC2** (`us-east-1`):

| Máquina / Servicio | Rol / Puerto | Base de Datos |
| :--- | :--- | :--- |
| **VM 1 (`172.31.88.196`)** | `ms-libro` (`8081`), `ms-multas` (`8082`), `ms-prestamos` (`8083`) | Configurada vía `SPRING_DATASOURCE_URL_*` |
| **VM 2 (`172.31.90.103`)** | `ms-usuarios` (`8084`), `ms-reportes` (`8085`) | Configurada vía `SPRING_DATASOURCE_URL_*` |
| **API Gateway** | `https://bi6jhhbezl.execute-api.us-east-1.amazonaws.com` (`$default`) | Enruta tráfico externo hacia `/api/...` |

> Las credenciales y URLs de conexión de cada instancia se mantienen en `/opt/booknet/.env` dentro de cada EC2 y no se versionan en el repositorio.

---

## 2. Comunicación entre Microservicios

En la base de código actual, solo **`ms-prestamos`** realiza llamadas HTTP hacia otros microservicios:

* `ms-prestamos` $\rightarrow$ `ms-libro` (`LIBRO_URL`)
* `ms-prestamos` $\rightarrow$ `ms-usuarios` (`USUARIO_URL`)

`ms-multas` y `ms-reportes` no invocan a otros microservicios directamente en el código actual.

---

## 3. Despliegue (CI/CD con GitHub Actions y SSM)

Cada microservicio cuenta con su workflow en `.github/workflows/deploy-ms-<servicio>.yml` (activado en `push` a `master` según rutas modificadas o `workflow_dispatch`):

1. **Build y push a ECR:** Compila la imagen Docker del microservicio y la publica en Amazon ECR con el tag del commit (`github.sha`) y `latest`.
2. **Deploy a EC2 (SSM):** Envía `docker-compose.vm1.yml` o `docker-compose.vm2.yml` junto con `scripts/deploy-remote.sh` a la instancia correspondiente mediante `aws ssm send-command`, actualiza el servicio con `docker compose pull` y `docker compose up -d`, y verifica en los logs que la aplicación inicie (`Started `).

---

## 4. Endpoints principales vía API Gateway

* `GET /api/libros`
* `GET /api/usuarios`
* `GET /api/prestamos`
* `GET /api/multas`
* `GET /api/reportes/resumen`
