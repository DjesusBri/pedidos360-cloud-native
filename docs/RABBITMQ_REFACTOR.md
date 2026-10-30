# Refactor RabbitMQ de Pedidos360

Fecha: 30 de octubre de 2026. Rama de trabajo: desarrollo. Cambios locales, sin commit, merge, push ni despliegue.

**1. Arquitectura final**

- React conserva MSAL y las pantallas existentes. La tabla de pedidos usa un select para cambiar estado; las notificaciones se consultan cada cinco segundos.
- BFF conserva JWT, scopes, roles, CORS y OPTIONS/preflight. Expone el nuevo cambio de estado a ADMIN/OPERADOR con pedidos.write, y notificaciones propias a los roles existentes con pedidos.read.
- pedidos-service conserva su negocio y persistencia. Valida transiciones, solicita stock por HTTP y guarda un evento pendiente en la misma transacción que el pedido. No incluye AMQP.
- productos-service conserva CRUD y stock. Descuenta todos los ítems de una aceptación en una transacción con registro idempotente. No incluye AMQP. Los avisos anteriores de stock bajo al actualizar productos se conservan como logs locales.
- messaging-service (8084) declara la topología, publica, consume, confirma/rechaza mensajes y guarda notificaciones/tickets/comprobantes internos. No llama a Pedidos ni Productos.
- rabbitmq-admin-service (8083) conserva exclusivamente su API administrativa y servicio dedicado.
- RabbitMQ mantiene imagen, volumen y healthcheck existentes. La topología de negocio nueva es cmd.* / q.cmd.*.

```mermaid
flowchart LR
  UI[React + MSAL] --> BFF[BFF + JWT]
  BFF --> P[Pedidos]
  P --> S[Productos: stock idempotente]
  P --> O[(Outbox en BD Pedidos)]
  O --> HTTP[Dispatcher HTTP]
  HTTP --> M[Messaging: publisher]
  M --> R[RabbitMQ]
  R --> C[Messaging: consumers]
  C --> DB[(Resultados persistentes)]
  BFF --> N[Messaging: consulta de notificaciones]
  N --> DB
  A[RabbitMQ Admin] --> R
```

No hay callbacks HTTP desde messaging-service a los dominios. La consulta del BFF se limita al usuario del JWT; no acepta un usuario suministrado por el navegador. El puerto 8084 solo se expone a la red Compose.

**2. Archivos creados (48)**

