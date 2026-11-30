# Integración Kafka EP5 — Pedidos360

Estado verificado localmente el 30-11-2026. Java 17 y Spring Boot 4.1.1 conservados.
Maven resuelve Spring Kafka 4.1.1 y kafka-clients 4.2.1. No se cambió la versión del broker.
Se usan JacksonJsonSerializer/JacksonJsonDeserializer (API Jackson actual de Spring Kafka),
en lugar de copiar la API antigua JsonSerializer/JsonDeserializer.

## Arquitectura implementada

```text
Frontend ADMIN → BFF → GET audit-service / report-service
                         ↑                  ↑
Pedido + EventoPedido → orders.events ──────┤
     │                   audit-group        report-group
     │                      │                  │
     │                 audit_events       report_orders + items
     │                      │             report_processed_events
     │                 audit.timeline
     │
     └→ dispatcher HTTP existente → messaging-service → RabbitMQ
```

Servicios nuevos: audit-service:8085, report-service:8086 y kafka-admin-service:8087.
No hay broker nuevo, ZooKeeper, módulo shared, Kafka Streams, Avro ni Schema Registry.
Los DTOs de contrato se duplican en los tres módulos de negocio con la misma estructura JSON.

### Pedidos y outbox

El flujo de dominio existente sigue persistiendo Pedido + EventoPedido en una transacción.
OrderEventMapper traduce CREADO/ACEPTADO/EN_PREPARACION/DESPACHADO/ENTREGADO/CANCELADO
a OrderCreated/OrderAccepted/OrderPreparing/OrderDispatched/OrderDelivered/OrderCancelled.
El estado histórico acentuado se interpreta mediante el enum existente.

KafkaEventoPedidoDispatcher consulta hasta 50 pendientes cada 5 segundos.
OrderEventLoader carga Pedido e items dentro de una transacción de lectura para evitar acceso lazy fuera de sesión.
Se usa la instantánea de estado/usuario/eventId/timestamp del outbox y total/items del Pedido actual.
La key es pedidoId.toString(). traceId y correlationId reutilizan el eventId del outbox;
no se añadió propagación de trazas HTTP distribuida.

OrderEventPublisher espera hasta 20 segundos por la confirmación; acks=all,
enable.idempotence=true, delivery.timeout.ms=15000. Ante fallo queda pendiente y se interrumpe
el lote para no adelantar sus eventos posteriores.
publicadoKafka es independiente de enviado (RabbitMQ).
La columna nueva es NOT NULL con default false, compatible con ddl-auto=update.
Se marca mediante UPDATE dedicado: updatable=false impide que el save de una entidad antigua
del dispatcher RabbitMQ revierta una confirmación Kafka. La prueba de esta concurrencia pasó.

Se conservó EventoPedidoDispatcher y toda la lógica de messaging-service y productos-service.
El pool de scheduling tiene dos hilos para que una espera Kafka no ocupe el único hilo de RabbitMQ.

### Auditoría

OrderEventConsumer valida el contrato y delega en AuditService.
AuditEvent usa eventId como clave primaria; una huella SHA-256 detecta reutilización del mismo ID
con contenido diferente. record() confirma la transacción antes de publicar AuditTimelineEvent.
La publicación usa pedidoId como key y espera confirmación. Después se marca timelinePublished.
Una reentrega no duplica la fila; si la publicación quedó pendiente, la retoma.

La timeline REST se ordena por timestamp del evento y eventId ascendentes.
audit.timeline tiene compactación por pedido: no sustituye la timeline histórica completa,
que permanece en audit_events.

### Reportes

ReportService actualiza ReportOrder, su colección persistente de ReportItem y ProcessedEvent
en una misma transacción. Deduplicación por eventId y huella; @Version protege escrituras concurrentes.
Un evento tardío de creación completa createdAt sin retroceder el estado más reciente.

