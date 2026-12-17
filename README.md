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

No hace falta instalar Maven: el proyecto incluye el wrapper `mvnw`.

## Configuración

No se requiere configuración. Para facilitar la evaluación, el proyecto incluye una API key de demostración de REST Countries con un plan gratuito, creada solo para esta prueba.

En un entorno real, la clave no se incluiría en el código: se inyectaría mediante la variable de entorno `RESTCOUNTRIES_API_KEY`, que la aplicación ya soporta y que tiene prioridad sobre el valor por defecto.

## Ejecución

```shell
# Linux / macOS