- `bff/src/main/java/cl/duoc/pedidos360/bff/controller/UpstreamExceptionHandler.java`
- `bff/src/main/java/cl/duoc/pedidos360/bff/service/NotificationClientService.java`
- `bff/src/test/java/cl/duoc/pedidos360/bff/BffMessagingSecurityTests.java`
- `docs/RABBITMQ_REFACTOR.md`
- `frontend/src/pages/pedidos/estados.js`
- `frontend/src/pages/pedidos/estados.test.js`
- `frontend/src/services/httpError.js`
- `messaging-service/.dockerignore`
- `messaging-service/.gitignore`
- `messaging-service/Dockerfile`
- `messaging-service/pom.xml`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/MessagingServiceApplication.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/config/RabbitConfig.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/config/RabbitNames.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/consumer/CommandHandler.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/consumer/EmailConsumer.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/consumer/InvoiceConsumer.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/consumer/KitchenConsumer.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/controller/MessagingController.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/dto/MessageEnvelope.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/dto/OrderPayload.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/model/CommandResult.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/repository/CommandResultRepository.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/service/CommandProcessor.java`
- `messaging-service/src/main/java/cl/duoc/pedidos360/messaging/service/CommandPublisher.java`
- `messaging-service/src/main/resources/application-local.properties`
- `messaging-service/src/main/resources/application-rds.properties`
- `messaging-service/src/main/resources/application.properties`
- `messaging-service/src/test/java/cl/duoc/pedidos360/messaging/MessagingTests.java`
- `messaging-service/src/test/resources/application-test.properties`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/controller/ProductoExceptionHandler.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/dto/CambiarEstadoRequest.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/model/EstadoPedido.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/model/EventoPedido.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/repository/EventoPedidoRepository.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/service/EventoPedidoDispatcher.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/service/MessagingClientService.java`
- `pedidos-service/src/test/java/cl/duoc/pedidos360/pedidos/EventoPedidoDispatcherTests.java`
- `pedidos-service/src/test/java/cl/duoc/pedidos360/pedidos/PedidoEstadoTests.java`
- `pedidos-service/src/test/resources/application-test.properties`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/controller/StockPedidoController.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/dto/DescontarPedidoRequest.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/model/DescuentoPedido.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/repository/DescuentoPedidoRepository.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/service/StockPedidoService.java`
- `productos-service/src/test/java/cl/duoc/pedidos360/productos/StockPedidoTests.java`
- `productos-service/src/test/resources/application-test.properties`
- `rabbitmq-admin-service/src/test/java/cl/duoc/pedidos360/rabbitmqadmin/RabbitAdminApiTests.java`

**3. Archivos modificados (24)**

| Archivo | Cambio |
|---|---|
| `.github/workflows/ci.yml` | CI ejecuta pruebas Maven, incorpora admin/messaging y pruebas frontend; valida Compose sin copiar ni imprimir .env. |
| `bff/src/main/java/cl/duoc/pedidos360/bff/controller/BffController.java` | Agrega cambio de estado protegido y notificaciones del usuario extraído del JWT. |
| `bff/src/main/java/cl/duoc/pedidos360/bff/service/PedidoClientService.java` | Cliente HTTP del nuevo endpoint de estado. |
| `bff/src/main/resources/application.properties` | URL interna de messaging-service mediante variable. |
| `bff/src/test/java/cl/duoc/pedidos360/bff/BffApplicationTests.java` | Mock de JwtDecoder para que contextLoads no consulte Entra. |
| `docker-compose.yml` | Nuevo messaging-service; elimina conexión RabbitMQ de dominios; incorpora URLs HTTP y configuración persistente de mensajería. |
| `frontend/package.json` | Script npm test sin dependencias nuevas. |
| `frontend/src/pages/pedidos/Pedidos.jsx` | Select de estados, petición con UUID, errores backend y consulta periódica de notificaciones asíncronas. |
| `frontend/src/services/apiService.js` | Dos funciones nuevas para cambiar estado y consultar notificaciones. |
| `frontend/src/styles/pedidos/pedidos.css` | Estilo del select de estado. |
| `pedidos-service/pom.xml` | Retira AMQP e incorpora H2 exclusivamente para tests. |
| `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/PedidosServiceApplication.java` | Habilita scheduler para entregar eventos pendientes por HTTP. |
| `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/controller/PedidoController.java` | Endpoint validado PUT /api/pedidos/{id}/estado; conserva endpoint anterior. |
| `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/repository/PedidoRepository.java` | Consulta con lock pesimista para serializar transiciones. |
| `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/service/PedidoService.java` | Transiciones backend, aceptación idempotente y outbox transaccional; retira procesamiento RabbitMQ. |
| `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/service/ProductoClientService.java` | Descuento HTTP atómico de todos los ítems y timeouts acotados. |
| `pedidos-service/src/main/resources/application.properties` | Retira configuración RabbitMQ; agrega URL de mensajería y mensajes de error HTTP. |
| `pedidos-service/src/test/java/cl/duoc/pedidos360/pedidos/PedidosServiceApplicationTests.java` | Perfil test aislado de MySQL/RDS. |
| `productos-service/pom.xml` | Retira AMQP e incorpora H2 exclusivamente para tests. |
| `productos-service/src/main/java/cl/duoc/pedidos360/productos/repository/ProductoRepository.java` | Consulta con lock pesimista para stock. |
| `productos-service/src/main/java/cl/duoc/pedidos360/productos/service/ProductoService.java` | Retira publisher; conserva observación/logs de stock localmente; bloquea actualizaciones concurrentes. |
| `productos-service/src/main/resources/application.properties` | Retira configuración RabbitMQ; incluye mensajes de error HTTP. |
| `productos-service/src/test/java/cl/duoc/pedidos360/productos/ProductosServiceApplicationTests.java` | Perfil test aislado de MySQL/RDS. |
| `rabbitmq-admin-service/pom.xml` | Añade starter de pruebas MVC; lógica administrativa sin modificaciones. |

**4. Archivos eliminados (8)**

- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/config/RabbitMQConfig.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/config/RabbitMQNames.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/consumer/PedidoEventConsumer.java`
- `pedidos-service/src/main/java/cl/duoc/pedidos360/pedidos/service/PedidoEventPublisher.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/config/RabbitMQConfig.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/config/RabbitMQNames.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/consumer/ProductoEventConsumer.java`
- `productos-service/src/main/java/cl/duoc/pedidos360/productos/service/ProductoEventPublisher.java`