Definiciones de métricas:
- cantidadPedidos: cantidad de pedidos distintos proyectados, incluyendo cancelados.
- ventasTotales y ventas por hora: solo pedidos actualmente ENTREGADO.
- agrupación horaria: instante UTC de entrega truncado a hora; frontend lo presenta en hora local.
- lead time: segundos entre creación y entrega; excluye pedidos sin ambas fechas o con duración negativa.
- top productos: hasta 10, ordenados por unidades entregadas y productoId; importe acumulado de subtotales.
- estados: conteo del estado actual por pedido.

Los cálculos consultan proyecciones de base de datos, no un acumulador en RAM.
Para este alcance se agregan los registros consultados en Java; no hay paginación ni optimización BI.

## Topics, grupos y recuperación

| Topic | Particiones | Réplicas | cleanup.policy | retention.ms |
|---|---:|---:|---|---:|
| orders.events | 3 | 1 | delete | 259200000 |
| audit.timeline | 3 | 1 | compact,delete | 1209600000 |
| orders.events.audit.DLT | 3 | 1 | delete | 604800000 |
| orders.events.report.DLT | 3 | 1 | delete | 604800000 |

audit-group y report-group reciben independientemente todos los eventos disponibles.
Varias instancias del mismo servicio comparten particiones; con tres particiones,
hasta tres consumidores del mismo grupo pueden procesar en paralelo.
earliest solo aplica cuando no existe un offset válido; no fuerza replay al reiniciar.

Los listeners usan enable-auto-commit=false y ack-mode=record.
El contenedor confirma después del retorno exitoso del listener, que ocurre después del commit
de persistencia y, para auditoría, de la publicación confirmada y su marca.
No se añadió ACK manual.

DefaultErrorHandler + DeadLetterPublishingRecoverer:
- errores transitorios: primer intento y dos reintentos, backoff de 1 segundo;
- IllegalArgumentException (validación/conflicto de ID) y errores fatales de deserialización:
  DLT directa, porque repetir no corrige el contenido;
- cada dominio tiene su DLT; se intenta conservar la partición de origen;
- los logs de fallo incluyen topic, partition, offset, eventId y pedidoId cuando pueden extraerse, intento y excepción;
- la publicación DLT debe confirmarse; si falla, el mensaje de entrada no se considera recuperado;
- ErrorHandlingDeserializer envuelve JacksonJsonDeserializer con DTO fijo, paquetes concretos
  y spring.json.use.type.headers=false;
- la producción de DLT acepta tanto DTO como byte[]; los bytes de JSON inválido no se convierten a base64;
- los encabezados estándar de DLT conservan contexto de origen y excepción.

TopicProvisioner es opcional (KAFKA_PROVISION_ENABLED=false por defecto).
Solo crea topics faltantes, nunca borra, recrea ni modifica la configuración de topics existentes.
Los DLT deben provisionarse antes de probar errores. No se ejecutó el provisioner contra AWS.
No existe replay automático de DLT; debe inspeccionarse/corregirse el problema y reprocesarse
conservando eventId y key para aprovechar la idempotencia.

## Endpoints nuevos

| Servicio | Método y ruta |
|---|---|
| Audit | GET /api/audit |
| Audit | GET /api/audit/pedido/{pedidoId} |
| Audit | GET /api/audit/evento/{eventId} |
| Report | GET /api/report/resumen |
| Report | GET /api/report/ventas-por-hora |
| Report | GET /api/report/estados |
| Report | GET /api/report/top-productos |
| Report | GET /api/report/lead-time |
| Kafka admin | GET /api/kafka/topics |
| Kafka admin | GET /api/kafka/topics/{name} |
| Kafka admin | POST /api/kafka/topics |
| Kafka admin | PUT /api/kafka/topics/{name}/config |
| Kafka admin | DELETE /api/kafka/topics/{name} |
| Kafka admin | GET /api/kafka/consumer-groups |
| Kafka admin | GET /api/kafka/consumer-groups/{groupId} |
| BFF | GET /api/bff/audit |
| BFF | GET /api/bff/audit/pedido/{pedidoId} |
| BFF | GET /api/bff/report/{metric} |

