package cl.duoc.pedidos360.productos.config;

public final class RabbitMQNames {

    private RabbitMQNames() {
    }

    public static final String PRODUCTOS_EXCHANGE = "productos.exchange";

    public static final String PRODUCTOS_QUEUE = "productos.queue";

    public static final String PRODUCTOS_ROUTING_KEY = "producto.actualizado";

    public static final String PRODUCTOS_DLX = "productos.dlx";

    public static final String PRODUCTOS_DLQ = "productos.dlq";

    public static final String PRODUCTOS_DLQ_ROUTING_KEY = "producto.fallido";
}