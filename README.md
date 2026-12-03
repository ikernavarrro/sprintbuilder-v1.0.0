# SprintBuilder — Mapeando el Caos

Aplicación web Kanban basada en Spring Boot 4 para la gestión de equipos, tableros con límites WIP, seguimiento de tareas y supervisión docente bajo el modelo **ETHAZI** en Zabalburu Ikastetxea.

![Version](https://img.shields.io/badge/version-0.0.1--SNAPSHOT-blue?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)
<!-- TODO: Especificar badge de estado de Build/CI cuando se configure .github/workflows/ci.yml y badge de cobertura de tests -->

<!-- TODO: Especificar enlaces rápidos reales (Demo en producción, Repositorio / Issues) -->
[Inicio rápido](#-inicio-rápido) · [Configuración](#-configuración-y-variables-de-entorno) · [Uso y API](#-uso-y-ejemplos) · [Despliegue](#-despliegue-y-producción)

---

## Descripción general y Arquitectura

**SprintBuilder** centraliza la planificación y ejecución de retos académicos (metodología ETHAZI) mediante tableros Kanban multi-equipo con control de permisos por rol de sistema y rol de equipo.

Capacidades implementadas en el núcleo del sistema:
- **Control de acceso multi-nivel (RBAC):** Roles de sistema (`ADMIN`, `MODERADOR` en modo solo lectura para profesorado, y `USUARIO` para alumnado) combinados con roles por equipo (`GESTOR`, `DESARROLLADOR`, `ANALISTA`, `COLABORADOR`).
- **Autenticación híbrida:** Login local con hash `BCrypt` y Google OAuth2/OIDC con vinculación automática de cuentas existentes (`LOCAL` → `AMBOS`).
- **Motor Kanban con reglas de negocio:** Creación de tableros desde cero o con plantilla estándar (`Pendiente`, `En Proceso`, `Bloqueado`, `Finalizado`), cierre de tableros en modo solo lectura, validación estricta de **límites WIP** por columna y **subtareas de 1 nivel** sincronizadas con la fase de su tarea padre.
- **Colaboración y trazabilidad:** Comentarios en tareas, chat interno por equipo con etiquetado de tareas, parser de menciones (`@nombre` / `@email`) y centro de notificaciones (`SISTEMA`, `TAREA_ASIGNADA`, `MENCION`, `COMENTARIO`, `EQUIPO`, `ALERTA`).

### Diagrama de arquitectura

```mermaid
flowchart TB
    Browser["Navegador Web<br/>Thymeleaf + Bootstrap 5.3 + JS Vanilla"]

    subgraph Security["Spring Security 6"]
        FormAuth["Form Login (BCrypt)"]
        OAuth2["Google OAuth2 / OIDC"]
        Authz["AutorizacionService + @PreAuthorize"]
    end

    subgraph Web["Capa Web"]
        MVC["Controladores MVC<br/>Dashboard, Equipo, Tablero, Tarea,<br/>Fase, Mensaje, Notificacion, Usuario"]
        REST["Controladores REST<br/>/api/health · /api/tareas/{id}/fase"]
        ExHandler["GlobalExceptionHandler"]
    end

    subgraph Core["Capa de Negocio y Datos"]
        Services["Servicios Transaccionales (12)<br/>Reglas WIP, Subtareas, Menciones, Alertas"]
        Mappers["Mappers + DTOs (Java Records)"]
        Repos["Repositorios Spring Data JPA (12)"]
    end

    subgraph Persistence["Persistencia"]
        H2[("H2 In-Memory<br/>Perfil: dev")]
        MySQL[("MySQL 8.0<br/>Perfil: prod")]
    end

    Browser -->|HTTP / SSR| Security
    Browser -->|PATCH JSON + CSRF| Security
    Security --> MVC
    Security --> REST
    MVC --> Authz
    REST --> Authz
    MVC --> Services
    REST --> Services
    MVC -.-> ExHandler
    Services <--> Mappers
    Services --> Repos
    Repos -->|dev| H2
    Repos -->|prod| MySQL
```

### Stack tecnológico

| Capa | Tecnología | Versión / Detalle |
| :--- | :--- | :--- |
| **Lenguaje** | Java (OpenJDK) | `21` |
| **Framework Backend** | Spring Boot | `4.1.1` (WebMVC, Data JPA, Security, Validation, Actuator) |
| **Autenticación** | Spring Security + OAuth2 Client | Form Login (`BCrypt`) + Google OIDC (`openid`, `profile`, `email`) |
| **Vistas / Frontend** | Thymeleaf + Bootstrap + CSS Tokens | `thymeleaf-extras-springsecurity6`, Bootstrap `5.3.3`, modo Claro/Oscuro |
| **Documentación API** | SpringDoc OpenAPI UI | `3.1.0` |
| **Base de datos (dev)** | H2 Database | En memoria (`jdbc:h2:mem:sprintbuilderdb`) + Consola web |
| **Base de datos (prod)** | MySQL | `8.0` (`mysql-connector-j`) |
| **Utilidades / Build** | Maven + Lombok + DevTools | `pom.xml` (`spring-boot-maven-plugin`) |
| **Contenedores** | Docker & Docker Compose | `docker/docker-compose.yml` |

---

## Requisitos previos

- **Java JDK:** `21` (requerido en `pom.xml`).
- **Apache Maven:** `3.9+` <!-- TODO: Confirmar versión mínima de Maven o si se añade Maven Wrapper (./mvnw) -->
- **Docker y Docker Compose:** requeridos únicamente para levantar el stack completo con MySQL 8.0 en contenedores. <!-- TODO: Especificar versiones mínimas de Docker / Docker Compose requeridas por el equipo -->
- **Credenciales Google OAuth2 (opcional):** solo necesarias si se desea probar el inicio de sesión con Google en local.

---

## Inicio rápido

### Opción A: Ejecución local en desarrollo (H2 en memoria)

El perfil activo por defecto en `application.yaml` es `dev`. No requiere instalar MySQL: utiliza H2 en memoria y ejecuta `DataInitializer` para precargar usuarios, un equipo, un tablero Kanban y tareas de ejemplo.

1. **Clonar el repositorio:**
   ```bash
   # TODO: Reemplazar con la URL real del repositorio
   git clone <URL_DEL_REPOSITORIO>
   cd sprintbuilder
   ```

2. **Compilar y arrancar la aplicación:**
   ```bash
   mvn spring-boot:run
   ```

3. **Acceder en el navegador:**
   - **Aplicación web:** `http://localhost:8080/login`
   - **Health check:** `http://localhost:8080/api/health`
   - **Consola H2 (solo `dev`):** `http://localhost:8080/h2-console`
     - JDBC URL: `jdbc:h2:mem:sprintbuilderdb`
     - User Name: `sa`
     - Password: *(vacío)*

<details>
<summary><strong>Credenciales precargadas en perfil <code>dev</code> (DataInitializer)</strong></summary>

| Rol del sistema | Rol en equipo | Email | Contraseña | Vista inicial |
| :--- | :--- | :--- | :--- | :--- |
| `ADMIN` | — | `admin@sprintbuilder.com` | `Admin1234!` | `/usuarios` |
| `MODERADOR` (Profesor) | — | `profesor@sprintbuilder.com` | `Profe1234!` | `/equipos` (solo lectura) |
| `USUARIO` (Alumno) | `GESTOR` | `iker@sprintbuilder.com` | `Sprint1234!` | `/workspace?selector=1` |
| `USUARIO` (Alumno) | `DESARROLLADOR` | `aitor@sprintbuilder.com` | `Sprint1234!` | `/workspace?selector=1` |
| `USUARIO` (Alumno) | `ANALISTA` | `asier@sprintbuilder.com` | `Sprint1234!` | `/workspace?selector=1` |
| `USUARIO` (Alumno) | `COLABORADOR` | `diego@sprintbuilder.com` | `Sprint1234!` | `/workspace?selector=1` |

> [!NOTE]
> `DataInitializer` solo inserta estos datos si la tabla `usuarios` está vacía y el perfil `dev` está activo.

</details>

### Opción B: Ejecución con Docker Compose (Perfil `prod` + MySQL 8.0)

> [!IMPORTANT]
> `docker/docker-compose.yml` construye la imagen de la aplicación referenciando `docker/Dockerfile`. <!-- TODO: Verificar y documentar el contenido de docker/Dockerfile (no incluido en el contexto actual) -->

1. **Levantar los servicios (`db` y `app`):**
   ```bash
   docker compose -f docker/docker-compose.yml up --build -d
   ```

2. **Verificar que la aplicación responde:**
   ```bash
   curl http://localhost/api/health
   ```
   El servicio `app` mapea el puerto `80` del host al `8080` del contenedor, y `db` expone MySQL en `3306`.

3. **Detener los contenedores:**
   ```bash
   docker compose -f docker/docker-compose.yml down
   ```

---

## Configuración y Variables de Entorno

| Variable | Descripción | Requerida | Valor por defecto / Ejemplo |
| :--- | :--- | :---: | :--- |
| `SPRING_PROFILES_ACTIVE` | Perfil activo de Spring (`dev` o `prod`) | No | `dev` (`prod` en Docker Compose) |
| `PORT` | Puerto HTTP en el que escucha Spring Boot | No | `8080` |
| `GOOGLE_CLIENT_ID_SPRINTBUILDER` | Client ID de OAuth2 en Google Cloud Console | Solo para OAuth2 | `change-me` |
| `GOOGLE_CLIENT_SECRET_SPRINTBUILDER` | Client Secret de OAuth2 en Google Cloud Console | Solo para OAuth2 | `change-me` |
| `DB_HOST` | Host del servidor MySQL (perfil `prod`) | Sí (en `prod`) | `localhost` (`db` en Docker Compose) |
| `DB_PORT` | Puerto del servidor MySQL (perfil `prod`) | No | `3306` |
| `DB_NAME` | Nombre de la base de datos MySQL (perfil `prod`) | No | `sprintbuilder` |
| `DB_USER` | Usuario de conexión a MySQL (perfil `prod`) | Sí (en `prod`) | `root` (`usuario_app` en Docker Compose) |
| `DB_PASSWORD` | Contraseña de conexión a MySQL (perfil `prod`) | Sí (en `prod`) | `to_be_defined` |

> [!WARNING]
> Nunca subas secretos reales (`GOOGLE_CLIENT_SECRET_SPRINTBUILDER`, `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`) al repositorio. El archivo `docker/docker-compose.yml` actual contiene credenciales de ejemplo en texto plano (`rootpassword`, `password_seguro`); sustitúyelas mediante un archivo `.env` ignorado por Git o el gestor de secretos del entorno antes de desplegar en producción.

<!-- TODO: Especificar la URI de redirección autorizada en Google Cloud Console para entornos desplegados (en local: http://localhost:8080/login/oauth2/code/google) -->

---

## Uso y Ejemplos

### Flujos de navegación por rol

Al autenticarse en `/login` (o registrarse en `/registro`), `DashboardController` redirige automáticamente según el rol de sistema:

- **Alumno (`ROLE_USUARIO`):** `/workspace` — Selector de equipos/tableros, tablero Kanban interactivo (Drag & Drop), gestión de tareas y subtareas, comentarios, chat de equipo y notificaciones. Los miembros con rol `GESTOR` pueden además administrar el equipo, miembros, tableros, columnas/límites WIP y grupos de tareas.
- **Profesor / Tutor (`ROLE_MODERADOR`):** `/equipos` — Panel de supervisión en **modo solo lectura** con listado filtrable de equipos, integrantes, progreso porcentual y visualización de tableros Kanban.
- **Administrador (`ROLE_ADMIN`):** `/usuarios` — Panel de gestión de cuentas (alta, filtrado por texto/estado/rol, desactivación lógica y reactivación).

### Endpoints REST

#### 1. Health Check (Público)

```bash
curl -s http://localhost:8080/api/health
```

Respuesta `200 OK`:
```json
{
  "status": "UP",
  "application": "SprintBuilder",
  "profile": "dev",
  "timestamp": "2026-12-03T21:15:00.123456"
}
```

#### 2. Mover tarea de fase en el Kanban (Autenticado + CSRF)

Usado por la interfaz Drag & Drop. Valida pertenencia al equipo, estado abierto del tablero, sincronización de subtareas y límite WIP de la columna destino.

```bash
curl -X PATCH "http://localhost:8080/api/tareas/1/fase?idNuevaFase=2&nuevoOrden=1" \
  -H "Cookie: JSESSIONID=<TU_SESSION_ID>" \
  -H "X-CSRF-TOKEN: <TU_CSRF_TOKEN>"
```

- `200 OK`: Devuelve el JSON de `TareaResponseDTO` actualizado.
- `400 Bad Request`: Regla de negocio incumplida (p. ej., límite WIP superado, tablero `CERRADO`, intento de mover una subtarea fuera de la fase de su padre).
- `403 Forbidden`: Usuario sin acceso al equipo de la tarea.
- `404 Not Found`: Tarea o fase inexistente.

> [!NOTE]
> La dependencia `springdoc-openapi-starter-webmvc-ui` (`3.1.0`) está incluida en `pom.xml`. Las rutas `/swagger-ui.html` y `/v3/api-docs` requieren una sesión autenticada según `SecurityConfig`.

### Reglas de negocio clave

- **Límites WIP:** Una fase configurada con `limiteWip` en `tableros_fases` bloquea la entrada de nuevas tareas cuando alcanza su máximo y emite una notificación `ALERTA` a los `GESTOR` del equipo al llegar al tope.
- **Jerarquía de subtareas:** Máximo 1 nivel de profundidad. Toda subtarea hereda automáticamente la fase de su tarea padre y se mueve junto a ella.
- **Menciones (`@`):** Tanto comentarios en tareas como mensajes en el chat detectan menciones por `@nombre` o `@email` de miembros activos del equipo y generan notificaciones `MENCION`.
- **Tableros cerrados:** Al pasar un tablero a estado `CERRADO`, se bloquea cualquier modificación sobre sus tareas, fases, grupos y comentarios hasta su reapertura.

---

## Estructura del Proyecto

```text
sprintbuilder/
├── .github/
│   └── workflows/
│       └── ci.yml                 # Pipeline CI (pendiente de definición)
├── docker/
│   └── docker-compose.yml         # Orquestación de MySQL 8.0 + App Spring Boot (prod)
├── docs/
│   └── layout/                    # Maquetas HTML/Bootstrap 5.3 de referencia (admin, equipos, kanban)
├── src/
│   └── main/
│       ├── java/com/sprintbuilder/
│       │   ├── config/            # DataInitializer (datos semilla para perfil dev)
│       │   ├── controller/        # Controladores MVC, GlobalExceptionHandler y subpaquete api/ (REST)
│       │   ├── domain/            # 12 entidades JPA y enumeraciones (domain/enums)
│       │   ├── dto/               # Java Records (Request/Response) con Jakarta Validation
│       │   ├── exception/         # Excepciones de dominio (400, 403, 404, 409)
│       │   ├── mapper/            # Conversores manuales Entidad <-> DTO
│       │   ├── repository/        # 12 repositorios Spring Data JPA con consultas JOIN FETCH
│       │   ├── security/          # SecurityConfig, BCrypt, OIDC Google, UserDetails y AutorizacionService
│       │   ├── service/           # 12 servicios transaccionales con reglas de negocio
│       │   └── SprintbuilderApplication.java
│       └── resources/
│           ├── static/css/        # Design tokens (bencho-tokens.css) y estilos globales (styles.css)
│           ├── application.yaml   # Configuración base, puerto y OAuth2 Google
│           ├── application-dev.yaml   # Perfil desarrollo (H2 + consola + create-drop)
│           └── application-prod.yaml  # Perfil producción (MySQL 8.0 + update)
├── pom.xml                        # Descriptores y dependencias Maven (Java 21, Spring Boot 4.1.1)
└── README.md
```

<!-- TODO: Añadir al árbol de directorios las carpetas src/main/resources/templates/, src/main/resources/static/js/, src/test/ y docker/Dockerfile cuando se documente su estructura final -->

---

## Testing y Calidad de Código

El proyecto incluye los starters de testing de Spring Boot en `pom.xml` (`webmvc-test`, `data-jpa-test`, `security-test`, `thymeleaf-test`, `validation-test`, `actuator-test`).

```bash
# Ejecutar toda la suite de tests
mvn test

# Ejecutar verificación completa (compilación, tests y empaquetado)
mvn verify
```

<!-- TODO: Especificar comandos para tests de integración/E2E separados, reportes de cobertura (ej. JaCoCo) y herramientas de linting/formateo (ej. Checkstyle, Spotless) si se añaden al pom.xml -->

---

## Despliegue y Producción

### Empaquetado JAR

```bash
mvn clean package -DskipTests
java -jar target/sprintbuilder-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

### Contenedores (Docker Compose)

El archivo `docker/docker-compose.yml` define dos servicios:
- **`db` (`mysql:8.0`):** Base de datos con volumen persistente `mysql_data` montado en `/var/lib/mysql`.
- **`app`:** Construida desde `docker/Dockerfile` con perfil `prod`, conectada a `db:3306` y expuesta en `80:8080`.

### Health Checks y Observabilidad

- **Endpoint público de salud:** `GET /api/health` (permitido en `SecurityConfig` sin autenticación).
- **Spring Boot Actuator:** Incluido en `pom.xml`, pero sin exposición pública configurada explícitamente en `application.yaml` ni exención en `SecurityConfig` (`/actuator/**` requiere autenticación).
<!-- TODO: Especificar el contenido de docker/Dockerfile, el pipeline de CI/CD en .github/workflows/ci.yml y el procedimiento de despliegue en el servidor objetivo -->

---

## Contribución y Licencia

### Flujo de contribución

1. Crea una rama desde la rama principal siguiendo una convención clara (`feat/<nombre>`, `fix/<nombre>`, `docs/<nombre>`).
2. Asegura que el proyecto compila y pasa los tests (`mvn test`).
3. Abre una Pull Request describiendo los cambios realizados y el contexto del reto/tarea.

<!-- TODO: Especificar rama principal (main/develop) y enlace a CONTRIBUTING.md si existe -->

### Equipo de Desarrollo

**Reto-03 / Equipo-02 — 2º DAW (Zabalburu Ikastetxea)**
- Asier
- Aitor
- Diego
- Iker

### Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo [LICENSE.md](LICENSE.md) para más información.
