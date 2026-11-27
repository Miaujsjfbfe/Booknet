package com.booknet.ms_prestamos.Client;

import com.booknet.ms_prestamos.DTO.UsuarioClientDTO;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UsuarioClient {

    private final RestClient restClient;
    private static final String BASE_URL = "http://localhost:8084/api/usuarios";

    public UsuarioClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public UsuarioClientDTO obtenerUsuarioPorId(Long usuarioId) {
        return restClient.get()
                .uri(BASE_URL + "/{id}", usuarioId)
                .retrieve()
                .body(UsuarioClientDTO.class);
    }
}