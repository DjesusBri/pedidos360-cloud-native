package cl.duoc.pedidos360.productos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class DescontarStockRequest {

    @NotNull
    @Min(1)
    private Integer cantidad;

    public DescontarStockRequest() {
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