metric solo permite resumen, ventas-por-hora, estados, top-productos y lead-time.
No se incorporó un proxy administrativo Kafka al frontend.
Las rutas BFF requieren ROLE_ADMIN y SCOPE_pedidos.read; React protege /audit y /reports para ADMIN.
MSAL, JWT, scopes existentes, roles y endpoints previos no se modificaron.

Creación administrativa:
```json
{"name":"ejemplo.ep5","partitions":3,"replicationFactor":1,"configs":{"retention.ms":"604800000","cleanup.policy":"delete"}}
```
Modificación de configuración (incremental, conserva propiedades no enviadas):
```json
{"configs":{"retention.ms":"259200000"}}
```

El administrador valida nombres no vacíos, caracteres válidos, máximo 249, excluye "." y "..",
particiones/réplicas positivas y claves/valores de configuración no vacíos.
DELETE rechaza "__". Los valores de configuración Kafka se validan adicionalmente en el broker.
Errores del broker se traducen a 400/404/409/503 según causa, con tiempo de espera acotado.
Las respuestas de inspección omiten propiedades marcadas como sensibles.

## Configuración y Compose

Nombres de variables nuevas/usadas para esta integración (sin secretos):
- KAFKA_BOOTSTRAP_SERVERS, KAFKA_DISPATCH_ENABLED, KAFKA_PROVISION_ENABLED.
- DB_URL, DB_USER, DB_PASSWORD, SPRING_PROFILES_ACTIVE.
- AUDIT_DB_URL, AUDIT_DB_USER, AUDIT_DB_PASSWORD.
- REPORT_DB_URL, REPORT_DB_USER, REPORT_DB_PASSWORD.
- AUDIT_SERVICE_URL, REPORT_SERVICE_URL.

application-local.properties usa schemas pedidos360_audit y pedidos360_report en MySQL local;
application-rds.properties usa DB_URL/DB_USER/DB_PASSWORD y ddl-auto=update.
No se crearon schemas ni se accedió a MySQL/RDS durante esta implementación.
Los esquemas deben existir y el usuario configurado necesita permisos para las tablas.
El campo publicado_kafka se añadirá al iniciar Pedidos con ddl-auto=update, no se aplicó aquí a una BD real.

Compose conserva sus servicios anteriores y añade los tres nuevos.
Audit/Report usan expose en la red interna; BFF usa sus nombres de servicio.
Kafka admin publica únicamente 127.0.0.1:8087. No se agregó autenticación interna nueva;
deben mantenerse dentro de una red confiable, con acceso externo a datos a través del BFF.
Los servicios ejecutados directamente con Maven no tienen esa restricción de red de Compose.

.env real no fue modificado. .env.example contiene únicamente valores de ejemplo nuevos.
Dentro de Compose localhost no es el host ni el broker externo: configurar KAFKA_BOOTSTRAP_SERVERS
con una dirección alcanzable desde los contenedores. El ejemplo host.docker.internal:9092
sirve para un broker del host con Docker Desktop, no representa la dirección de AWS.
No se modificó ningún recurso AWS, Entra, API Gateway ni Kafka UI.

## Investigación del HTTP 500 previo

Ruta inspeccionada:
1. frontend Pedidos.jsx / apiService.js envía estado y UUID.
2. BffController → PedidoClientService hace PUT al endpoint existente.
3. PedidoController valida CambiarEstadoRequest.
4. PedidoService bloquea el pedido, valida transición e idempotencia.
5. Solo ACEPTADO llama ProductoClientService → POST /internal/stock/pedidos.
6. StockPedidoService aplica descuento idempotente en productos-service.
7. PedidoService guarda estado y EventoPedido en la misma transacción.
8. Los dispatchers HTTP/RabbitMQ y Kafka actúan después, asincrónicamente.

La prueba HTTP local recorre ACEPTADO → EN_PREPARACION → DESPACHADO → ENTREGADO
con H2 y ProductoClientService simulado, incluyendo serialización de respuesta.
Todas devuelven 200 y un intento posterior de CANCELADO devuelve 409.
La suite previa también verifica rollback ante fallo de stock y validaciones.
BFF conserva pruebas de permisos para PUT y de preflight.

