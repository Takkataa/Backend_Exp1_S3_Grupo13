package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.dto.ProductoVendido;
import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Acceso a datos de ventas.
 */
@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    /**
     * Compras de un cliente.
     */
    List<Venta> findByUsuarioId(Long usuarioId);
    /**
     * Ventas dentro de un rango de fechas (base para reportes).
     */
    List<Venta> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin);

    /**
     * Productos más vendidos entre dos fechas: unidades y monto por producto, de mayor a menor.
     * Cada aparición de un producto en una venta cuenta como una unidad.
     */
    @Query("select new com.petsalud.backendpetsalud.dto.ProductoVendido("
            + "p.id, p.nombre, p.categoria, count(p), sum(p.precio)) "
            + "from Venta v join v.productos p "
            + "where v.fecha between :desde and :hasta "
            + "group by p.id, p.nombre, p.categoria "
            + "order by count(p) desc, p.nombre asc")
    List<ProductoVendido> productosMasVendidos(@Param("desde") LocalDateTime desde,
                                               @Param("hasta") LocalDateTime hasta,
                                               Pageable limite);
}
