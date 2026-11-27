package com.booknet.ms_prestamos.Client;

import com.booknet.ms_prestamos.DTO.LibroClientDTO;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class LibroClient {

    private final RestClient restClient;
    private static final String BASE_URL = "http://localhost:8081/api/libros";

    public LibroClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public LibroClientDTO obtenerLibroPorId(Long libroId) {
        return restClient.get()
                .uri(BASE_URL + "/{id}", libroId)
                .retrieve()
                .body(LibroClientDTO.class);
    }

    public LibroClientDTO actualizarStock(Long libroId, int cantidad) {
        return restClient.patch()
                .uri(BASE_URL + "/{id}/stock?cantidad={cantidad}", libroId, cantidad)
                .retrieve()
                .body(LibroClientDTO.class);
    }
}