No se identificó una causa cierta del 500 desplegado y no se aplicó un parche.
Sin stack trace ni reproducción contra los servicios reales, quedan por comprobar
el error original de Productos, persistencia/esquema/permisos de BD, datos afectados
y correspondencia de imágenes/configuración desplegadas. Son hipótesis, no causas demostradas.
Una caída de conexión a Productos está mapeada a 503; un error HTTP upstream conserva su status.
Un error Kafka ocurre fuera de la petición de cambio de estado y queda pendiente en outbox.

## Pruebas y límites de verificación

Comandos ejecutados desde la raíz:
```powershell
mvn.cmd -B -ntp -f pedidos-service/pom.xml verify
mvn.cmd -B -ntp -f audit-service/pom.xml verify
mvn.cmd -B -ntp -f report-service/pom.xml verify
mvn.cmd -B -ntp -f kafka-admin-service/pom.xml verify
mvn.cmd -B -ntp -f bff/pom.xml verify
npm.cmd --prefix frontend run build
npm.cmd --prefix frontend test
docker compose --env-file .env.example config --quiet
git diff --check
git status --short
```

| Módulo | Pruebas | Resultado |
|---|---:|---|
| Pedidos | 15 | PASS |
| Audit | 5 | PASS |
| Report | 5 | PASS |
| Kafka admin | 3 | PASS |
| BFF | 9 | PASS |
| Frontend | 4 | PASS; build Vite exitoso |

Java: 37 pruebas. Frontend: 4 pruebas existentes, sin nuevas dependencias.
Maven verify empaqueta los JAR. Las pruebas Kafka usan mocks y persistencia H2:
no prueban red real, coordinación de grupos entre procesos ni compatibilidad de protocolo con el broker AWS.
Los tests de recuperación verifican reintentos, DLT confirmada y fallo de publicación DLT.
La prueba de JSON verifica que se ignoren encabezados de clases externas y que se conserven bytes inválidos.
Las pruebas BFF verifican ADMIN + scope y rechazo de otros roles/sin scope/sin JWT.
No hubo prueba visual autenticada de las vistas; se verificó su compilación.
Vite advierte un chunk de unos 548 kB; no se añadieron librerías de gráficos.
Compose se validó sin iniciar ni construir contenedores.

## Arranque local reproducible

Prerrequisitos: Java 17, Maven 3.9.x, Node/npm, schemas MySQL locales ya creados
y un broker Kafka alcanzable. Para el flujo RabbitMQ completo también se requiere su broker
y la configuración existente. No ejecutar estos comandos contra AWS/RDS sin preparar ese entorno.
Ejecutar cada servicio en su propia terminal PowerShell desde la raíz.

En cada terminal de Pedidos/Audit/Report/Kafka admin, configurar el broker de pruebas:
```powershell
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
```
En cada terminal con BD, configurar DB_USER/DB_PASSWORD si los valores locales por defecto
no corresponden a tu instalación. DB_URL permite sustituir la URL local; no heredar una URL RDS por accidente.

Provisionar únicamente los topics faltantes en el broker elegido:
```powershell
$env:KAFKA_PROVISION_ENABLED = "true"
mvn.cmd -B -ntp -f kafka-admin-service/pom.xml spring-boot:run
```
Para arrancar el administrador sin provisionar: definir KAFKA_PROVISION_ENABLED="false".
No se necesita activar provisionamiento en Audit o Report.

Servicios de datos (una terminal por comando):
```powershell
mvn.cmd -B -ntp -f productos-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
mvn.cmd -B -ntp -f messaging-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
mvn.cmd -B -ntp -f pedidos-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
mvn.cmd -B -ntp -f audit-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
mvn.cmd -B -ntp -f report-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
```

