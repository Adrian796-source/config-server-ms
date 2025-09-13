package com.adrian.venta.service;

import com.adrian.venta.dto.CarritoDTO;
import com.adrian.venta.dto.VentaDTO;
import com.adrian.venta.model.Venta;
import com.adrian.venta.repository.ICarritoAPI;
import com.adrian.venta.repository.IVentaRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class VentaService implements IVentaService {

    @Autowired
    private IVentaRepository ventaRepo;

    @Autowired
    private ICarritoAPI carritoAPI;

    @Override
    public void saveVenta(Venta venta) {
        ventaRepo.save(venta);
    }

    @Override
    @CircuitBreaker(name = "carrito-service", fallbackMethod = "fallbackFindVenta")
    public VentaDTO findVenta(Long idVenta) {
        // 1. Buscar la venta en la BD local (esto no se protege, es local)
        Venta venta = ventaRepo.findById(idVenta).orElse(null);
        if (venta == null) {
            return null;
        }

        // 2. Buscar el carrito en el microservicio carrito (ESTA ES LA LLAMADA PROTEGIDA)
        CarritoDTO carrito = carritoAPI.findCarritoById(venta.getIdCarrito());

        // 3. Crear y devolver el VentaDTO completo
        VentaDTO ventaDTO = new VentaDTO();
        ventaDTO.setIdVenta(venta.getIdVenta());
        ventaDTO.setFecha(venta.getFecha());
        ventaDTO.setCarrito(carrito);

        return ventaDTO;
    }

    // ---- MÉTODO DE FALLBACK ----
    public VentaDTO fallbackFindVenta(Long idVenta, Throwable t) {
        // Log del error (muy importante en un caso real)
        System.out.println("Error: " + t.getMessage());
        System.out.println("Ejecutando método de fallback para findVenta()...");

        // 1. Buscar la venta localmente (esto no debería fallar)
        Venta venta = ventaRepo.findById(idVenta).orElse(null);

        // 2. Crear un CarritoDTO por defecto
        CarritoDTO carritoDefault = new CarritoDTO(-1L, 0.0, new ArrayList<>());

        // 3. Crear el VentaDTO de respuesta degradada
        VentaDTO ventaDTO = new VentaDTO();
        if (venta != null) {
            ventaDTO.setIdVenta(venta.getIdVenta());
            ventaDTO.setFecha(venta.getFecha());
        }
        ventaDTO.setCarrito(carritoDefault);

        return ventaDTO;
    }

    @Override
    public List<VentaDTO> findAllVentas() {
        List<Venta> listaVentas = ventaRepo.findAll();
        List<VentaDTO> listaVentasDTO = new ArrayList<>();

        for (Venta venta : listaVentas) {
            listaVentasDTO.add(this.findVenta(venta.getIdVenta()));
        }

        return listaVentasDTO;
    }

    @Override
    public void deleteVenta(Long idVenta) {
        ventaRepo.deleteById(idVenta);
    }

    @Override
    public VentaDTO editVenta(Long idVenta, Venta venta) {
        Venta ventaExistente = ventaRepo.findById(idVenta).orElse(null);

        if (ventaExistente != null) {
            ventaExistente.setFecha(venta.getFecha());
            ventaExistente.setIdCarrito(venta.getIdCarrito());
            this.saveVenta(ventaExistente);

            return this.findVenta(idVenta);
        }
        return null;
    }
}