Se eliminan declaraciones, consumers y publishers antiguos del código fuente. No se han borrado queues, exchanges ni mensajes de un broker existente: las entidades durables antiguas pueden seguir presentes hasta su revisión y retiro administrativo.

**5. Topología RabbitMQ final**

Todos los nombres están en messaging/config/RabbitNames.java; RabbitConfig declara beans Queue, Exchange y Binding.

| Exchange | Tipo | Queue | Routing key/patrón |
|---|---|---|---|
| cmd.direct | direct | q.cmd.email | email.send |
| cmd.direct | direct | q.cmd.kitchen | kitchen.ticket |
| cmd.direct | direct | q.cmd.invoice | invoice.gen |
| cmd.topic | topic | q.cmd.email | email.* |
| cmd.topic | topic | q.cmd.kitchen | kitchen.# |
| cmd.topic | topic | q.cmd.invoice | invoice.* |
| cmd.dead.dlx | direct | q.cmd.email.dlq | email.send |
| cmd.dead.dlx | direct | q.cmd.kitchen.dlq | kitchen.ticket |
| cmd.dead.dlx | direct | q.cmd.invoice.dlq | invoice.gen |

Queues y exchanges durables; exchanges sin auto-delete. Cada queue principal tiene x-dead-letter-exchange=cmd.dead.dlx y su routing key exacta. Las nuevas DLQ no tienen TTL ni retorno automático: se conservan para inspección/reproceso controlado. El publisher usa cmd.direct; cmd.topic queda declarado y utilizable para demostrar patrones.

EMAIL_SEND se emite para CREADO y cada cambio de estado. KITCHEN_TICKET se emite al aceptar. INVOICE_GEN se emite al entregar.

**6. Flujo de estados**

CREADO → ACEPTADO → EN_PREPARACION → DESPACHADO → ENTREGADO.

CANCELADO se permite desde CREADO, ACEPTADO, EN_PREPARACION y DESPACHADO, conservando la posibilidad previa de cancelar antes de finalizar. ENTREGADO y CANCELADO son terminales. Se rechazan saltos, retrocesos y estados desconocidos. Repetir el estado actual no tiene efectos.

La validación está en EstadoPedido/PedidoService. Se conserva la columna textual existente y se reconoce EN_PREPARACIÓN al leer datos históricos; los nuevos cambios escriben EN_PREPARACION. No se migraron filas existentes.

El descuento ocurre únicamente al aceptar por el flujo de Pedidos. El endpoint de descuento individual anterior sigue existiendo por compatibilidad, pero el flujo nuevo usa el endpoint interno por pedido. Cancelar después de aceptar no repone stock automáticamente, igual que antes.

**7. Flujo completo de ejemplo**

1. OPERADOR selecciona EN_PREPARACION en un pedido ACEPTADO.
2. React envía PUT /api/bff/pedidos/{id}/estado con estado y eventId UUID.
3. BFF verifica rol/scope y reenvía a Pedidos.
4. Pedidos bloquea la fila, valida, actualiza estado y guarda EventoPedido en una sola transacción.
5. Cada cinco segundos EventoPedidoDispatcher entrega el envelope por POST /internal/order-events.
6. messaging-service publica EMAIL_SEND en cmd.direct con email.send, exige confirmación del broker y comprueba mensajes devueltos por falta de ruta.
7. q.cmd.email entrega el mensaje a EmailConsumer → CommandHandler → CommandProcessor.
8. Se guarda una notificación persistente “Su pedido está en preparación.”; después se envía basicAck.
9. El cliente consulta GET /api/bff/notificaciones y la ve en la sección de notificaciones de sus pedidos.

La notificación no se inserta desde React ni desde el PUT: su existencia depende del consumidor. El texto de éxito del PUT solo informa el cambio de estado.

El envelope común contiene type, eventId, timestamp, traceId, correlationId y payload. Se transporta JSON UTF-8 persistente. Payload incluye pedidoId, estadoAnterior, estadoNuevo y usuario. El mismo evento origina comandos de tipos diferentes, conservando sus identificadores de trazabilidad.

**8. Idempotencia y persistencia**

