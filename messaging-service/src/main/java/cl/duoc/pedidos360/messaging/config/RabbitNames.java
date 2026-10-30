package cl.duoc.pedidos360.messaging.config;

public final class RabbitNames {
    private RabbitNames() {}
    public static final String DIRECT = "cmd.direct";
    public static final String TOPIC = "cmd.topic";
    public static final String DLX = "cmd.dead.dlx";
    public static final String EMAIL_QUEUE = "q.cmd.email";
    public static final String KITCHEN_QUEUE = "q.cmd.kitchen";
    public static final String INVOICE_QUEUE = "q.cmd.invoice";
    public static final String EMAIL_DLQ = "q.cmd.email.dlq";
    public static final String KITCHEN_DLQ = "q.cmd.kitchen.dlq";
    public static final String INVOICE_DLQ = "q.cmd.invoice.dlq";
    public static final String EMAIL_KEY = "email.send";
    public static final String KITCHEN_KEY = "kitchen.ticket";
    public static final String INVOICE_KEY = "invoice.gen";
    public static final String EMAIL_PATTERN = "email.*";
    public static final String KITCHEN_PATTERN = "kitchen.#";
    public static final String INVOICE_PATTERN = "invoice.*";
}
