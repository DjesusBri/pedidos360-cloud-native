# Pedidos360 Cloud Native

Proyecto desarrollado para la asignatura **DSY1107 – Desarrollo Cloud Native I**.

Pedidos360 es una solución basada en microservicios para la gestión de pedidos, productos, mensajería, auditoría y reportería, utilizando tecnologías cloud native y servicios desplegados en AWS.

---

## Descripción

La aplicación permite gestionar el ciclo de vida completo de un pedido, desde su creación hasta su entrega.

Estados principales:

```text
CREADO
→ ACEPTADO
→ EN_PREPARACION
→ DESPACHADO
→ ENTREGADO
```

La solución integra:

- Frontend React.
- Backend Spring Boot.
- Arquitectura de microservicios.
- Microsoft Entra ID y MSAL.
- JWT.
- API Gateway.
- RabbitMQ.
- Apache Kafka.
- MySQL / Amazon RDS.
- Docker y Docker Compose.
- AWS EC2.
- Auditoría de eventos.
- Reportería y analítica.

---

# Arquitectura

La solución está compuesta por los siguientes servicios:

```text
Frontend
   │
   ▼
BFF
   │
   ├── productos-service
   │
   ├── pedidos-service
   │
   ├── audit-service
   │
   └── report-service
```

Además, la solución utiliza dos sistemas de mensajería con responsabilidades diferentes:

```text
                    pedidos-service
                         │
              ┌──────────┴──────────┐
              ▼                     ▼
          RabbitMQ                Kafka
              │                     │
       Comandos y tareas       orders.events
          asíncronas                │
                               ┌────┴────┐
                               ▼         ▼
                         audit-group  report-group
                               │         │
                               ▼         ▼
                        audit-service report-service
                               │
                               ▼
                         audit.timeline
```

---

# Microservicios

## frontend

Aplicación web desarrollada con **React**.

Permite:

- Iniciar sesión.
- Consultar productos.
- Crear pedidos.
- Gestionar estados.
- Consultar auditoría.
- Consultar reportes.

---

## bff

Backend For Frontend encargado de centralizar las solicitudes realizadas desde React hacia los distintos microservicios.

También administra la integración de seguridad y autorización.

---

## productos-service

Microservicio encargado de la gestión de productos.

Incluye operaciones CRUD y persistencia en MySQL.

---

## pedidos-service

Microservicio principal para la gestión de pedidos.

Entre sus responsabilidades se encuentran:

- Crear pedidos.
- Modificar pedidos.
- Cambiar estados.
- Publicar comandos en RabbitMQ.
- Publicar eventos de negocio en Kafka.

---

## messaging-service

Microservicio encargado de procesar mensajería mediante RabbitMQ.

Ejemplos:

- Envío de correos.
- Tickets de cocina.
- Procesos asíncronos asociados a pedidos.

---

## rabbitmq-admin-service

Servicio administrativo utilizado para gestionar y consultar la infraestructura de RabbitMQ.

---

## audit-service

Consume eventos desde Kafka utilizando el consumer group:

```text
audit-group
```

Procesa los eventos de negocio y mantiene la trazabilidad de los pedidos.

Además publica eventos procesados en:

```text
audit.timeline
```

La auditoría permite visualizar:

- Número de pedido.
- Evento.
- Estado anterior.
- Estado nuevo.
- Usuario.
- Fecha y hora.

---

## report-service

Consume eventos Kafka mediante:

```text
report-group
```

Genera distintas métricas del sistema, entre ellas:

- Ventas totales.
- Cantidad de pedidos.
- Pedidos entregados.
- Pedidos por estado.
- Productos más vendidos.
- Ventas por hora.
- Tiempo promedio de entrega.

---

## kafka-admin-service

Microservicio administrativo utilizado para consultar y administrar Apache Kafka.

Permite trabajar con:

- Topics.
- Configuración.
- Consumer Groups.
- Estado del clúster.

---

# Apache Kafka

Kafka es utilizado para el procesamiento de **eventos de negocio, streaming, auditoría y reportería**.

Kafka funciona con **KRaft**, sin ZooKeeper.

## Topics

### orders.events

Topic principal de eventos de pedidos.

Configuración:

```text
Partitions: 3
Replication Factor: 1
Cleanup Policy: delete
Retention: 3 días
```

Eventos publicados:

```text
OrderCreated
OrderAccepted
OrderPreparing
OrderDispatched
OrderDelivered
OrderCancelled
```

La clave de cada mensaje corresponde al identificador del pedido (`pedidoId`).

---

### audit.timeline

Topic utilizado para almacenar la línea temporal procesada por el servicio de auditoría.

Configuración:

```text
Partitions: 3
Replication Factor: 1
Cleanup Policy: compact,delete
Retention: 14 días
```

---

## Dead Letter Topics

Para manejar errores en los consumidores se implementaron:

```text
orders.events.audit.DLT
orders.events.report.DLT
```

Estos topics reciben eventos que no pudieron ser procesados correctamente después de los reintentos configurados.

---

# Consumer Groups

Se utilizan dos grupos independientes:

```text
audit-group
report-group
```