- pedido_eventos_pendientes (BD Pedidos): eventId como PK, snapshot de estado y usuario, timestamp, enviado. El evento se guarda junto al pedido. No se marca enviado hasta recibir respuesta HTTP satisfactoria después de las confirmaciones del broker.
- descuentos_pedido (BD Productos): pedidoId como PK, eventId único y huella SHA-256 de ítems agregados y ordenados. El descuento completo y el registro se confirman juntos. Se usan locks de productos en orden de ID y READ_COMMITTED; se relee el registro tras esperar los locks.
- messaging_command_results (BD de mensajería): clave eventId:type, huella del payload y resultado persistente. Notificación/ticket/comprobante y deduplicación son el mismo registro transaccional. Un duplicado no añade otro efecto; payload distinto con la misma identidad se rechaza.
- Los registros nuevos utilizan INSERT y no MERGE para evitar sobrescribir el ganador de una carrera. Las colisiones de consumo se reintentan en una transacción nueva.
- La identidad del descuento enviada por Pedidos se deriva de aceptar:pedidoId. Así se protege también un reintento HTTP que genere otro UUID de cambio de estado.
- Los consumidores no descuentan stock; volver a consumir un comando no puede repetir ese descuento.

La persistencia de producción es MySQL, no una colección en memoria. Las pruebas usan H2 en memoria solo como base aislada para comprobar transacciones y restricciones.

Límite deliberado: no hay una transacción distribuida entre las BD de Productos y Pedidos. Si Productos confirma y Pedidos cae antes de confirmar su transacción, puede quedar temporalmente stock descontado con el pedido aún CREADO. Reintentar ACEPTADO recupera el flujo sin descontar otra vez. No se implementó una saga de compensación automática ni una reposición al cancelar.

La outbox reintenta transporte HTTP mientras el evento siga pendiente; eso es distinto de los tres intentos de procesamiento de un mensaje RabbitMQ.

**9. ACK/NACK/retry/DLQ**

- Recepción manual; retry automático de Spring deshabilitado.
- JSON/envelope/payload inválidos o tipo equivocado: basicNack(tag,false,false) inmediato.
- Efecto persistido correctamente o duplicado válido: basicAck(tag,false).
- DataAccessException: hasta tres intentos totales en transacciones separadas, con espera de dos segundos entre intentos.
- Tercer fallo: basicNack(tag,false,false); RabbitMQ lo enruta al DLX y su DLQ.
- Otros errores de procesamiento no recuperables: NACK sin requeue.
- Interrupción de espera: restaura interrupt y envía NACK sin requeue.
- Fallo al transmitir el ACK: se propaga; no se vuelve a ejecutar el efecto ni se envía un NACK en el mismo bloque. Una posterior redelivery queda protegida por el registro persistente.

Los logs incluyen recepción, intento, éxito, ACK, error, NACK, eventId/traceId válidos y DLQ de destino. No registran el contenido completo del mensaje ni credenciales.

El máximo de tres corresponde a una entrega del consumidor. Una pérdida de canal o caída de proceso puede causar redelivery del broker; la idempotencia persiste entre reinicios. No se implementó un contador durable de intentos acumulados entre caídas de proceso.

**10. Frontend**

Se sustituyeron los botones de avanzar/cancelar por un select en la columna Estado. Incluye el estado actual y destinos válidos; queda deshabilitado para quien no puede gestionar, para estados terminales y mientras se procesa un cambio. El botón Ver detalle permanece.

El nuevo endpoint solo recibe estado/eventId, sin reenviar fecha, total ni usuario. Los errores del backend se muestran usando el mensaje recibido. Se conserva el diseño general y la integración MSAL. La sección de notificaciones consulta cada cinco segundos, cancela el temporizador al desmontarse y muestra fallos de consulta.

Las reglas frontend mejoran la interacción; la autoridad final es PedidoService. No se ampliaron rutas ni permisos previos de AUDITOR fuera de este alcance.

**11. Pruebas ejecutadas**

Comandos Maven, desde la raíz (en Windows se utilizó mvn.cmd):

```text
mvn -B -ntp -f bff/pom.xml clean verify
mvn -B -ntp -f pedidos-service/pom.xml clean verify
mvn -B -ntp -f productos-service/pom.xml clean verify
mvn -B -ntp -f rabbitmq-admin-service/pom.xml clean verify
mvn -B -ntp -f messaging-service/pom.xml clean verify
```

| Módulo | Tests finales | Cobertura principal |
|---|---:|---|
| BFF | 7 | Contexto; permisos estado; bloqueo CLIENTE/AUDITOR; scope; usuario JWT; OPTIONS; autenticación |
| Pedidos | 10 | Creación sin descuento; flujo válido/inválido; replay; stock; rollback; cancelación; estado histórico; entrega HTTP pendiente |
| Productos | 15 | Descuento idempotente; UUID alternativo; rollback de lote; conflictos; 10 repeticiones de carrera con stock justo; contexto |
| Messaging | 12 | Persistencia/deduplicación; concurrencia; ACK; NACK; tres intentos; recuperación; fallo ACK; confirms; cocina/comprobante; bindings/DLQ |
| RabbitMQ Admin | 4 | Seis operaciones REST, servicio real con AmqpAdmin simulado y validaciones |
| Frontend | 4 | Transiciones, terminales, compatibilidad histórica y mensajes de error |

