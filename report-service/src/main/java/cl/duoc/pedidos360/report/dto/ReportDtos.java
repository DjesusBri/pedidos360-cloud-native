package cl.duoc.pedidos360.report.dto;
import java.math.BigDecimal;
import java.time.Instant;
public final class ReportDtos {
    private ReportDtos() {}
    public record Resumen(BigDecimal ventasTotales, long cantidadPedidos, long pedidosEntregados) {}
    public record VentaHora(Instant hora, BigDecimal ventas, long pedidos) {}
    public record Estado(String estado, long cantidad) {}
    public record TopProducto(Long productoId, String nombre, long cantidad, BigDecimal ventas) {}
    public record LeadTime(long pedidosConMedicion, double promedioSegundos) {}
}
