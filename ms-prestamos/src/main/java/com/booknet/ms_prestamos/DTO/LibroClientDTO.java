package com.booknet.ms_prestamos.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LibroClientDTO {
    private Long id;
    private String titulo;
    private String isbn;
    private Integer totalStock;
    private Integer stockDisponible;
    private Boolean estaDisponible;
}