Servicios de acceso/administración (una terminal por comando):
```powershell
mvn.cmd -B -ntp -f rabbitmq-admin-service/pom.xml spring-boot:run
mvn.cmd -B -ntp -f bff/pom.xml spring-boot:run
npm.cmd --prefix frontend run dev
```
Configurar RABBITMQ_HOST/RABBITMQ_PORT/RABBITMQ_USER/RABBITMQ_PASSWORD
en las terminales messaging-service y rabbitmq-admin-service según el broker existente.
Frontend y BFF conservan su configuración MSAL/Entra. No se sustituyeron sus credenciales.

Consultas locales sin mutar datos:
```powershell
Invoke-RestMethod http://localhost:8087/api/kafka/topics
Invoke-RestMethod http://localhost:8087/api/kafka/consumer-groups
Invoke-RestMethod http://localhost:8085/api/audit
Invoke-RestMethod http://localhost:8086/api/report/resumen
```

## Pendientes antes de desplegar

- Configurar broker alcanzable y comprobar advertised.listeners/red/permisos desde los contenedores.
- Preparar schemas y variables de BD; revisar aplicación de ddl-auto=update y respaldo de datos existentes.
- Provisionar DLTs en el entorno elegido; comprobar configuración real de topics ya existentes,
  pues el provisioner no la altera.
- Probar un pedido completo con productos reales; comprobar mismo eventId en auditoría y reportes,
  RabbitMQ funcionando y ausencia de doble descuento.
- Detener/reiniciar consumidores en un entorno de pruebas, verificar replay/idempotencia,
  grupos independientes, distribución con dos instancias y recuperación tras indisponibilidad de BD/Kafka.
- Enviar JSON inválido y provocar fallos transitorios en pruebas controladas, inspeccionar DLT y offsets;
  revisar también que fallo del destino DLT no descarte el original.
- Probar navegación ADMIN en navegador autenticado y el rechazo de otros roles.
- Obtener logs/correlación del 500 real si persiste.

Garantías y límites:
- Entrega al menos una vez, no transacción distribuida BD–Kafka ni exactly-once global.
  Un cierre después de confirmar Kafka y antes de marcar BD puede volver a publicar.
  Los consumidores deduplican por eventId; audit.timeline también puede contener reentregas.
- El outbox anterior no guarda snapshots completos de items/total. Eventos históricos se enriquecen
  con el Pedido actual; un pedido borrado con eventos pendientes bloquea ese lote hasta resolverlo.
- Al añadir publicadoKafka=false, eventos históricos existentes se publicarán también.
  No se inventa historial para pedidos que no tengan eventos conservados.
- Se mantiene una instancia activa del dispatcher de Pedidos para el orden de emisión;
  no se incorporó coordinación distribuida de múltiples dispatchers.
- DLT puede permitir avanzar eventos posteriores de un pedido. No equivale a que el evento fallido
  haya sido aplicado; debe resolverse antes de dar por completas auditoría/métricas.
- No se crearon schemas, no se desplegó, no se hicieron commits/push y no se modificó .env.

## Inventario exacto de archivos

Archivos de implementación/documentación creados (82); no incluye target/dist/logs generados por herramientas:

