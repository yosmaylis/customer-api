# Customer API

Servicio RESTful para gestionar una lista de clientes (crear, consultar, actualizar y eliminar), desarrollado con **Java 25** y **Quarkus**. Al crear o actualizar un cliente, el gentilicio se obtiene automáticamente desde el servicio externo [REST Countries](https://restcountries.com) a partir del código ISO 3166 del país.

## Tabla de contenido

- [Tecnologías](#tecnologías)
- [Arquitectura](#arquitectura)
- [Modelo de datos](#modelo-de-datos)
- [Requisitos previos](#requisitos-previos)
- [Configuración](#configuración)
- [Ejecución](#ejecución)
- [Pruebas](#pruebas)
- [Endpoints](#endpoints)
- [Manejo de errores](#manejo-de-errores)
- [Decisiones de diseño](#decisiones-de-diseño)
- [Mejoras futuras](#mejoras-futuras)

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 25 | Lenguaje |
| Quarkus 4 | Framework |
| Quarkus REST + Jackson | Endpoints REST y serialización JSON |
| Hibernate ORM con Panache | Persistencia |
| H2 (en memoria) | Base de datos |
| Hibernate Validator | Validación de datos de entrada |
| REST Client | Consumo de la API de REST Countries |
| SmallRye OpenAPI / Swagger UI | Documentación interactiva de la API |
| JUnit 5 + Mockito | Pruebas unitarias |
| Maven | Construcción y dependencias |

## Arquitectura

El proyecto sigue una **arquitectura por capas**. Cada capa tiene una sola responsabilidad y solo se comunica con la capa inmediatamente inferior.

```mermaid
flowchart LR
    C[Cliente HTTP / Swagger UI] -->|JSON| R[CustomerResource]
    R --> S[CustomerService]
    S --> Repo[CustomerRepository]
    Repo --> DB[(H2 Database)]
    S --> CS[CountryService]
    CS --> RC[RestCountriesClient]
    RC -->|HTTPS + API key| API[REST Countries API v5]
    H[GlobalExceptionHandler] -.->|Errores en JSON| C
```

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Resource | `resource` | Expone los endpoints REST, valida la entrada y delega al service. No contiene lógica de negocio. |
| Service | `service` | Reglas de negocio: normalización de datos, correo único, consulta del gentilicio y actualización parcial. |
| Repository | `repository` | Acceso a datos con Panache y consultas personalizadas. |
| Client | `client` | Cliente REST declarativo para REST Countries y el modelo de su respuesta. |
| DTO | `dto` | Objetos de entrada y salida de la API, separados de la entidad. |
| Entity | `entity` | Entidad JPA `Customer`, mapeada a la tabla `customers`. |
| Exception | `exception` | Excepciones de negocio y su traducción centralizada a respuestas HTTP. |

### Estructura del proyecto

```
src/main/java/com/yrondon
├── client       RestCountriesClient, CountryResponse
├── dto          CreateCustomerRequest, UpdateCustomerRequest, CustomerResponse, ErrorResponse
├── entity       Customer
├── exception    Excepciones de negocio y GlobalExceptionHandler
├── repository   CustomerRepository
├── resource     CustomerResource
└── service      CustomerService, CountryService

src/test/java/com/yrondon
└── service      CustomerServiceTest, CountryServiceTest
```

### Flujo de creación de un cliente

```mermaid
sequenceDiagram
    actor U as Cliente
    participant R as CustomerResource
    participant S as CustomerService
    participant Repo as CustomerRepository
    participant CS as CountryService
    participant API as REST Countries

    U->>R: POST /api/v1/customers
    R->>R: Validar el cuerpo (@Valid)
    R->>S: create(request)
    S->>Repo: existsByEmail(email)
    Repo-->>S: false
    S->>CS: getDemonym("DO")
    CS->>API: GET /countries/v5/codes.alpha_2/DO
    API-->>CS: demonyms
    CS-->>S: "Dominican"
    S->>Repo: persist(customer)
    S-->>R: CustomerResponse
    R-->>U: 201 Created + header Location
```

## Modelo de datos

```mermaid
erDiagram
    CUSTOMERS {
        bigint id PK "Generado automáticamente"
        varchar first_name "Requerido, máx. 50"
        varchar middle_name "Opcional, máx. 50"
        varchar last_name "Requerido, máx. 50"
        varchar second_last_name "Opcional, máx. 50"
        varchar email UK "Requerido, único, máx. 100"
        varchar address "Requerido, máx. 200"
        varchar phone "Requerido, máx. 20"
        varchar country_code "Requerido, ISO 3166 alfa-2"
        varchar demonym "Obtenido de REST Countries"
    }
```

## Requisitos previos

- JDK 25
- Una API key gratuita de [REST Countries](https://restcountries.com) (la versión 5 de su API requiere autenticación)

No hace falta instalar Maven: el proyecto incluye el wrapper `mvnw`.

## Configuración

La API key **no se guarda en el código ni en el repositorio**. Se lee de la variable de entorno `RESTCOUNTRIES_API_KEY`.

1. Copia el archivo de ejemplo:

   ```shell
   cp .env.example .env
   ```

2. Edita `.env` y coloca tu API key:

   ```
   RESTCOUNTRIES_API_KEY=tu_api_key
   ```

Quarkus lee el archivo `.env` automáticamente, y este archivo está excluido de Git mediante `.gitignore`. También puedes definir `RESTCOUNTRIES_API_KEY` directamente como variable de entorno del sistema.

## Ejecución

```shell
# Linux / macOS
./mvnw quarkus:dev

# Windows
.\mvnw quarkus:dev
```

Una vez iniciada la aplicación:

| Recurso | URL |
|---|---|
| API | http://localhost:8080/api/v1/customers |
| Swagger UI | http://localhost:8080/q/swagger-ui |
| Especificación OpenAPI | http://localhost:8080/q/openapi |

La base de datos es H2 en memoria: las tablas se crean al iniciar y los datos se pierden al detener la aplicación.

## Pruebas

```shell
./mvnw test
```

Las pruebas unitarias usan **JUnit 5** y **Mockito**, y siguen el patrón Arrange–Act–Assert. Las dependencias (repositorio y cliente externo) se reemplazan por mocks, de modo que las pruebas no necesitan base de datos, conexión a internet ni API key.

| Clase | Qué cubre |
|---|---|
| `CustomerServiceTest` | Creación con normalización de datos, correo duplicado al crear y al actualizar, país inválido, búsquedas, actualización parcial, recálculo del gentilicio solo cuando cambia el país y eliminación. |
| `CountryServiceTest` | Obtención del gentilicio, respuesta sin gentilicio en inglés, país inexistente (respuesta vacía o 404), error del servicio externo y falta de conexión. |

## Endpoints

Base: `/api/v1/customers`. Todas las peticiones y respuestas usan JSON.

| Método | Ruta | Descripción | Respuesta exitosa |
|---|---|---|---|
| `POST` | `/api/v1/customers` | Crea un cliente | `201 Created` + header `Location` |
| `GET` | `/api/v1/customers` | Lista todos los clientes | `200 OK` |
| `GET` | `/api/v1/customers?country=DO` | Lista los clientes de un país | `200 OK` |
| `GET` | `/api/v1/customers/{id}` | Obtiene un cliente por su id | `200 OK` |
| `PATCH` | `/api/v1/customers/{id}` | Actualiza correo, dirección, teléfono y/o país | `200 OK` |
| `DELETE` | `/api/v1/customers/{id}` | Elimina un cliente | `204 No Content` |

### Crear un cliente

```shell
curl -X POST http://localhost:8080/api/v1/customers \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "María",
    "middleName": "José",
    "lastName": "Pérez",
    "secondLastName": "Gómez",
    "email": "maria@example.com",
    "address": "Calle El Sol 10, Santo Domingo",
    "phone": "809-555-1234",
    "countryCode": "DO"
  }'
```

Respuesta `201 Created`:

```json
{
  "id": 1,
  "firstName": "María",
  "middleName": "José",
  "lastName": "Pérez",
  "secondLastName": "Gómez",
  "email": "maria@example.com",
  "address": "Calle El Sol 10, Santo Domingo",
  "phone": "809-555-1234",
  "countryCode": "DO",
  "demonym": "Dominican"
}
```

| Campo | Regla |
|---|---|
| `firstName`, `lastName` | Requeridos, máx. 50 caracteres |
| `middleName`, `secondLastName` | Opcionales, máx. 50 caracteres |
| `email` | Requerido, formato válido, único (sin distinguir mayúsculas) |
| `address` | Requerido, máx. 200 caracteres |
| `phone` | Requerido, 7 a 20 dígitos, espacios o guiones, con `+` opcional |
| `countryCode` | Requerido, código ISO 3166 alfa-2 válido (ej. `DO`, `US`) |
| `demonym` | No se envía: se obtiene de REST Countries |

### Actualizar un cliente

Solo se pueden modificar `email`, `address`, `phone` y `countryCode`. Todos son opcionales: se actualizan únicamente los campos enviados. Si cambia el país, el gentilicio se vuelve a calcular.

```shell
curl -X PATCH http://localhost:8080/api/v1/customers/1 \
  -H "Content-Type: application/json" \
  -d '{ "phone": "829-111-2222", "countryCode": "ES" }'
```

## Manejo de errores

Las excepciones de negocio se traducen a respuestas HTTP en un único lugar (`GlobalExceptionHandler`), con un formato JSON uniforme:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Customer with id 99 was not found",
  "timestamp": "2026-12-17T22:06:48.619Z"
}
```

| Situación | Código |
|---|---|
| Datos de entrada inválidos | `400 Bad Request` (con el detalle de cada campo) |
| Código de país inexistente | `400 Bad Request` |
| Cliente no encontrado | `404 Not Found` |
| Correo ya registrado | `409 Conflict` |
| REST Countries no disponible | `503 Service Unavailable` |

En los errores del servicio externo, el detalle técnico se registra en el log y al cliente solo se le devuelve un mensaje genérico, sin exponer información interna.

## Decisiones de diseño

- **DTOs separados de la entidad.** La API nunca expone la entidad JPA. `UpdateCustomerRequest` contiene solo los cuatro campos modificables, así que es imposible cambiar el nombre o el id por esa vía.
- **`PATCH` para actualizar.** La actualización es parcial: el cliente envía solo lo que quiere cambiar.
- **Filtro por país como query parameter** (`?country=DO`) sobre el mismo recurso, en lugar de una ruta adicional.
- **API versionada** (`/api/v1`) para poder evolucionarla sin romper a quienes ya la consumen.
- **Normalización de datos.** Los correos se guardan en minúsculas y los códigos de país en mayúsculas, y se eliminan espacios sobrantes. Así se evitan duplicados como `Maria@Mail.com` y `maria@mail.com`.
- **Integridad de datos en dos niveles.** La unicidad del correo se valida en el service y además está garantizada por una restricción `UNIQUE` en la base de datos.
- **Inyección de dependencias por constructor**, lo que permite probar los services de forma aislada con mocks.
- **Consulta mínima al servicio externo.** Se pide a REST Countries solo el campo `demonyms` (`response_fields`), y solo se consulta cuando el país cambia.
- **Gentilicio en inglés.** REST Countries ofrece gentilicios en inglés y francés. Se usa la forma masculina en inglés (`eng.m`).
- **Secretos fuera del repositorio.** La API key se inyecta por variable de entorno; el repositorio solo incluye `.env.example`.
- **Migración a REST Countries v5.** Las versiones v1 a v4 de la API fueron retiradas, así que el cliente se implementó sobre la v5 (nuevo host, autenticación por API key y nueva estructura de respuesta).

## Mejoras futuras

- Traducir a `409 Conflict` una violación de la restricción `UNIQUE` del correo cuando dos peticiones simultáneas pasan la validación previa (hoy los datos quedan íntegros, pero la segunda petición recibiría un `500`).
- Pruebas de integración de los endpoints con `@QuarkusTest` y REST Assured.
- Caché de los gentilicios por país para reducir llamadas al servicio externo.
- Paginación en el listado de clientes.
- Base de datos persistente (por ejemplo, PostgreSQL) con migraciones de esquema (Flyway).

## Herramientas utilizadas

Durante el desarrollo me apoyé en un asistente de IA (Claude) para aprender Quarkus y revisar el código. El diseño, la implementación y las pruebas fueron revisados y ejecutados por mí.