Tests backend: 48 ejecuciones. Frontend: 4. Sin fallos en la validación final.

En frontend se ejecutaron npm test y npm run build. No se añadió un runner externo: las pruebas usan node:test. No se ejecutaron pruebas de navegador con autenticación Entra real.

Se hicieron pruebas con broker/canales simulados y bases H2 aisladas. “NACK → DLQ” se verifica como llamada NACK sin requeue más argumentos/bindings de dead lettering; no como tránsito observado en un broker real.

Los primeros intentos clean fallaron por directorios target de OneDrive con atributo ReadOnly. Se retiró ese atributo exclusivamente de directorios generados dentro del workspace. Las pruebas concurrentes descubrieron y permitieron corregir una carrera de lectura del registro de descuento.

**12. Build**

Los cinco módulos Java se compilaron y empaquetaron con Java 17 y Spring Boot 4.1.1. El frontend compiló con Vite. Se inspeccionaron los JAR de Pedidos y Productos para confirmar que no contienen clases antiguas ni dependencias AMQP.

Vite informa un chunk minificado mayor de 500 kB; el build termina correctamente. No se introdujo una reorganización de bundles fuera del alcance.

**13. Docker y configuración**

Compose conserva los seis servicios existentes y añade messaging-service. Solo messaging-service y rabbitmq-admin-service necesitan credenciales RabbitMQ; Pedidos y Productos ya no reciben esas variables.

Comandos ejecutados:
- docker compose config --quiet: exit 0; advirtió variables de frontend y BD no definidas en el entorno actual.
- docker compose --env-file .env.example config --quiet: exit 0.
- docker version --format '{{.Server.Version}}': motor Docker no disponible (named pipe inexistente).

No se ejecutó docker compose build ni se iniciaron contenedores porque el daemon no estaba disponible. Validar Compose no acredita conectividad, credenciales ni salud de los servicios.

El Dockerfile nuevo usa Maven 3.9/Java 17 para compilar con mvn clean package -DskipTests, y JRE 17 para ejecutar el JAR en 8084. Tests se ejecutan por separado y en CI.

Configuración nueva, solo nombres:
- MESSAGING_SERVICE_URL para BFF y Pedidos.
- MESSAGING_DB_URL, MESSAGING_DB_USER, MESSAGING_DB_PASSWORD opcionales.
- RABBITMQ_HOST, RABBITMQ_PORT, RABBITMQ_USER, RABBITMQ_PASSWORD para mensajería.

En Compose, MESSAGING_DB_* puede apuntar a una BD propia; si no se define, se reutiliza la configuración PEDIDOS_DB_* con tablas propias de messaging. En local, por defecto se usa el esquema pedidos360_pedidos ya existente. No hay lecturas de tablas de negocio desde messaging; compartir esquema es únicamente un valor de configuración inicial para evitar provisionar otra BD de forma implícita.

No se editó .env ni .env.example. No se cambiaron los perfiles local/rds existentes. El nuevo servicio tiene perfiles propios. Los nuevos registros requieren tres tablas nuevas al arrancar con el ddl-auto=update ya usado por el proyecto; no se ejecutó DDL contra MySQL/RDS en esta tarea.

**14. Cosas no comprobadas y límites**

- Tránsito real RabbitMQ, confirms/returns, Management, DLQ y reinicio del broker.
- Comportamiento MySQL/RDS real, permisos para nuevas tablas y concurrencia bajo carga en ese motor.
- Flujo completo de navegador con Microsoft Entra ID/MSAL, EC2 y API Gateway.
- Build/arranque de imágenes Docker.
- Entrega de correo o push externo: EMAIL_SEND implementa notificación interna persistente, no SMTP.
- Cocina y factura: registros persistentes de demostración; el comprobante es interno, no tributario ni PDF.
- Recuperación automática de la ventana de fallo entre BD de stock y pedido: requiere reintentar aceptación; no hay saga.
- Contador durable de intentos entre caídas del proceso: no implementado.
- API administrativa se probó con AmqpAdmin simulado, no contra un broker.
- API Gateway no tiene configuración versionada que requiera editarse aquí. Los endpoints nuevos permanecen bajo /api/bff; verificar en AWS que las rutas existentes los incluyan.
- No se aplicó limpieza automática de topología vieja; revisar mensajes pendientes antes de retirarla.
- Los endpoints internos conservan el modelo de confianza de red del proyecto. messaging-service no publica puerto al host, pero los puertos previamente publicados de otros servicios no se endurecieron en este refactor.