Esto permite que ambos servicios reciban los mismos eventos de `orders.events`, pero los procesen de forma independiente.

```text
orders.events
      │
      ├── audit-group
      │      └── audit-service
      │
      └── report-group
             └── report-service
```

---

# RabbitMQ

RabbitMQ continúa siendo parte de la solución.

Su objetivo es procesar **comandos y tareas asíncronas**.

Ejemplos:

```text
EMAIL_SEND
KITCHEN_TICKET
INVOICE
```

RabbitMQ y Kafka cumplen responsabilidades distintas.

### RabbitMQ

Utilizado principalmente para:

- Comandos.
- Tareas asíncronas.
- Procesamiento puntual.
- Notificaciones.

### Kafka

Utilizado principalmente para:

- Eventos de negocio.
- Streaming.
- Auditoría.
- Analítica.
- Reportería.

Por lo tanto, Kafka **complementa a RabbitMQ y no lo reemplaza**.

---

# Seguridad

La solución utiliza:

- Microsoft Entra ID.
- OAuth 2.0.
- OpenID Connect.
- MSAL.
- JWT.
- Spring Security.
- API Gateway.

El frontend obtiene el token mediante MSAL y las solicitudes protegidas son validadas antes de acceder a los recursos del backend.

---

# Tecnologías

## Frontend

```text
React
Vite
JavaScript
MSAL
```

## Backend

```text
Java 17
Spring Boot
Spring Security
Spring Kafka
Spring Data JPA
```

## Mensajería

```text
RabbitMQ
Apache Kafka
```

## Base de datos

```text
MySQL
Amazon RDS
```

## Cloud

```text
AWS EC2
AWS RDS
API Gateway
```

## Contenedores

```text
Docker
Docker Compose
```

## Autenticación

```text
Microsoft Entra ID
OAuth 2.0
OpenID Connect
JWT
MSAL
```

---

# Requisitos

Para ejecutar el proyecto se requiere:

```text
Docker
Docker Compose
Java 17
Node.js
Acceso a MySQL/RDS
Apache Kafka
RabbitMQ
```

---

# Variables de entorno

El proyecto utiliza variables de entorno para configurar servicios externos y credenciales.

Existe un archivo de referencia:

```text
.env.example
```

Crear un archivo:

```text
.env
```

y configurar las variables requeridas.

Por seguridad, el archivo `.env` no debe ser publicado en el repositorio.

---

# Ejecución con Docker

Clonar el proyecto:

```bash
git clone <URL_DEL_REPOSITORIO>
```

Entrar al proyecto:

```bash
cd pedidos360-cloud-native
```

Cambiar a la rama de desarrollo:

```bash
git checkout desarrollo
```

Actualizar:

```bash
git pull origin desarrollo
```

Levantar los servicios:

```bash
docker compose up -d
```

Consultar estado:

```bash
docker compose ps
```

Detener:

```bash
docker compose down
```

No utilizar `docker compose down -v` si se desea conservar los volúmenes persistentes.

---

# Validación de Kafka

Comprobar conexión con el broker:

```bash
nc -vz <KAFKA_HOST> 9092
```

Consultar topics mediante kafka-admin-service:

```bash
curl http://127.0.0.1:8087/api/kafka/topics
```

Consultar consumer groups:

```bash
curl http://127.0.0.1:8087/api/kafka/consumer-groups
```

Los grupos principales esperados son:

```text
audit-group
report-group
```

---

# Flujo de prueba

Para comprobar la integración completa:

1. Iniciar sesión.
2. Crear un nuevo pedido.
3. Cambiar su estado:

```text
CREADO
→ ACEPTADO
→ EN_PREPARACION
→ DESPACHADO
→ ENTREGADO
```

4. Verificar eventos en:

```text
orders.events
```

5. Verificar trazabilidad en:

```text
audit.timeline
```

6. Consultar la sección de Auditoría.
7. Consultar la sección de Reportes.
8. Comprobar los Consumer Groups.
9. Verificar el procesamiento paralelo mediante RabbitMQ.

---

# Flujo de eventos

Ejemplo:

```text
Usuario crea pedido
        │
        ▼
pedidos-service
        │
        ├──── RabbitMQ ────► comandos / notificaciones
        │
        └──── Kafka ───────► orders.events
                                  │
                    ┌─────────────┴─────────────┐
                    ▼                           ▼
               audit-group                report-group
                    │                           │
                    ▼                           ▼
              audit-service               report-service
                    │                           │
                    ▼                           ▼
             audit.timeline                  KPIs
```

---

# Estado del proyecto

La solución cuenta actualmente con:

- Microservicios desplegados.
- Frontend React.
- BFF.
- Autenticación Microsoft Entra ID.
- API Gateway.
- RabbitMQ.
- Apache Kafka.
- Producers y Consumers.
- Consumer Groups.
- Dead Letter Topics.
- Auditoría.
- Reporterías.
- Dockerización.
- Despliegue en AWS.

---

# Asignatura

**DSY1107 – Desarrollo Cloud Native I**

Proyecto académico desarrollado como solución basada en microservicios, integración cloud, mensajería asíncrona y arquitectura orientada a eventos.
