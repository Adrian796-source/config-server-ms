package com.adrian.carrito.repository;

import com.adrian.carrito.dto.ProductoDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;


// Feign usará el 'name' para descubrir el servicio a través de Eureka.
@FeignClient(name = "producto")
public interface IProductoAPI {

    @GetMapping("/producto/")
    List<ProductoDTO> getProductos();

    @GetMapping("/producto/{idProducto}")
    ProductoDTO getProducto(@PathVariable("idProducto") Long idProducto);

}

