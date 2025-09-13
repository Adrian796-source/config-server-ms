package com.adrian.carrito.service;

import com.adrian.carrito.dto.CarritoDTO;
import com.adrian.carrito.dto.ProductoDTO;
import com.adrian.carrito.model.Carrito;
import com.adrian.carrito.repository.ICarritoRepository;
import com.adrian.carrito.repository.IProductoAPI;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CarritoService implements ICarritoService {

    @Autowired
    private ICarritoRepository carritoRepository;

    @Autowired
    private IProductoAPI productoAPI;

    @Override
    public void createCarrito(List<Long> idsProductos) {
        Carrito carrito = new Carrito();
        carrito.setProductos(idsProductos);
        carritoRepository.save(carrito);
    }

    @Override
    @CircuitBreaker(name = "productos-service", fallbackMethod = "fallbackGetCarrito")
    public CarritoDTO getCarrito(Long idCarrito) {
        Optional<Carrito> optionalCarrito = carritoRepository.findById(idCarrito);
        if (optionalCarrito.isPresent()) {
            Carrito carrito = optionalCarrito.get();
            double total = 0.0;
            List<ProductoDTO> listaProductos = new ArrayList<>();

            for (Long idProducto : carrito.getProductos()) {
                ProductoDTO producto = productoAPI.getProducto(idProducto);
                if (producto != null) {
                    listaProductos.add(producto);
                    total += producto.getPrecio();
                }
            }

            CarritoDTO carritoDTO = new CarritoDTO();
            carritoDTO.setIdCarrito(carrito.getIdCarrito());
            carritoDTO.setPrecioTotal(total);
            carritoDTO.setListaProductos(listaProductos);
            return carritoDTO;
        }
        return null; // Or throw an exception if carrito not found
    }

    // ---- MÉTODO DE FALLBACK ----
    // Debe tener la misma firma que el método original, más un parámetro Throwable al final.
    public CarritoDTO fallbackGetCarrito(Long idCarrito, Throwable t) {
        // Log del error (muy importante en un caso real)
        System.out.println("Error: " + t.getMessage());
        System.out.println("Ejecutando método de fallback para getCarrito()...");

        // Creamos una respuesta degradada. Devolvemos el ID del carrito pero sin productos.
        // Un precio negativo puede ser una señal para el cliente de que los datos no son completos.
        return new CarritoDTO(idCarrito, -1.0, new ArrayList<>());
    }


    @Override
    public List<CarritoDTO> getCarritos() {
        List<Carrito> carritos = carritoRepository.findAll();
        return carritos.stream()
                .map(carrito -> getCarrito(carrito.getIdCarrito())) // Reusing getCarrito to build DTO
                .collect(Collectors.toList());
    }

    @Override
    public void deleteCarrito(Long idCarrito) {
        carritoRepository.deleteById(idCarrito);
    }

    @Override
    public void addProducto(Long idCarrito, Long idProducto) {
        Optional<Carrito> optionalCarrito = carritoRepository.findById(idCarrito);
        if (optionalCarrito.isPresent()) {
            Carrito carrito = optionalCarrito.get();
            carrito.getProductos().add(idProducto);
            carritoRepository.save(carrito);
        }
    }

    @Override
    public void deleteProducto(Long idCarrito, Long idProducto) {
        Optional<Carrito> optionalCarrito = carritoRepository.findById(idCarrito);
        if (optionalCarrito.isPresent()) {
            Carrito carrito = optionalCarrito.get();
            carrito.getProductos().remove(idProducto);
            carritoRepository.save(carrito);
        }
    }
}
