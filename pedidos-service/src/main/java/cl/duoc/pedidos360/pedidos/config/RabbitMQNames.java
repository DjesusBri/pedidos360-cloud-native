package cl.duoc.pedidos360.pedidos.config;

public final class RabbitMQNames {

    private RabbitMQNames() {
    }

    public static final String PEDIDOS_EXCHANGE = "pedidos.exchange";
    public static final String PEDIDOS_QUEUE = "pedidos.queue";
    public static final String PEDIDOS_ROUTING_KEY = "pedido.creado";

    public static final String PEDIDOS_DLX = "pedidos.dlx";
    public static final String PEDIDOS_DLQ = "pedidos.dlq";
    public static final String PEDIDOS_DLQ_ROUTING_KEY = "pedido.fallido";
}