- `audit-service/.dockerignore`
- `audit-service/.gitignore`
- `audit-service/Dockerfile`
- `audit-service/pom.xml`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/AuditServiceApplication.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/controller/AuditController.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/dto/AuditTimelineEvent.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/AuditTimelinePublisher.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/EventFingerprint.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/KafkaConsumerConfig.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/OrderEventConsumer.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/OrderEventValidator.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/dto/OrderEvent.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/dto/OrderEventPayload.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/kafka/dto/OrderItemEvent.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/model/AuditEvent.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/repository/AuditRepository.java`
- `audit-service/src/main/java/cl/duoc/pedidos360/audit/service/AuditService.java`
- `audit-service/src/main/resources/application-local.properties`
- `audit-service/src/main/resources/application-rds.properties`
- `audit-service/src/main/resources/application.properties`
- `audit-service/src/test/java/cl/duoc/pedidos360/audit/AuditTests.java`
- `audit-service/src/test/java/cl/duoc/pedidos360/audit/Events.java`
- `audit-service/src/test/java/cl/duoc/pedidos360/audit/KafkaFailureTests.java`
- `audit-service/src/test/resources/application-test.properties`
- `bff/src/main/java/cl/duoc/pedidos360/bff/controller/AnalyticsController.java`
- `bff/src/main/java/cl/duoc/pedidos360/bff/service/AnalyticsClientService.java`
- `bff/src/test/java/cl/duoc/pedidos360/bff/AnalyticsSecurityTests.java`
- `docs/KAFKA_EP5.md`
- `frontend/src/pages/analytics/Audit.jsx`
- `frontend/src/pages/analytics/Reports.jsx`
- `frontend/src/pages/analytics/analytics.css`
- `kafka-admin-service/.dockerignore`
- `kafka-admin-service/.gitignore`
- `kafka-admin-service/Dockerfile`
- `kafka-admin-service/pom.xml`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/KafkaAdminServiceApplication.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/config/KafkaAdminConfig.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/config/TopicProvisioner.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/controller/KafkaAdminController.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/dto/AdminDtos.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/dto/CreateTopicRequest.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/dto/TopicConfigRequest.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/exception/AdminExceptionHandler.java`
- `kafka-admin-service/src/main/java/cl/duoc/pedidos360/kafkaadmin/service/KafkaAdminService.java`
- `kafka-admin-service/src/main/resources/application.properties`
- `kafka-admin-service/src/test/java/cl/duoc/pedidos360/kafkaadmin/KafkaAdminTests.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/KafkaEventoPedidoDispatcher.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/OrderEventLoader.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/OrderEventMapper.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/dto/OrderEvent.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/dto/OrderEventPayload.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/dto/OrderItemEvent.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/kafka/producer/OrderEventPublisher.java`
- `pedidos-service/src/test/java/cl/duoc/pedidos360/pedidos/KafkaTests.java`
- `report-service/.dockerignore`
- `report-service/.gitignore`
- `report-service/Dockerfile`
- `report-service/pom.xml`
- `report-service/src/main/java/cl/duoc/pedidos360/report/ReportServiceApplication.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/controller/ReportController.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/dto/ReportDtos.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/EventFingerprint.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/KafkaConsumerConfig.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/OrderEventConsumer.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/OrderEventValidator.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/dto/OrderEvent.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/dto/OrderEventPayload.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/kafka/dto/OrderItemEvent.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/model/ProcessedEvent.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/model/ReportItem.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/model/ReportOrder.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/repository/ProcessedEventRepository.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/repository/ReportOrderRepository.java`
- `report-service/src/main/java/cl/duoc/pedidos360/report/service/ReportService.java`
- `report-service/src/main/resources/application-local.properties`
- `report-service/src/main/resources/application-rds.properties`
- `report-service/src/main/resources/application.properties`
- `report-service/src/test/java/cl/duoc/pedidos360/report/Events.java`
- `report-service/src/test/java/cl/duoc/pedidos360/report/KafkaFailureTests.java`
- `report-service/src/test/java/cl/duoc/pedidos360/report/ReportTests.java`
- `report-service/src/test/resources/application-test.properties`

Archivos existentes modificados (13):

- `.env.example`
- `.github/workflows/ci.yml`
- `bff/src/main/resources/application.properties`
- `docker-compose.yml`
- `frontend/src/App.jsx`
- `frontend/src/pages/dashboard/Dashboard.jsx`
- `frontend/src/services/apiService.js`
- `pedidos-service/pom.xml`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/model/EventoPedido.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/repository/EventoPedidoRepository.java`
- `pedidos-service/src/main/resources/application.properties`
- `pedidos-service/src/test/java/cl/duoc/pedidos360/pedidos/PedidoEstadoTests.java`
- `pedidos-service/src/test/resources/application-test.properties`

Artefactos locales generados e ignorados por Git: target/ de los cinco módulos verificados,
frontend/dist/, pedidos-service/kafka-build.log y verification.log de cada módulo Java verificado.
No forman parte de la entrega de código.