**15. Pasos de prueba manual**

Usar un entorno de pruebas con sus variables existentes configuradas, MySQL disponible y Docker iniciado. No introducir credenciales en archivos versionados.

1. Ejecutar docker compose config --quiet y docker compose up -d --build. En local sin certificados del Compose AWS, ejecutar Java con perfil local y React con npm run dev, manteniendo RabbitMQ de desarrollo. Exportar las variables RABBITMQ_* para messaging-service. No usar credenciales de producción en estas pruebas.
2. Como CLIENTE, crear un pedido de dos unidades de un producto con stock 10. Confirmar que queda CREADO y el stock continúa en 10.
3. Como OPERADOR, seleccionar ACEPTADO. Confirmar stock 8; después EN_PREPARACION, DESPACHADO y ENTREGADO. Intentar CREADO → DESPACHADO mediante PUT /api/bff/pedidos/{id}/estado debe devolver 409. Body: {"estado":"DESPACHADO","eventId":"<UUID nuevo>"}.
4. Repetir el mismo PUT de aceptación con el mismo eventId: no debe disminuir stock ni crear otro resultado. Cancelar un segundo pedido y comprobar que no puede volver a aceptarse.
5. Volver a la cuenta CLIENTE y a Pedidos; esperar unos segundos por outbox y polling. Ver notificaciones “Su pedido fue aceptado”, “está en preparación”, etc. La cuenta OPERADOR ve sus propias notificaciones, no las de otro usuario.
6. Abrir RabbitMQ Management y comprobar cmd.direct, cmd.topic, cmd.dead.dlx, las tres queues y sus tres DLQ. Revisar docker compose logs messaging-service: deben aparecer eventId, intentos, éxito y ACK.
7. En Management, publicar en cmd.direct con routing key email.send y cuerpo texto inválido (por ejemplo, no-es-json). Debe aparecer NACK requeue=false y un mensaje en q.cmd.email.dlq. Inspeccionarlo con requeue=true si se quiere conservar evidencia.
8. Para comprobar deduplicación de consumo, copiar un envelope válido de una ejecución de prueba (mismo eventId y type EMAIL_SEND) y publicarlo dos veces: debe haber dos ACK y una sola notificación. Cambiar pedidoId conservando eventId/type debe producir NACK/DLQ.
9. Para fallo recuperable, solo en entorno aislado interrumpir temporalmente la BD de mensajería, publicar un envelope válido y observar intentos 1/3, 2/3, 3/3 y NACK/DLQ. Restaurar la BD. No detener RDS ni bases compartidas para esta prueba.
10. Probar el administrador con nombres temporales: POST /api/rabbitmq/queues {"nombre":"prueba.queue","durable":true}; POST /api/rabbitmq/exchanges {"nombre":"prueba.exchange","durable":true}; POST /api/rabbitmq/bindings {"cola":"prueba.queue","exchange":"prueba.exchange","routingKey":"prueba.key"}. Luego DELETE /bindings con el mismo body, DELETE /queues/prueba.queue y DELETE /exchanges/prueba.exchange. Un POST con nombre vacío debe devolver 400. No eliminar la topología operativa.

Para preparar manualmente un mensaje válido, utilizar este esquema con UUIDs reales y un usuario de prueba:

```json
{
  "type": "EMAIL_SEND",
  "eventId": "<UUID>",
  "timestamp": "2026-10-30T18:00:00Z",
  "traceId": "<UUID>",
  "correlationId": "<UUID>",
  "payload": {
    "pedidoId": 1,
    "estadoAnterior": "ACEPTADO",
    "estadoNuevo": "EN_PREPARACION",
    "usuario": "<usuario de prueba>"
  }
}
```

**16. Git**

Cambios sin staging/commit/push/merge, listos para revisar en GitHub Desktop. Se verificó git diff --check. No se cambiaron ramas. target/, node_modules/ y .env no se añadieron al índice. El nuevo módulo incluye .gitignore y .dockerignore. Los logs de verificación y artefactos de build quedan ignorados.
