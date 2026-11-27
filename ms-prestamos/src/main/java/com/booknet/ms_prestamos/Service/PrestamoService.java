package com.booknet.ms_prestamos.Service;

import com.booknet.ms_prestamos.Client.UsuarioClient;
import com.booknet.ms_prestamos.Client.LibroClient;
import com.booknet.ms_prestamos.DTO.LibroClientDTO;
import com.booknet.ms_prestamos.DTO.UsuarioClientDTO;
import com.booknet.ms_prestamos.Model.EstadoPrestamo;
import com.booknet.ms_prestamos.Model.Prestamo;
import com.booknet.ms_prestamos.Repository.PrestamoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class PrestamoService {

    private final PrestamoRepository prestamoRepository;
    private final LibroClient libroClient;
    private final UsuarioClient usuarioClient;
    private static final Logger log = LoggerFactory.getLogger(PrestamoService.class);
    private static final int MAX_PRESTAMOS_ACTIVOS = 3;

    public PrestamoService(PrestamoRepository prestamoRepository, LibroClient libroClient, UsuarioClient usuarioClient) {
        this.prestamoRepository = prestamoRepository;
        this.libroClient = libroClient;
        this.usuarioClient = usuarioClient;
    }

    // LISTAR TODOS
    public List<Prestamo> listarTodos() {
        return prestamoRepository.findAll();
    }

    // BUSCAR POR ID
    public Prestamo buscarPorId(Long id) {
        return prestamoRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("El préstamo con ID {} no existe.", id);
                    return new RuntimeException("El préstamo no existe.");
                });
    }

    // LISTAR POR USUARIO
    public List<Prestamo> listarPorUsuario(Long usuarioId) {
        return prestamoRepository.findByUsuarioId(usuarioId);
    }

    // LISTAR POR LIBRO
    public List<Prestamo> listarPorLibro(Long libroId) {
        return prestamoRepository.findByLibroId(libroId);
    }

    // LISTAR POR ESTADO
    public List<Prestamo> listarPorEstado(EstadoPrestamo estado) {
        return prestamoRepository.findByEstado(estado);
    }

    // CREAR PRÉSTAMO
    @Transactional
    public Prestamo crear(Prestamo prestamo) {
        log.info("Solicitando préstamo para usuario ID {} y libro ID {}",
                prestamo.getUsuarioId(), prestamo.getLibroId());

        // VALIDAR USER
        UsuarioClientDTO usuario = usuarioClient.obtenerUsuarioPorId(prestamo.getUsuarioId());
        if (usuario == null) {
            log.warn("No se encontró el usuario ID {} en ms-usuarios.", prestamo.getUsuarioId());
            throw new RuntimeException("El usuario solicitado no existe.");
        }

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            log.warn("El usuario ID {} está inactivo.", prestamo.getUsuarioId());
            throw new RuntimeException("El usuario no está activo para solicitar préstamos.");
        }

        long prestamosActivos = prestamoRepository.findByUsuarioId(prestamo.getUsuarioId()).stream()
                .filter(p -> p.getEstado() != EstadoPrestamo.DEVUELTO)
                .count();

        if (prestamosActivos >= MAX_PRESTAMOS_ACTIVOS) {
            log.warn("Usuario ID {} alcanzó el límite de {} préstamos activos.",
                    prestamo.getUsuarioId(), MAX_PRESTAMOS_ACTIVOS);
            throw new RuntimeException("El usuario alcanzó el límite máximo de préstamos activos.");
        }

        // 1. Consultar libro en ms-libro
        LibroClientDTO libro = libroClient.obtenerLibroPorId(prestamo.getLibroId());
        if (libro == null) {
            log.warn("No se encontró el libro ID {} en ms-libro.", prestamo.getLibroId());
            throw new RuntimeException("El libro solicitado no existe.");
        }

        // 2. Verificar disponibilidad y stock
        boolean disponible = Boolean.TRUE.equals(libro.getEstaDisponible())
                && libro.getStockDisponible() != null
                && libro.getStockDisponible() > 0;

        if (!disponible) {
            log.warn("Libro ID {} sin stock disponible (stockDisponible={}).",
                    prestamo.getLibroId(), libro.getStockDisponible());
            throw new RuntimeException("El libro no tiene stock disponible para préstamo.");
        }

        // 3. Guardar préstamo
        Prestamo prestamoGuardado = prestamoRepository.save(prestamo);

        // 4. Descontar 1 unidad en ms-libro
        libroClient.actualizarStock(prestamo.getLibroId(), -1);

        log.info("Préstamo ID {} registrado y stock descontado para libro ID {}",
                prestamoGuardado.getId(), prestamo.getLibroId());

        return prestamoGuardado;
    }

    // REGISTRAR DEVOLUCIÓN DE LIBRO
    @Transactional
    public Prestamo registrarDevolucion(Long id) {
        Prestamo prestamo = buscarPorId(id);

        if (prestamo.getEstado() == EstadoPrestamo.DEVUELTO) {
            log.warn("El préstamo ID {} ya fue devuelto anteriormente.", id);
            throw new RuntimeException("El préstamo ya se encuentra devuelto.");
        }

        prestamo.setFechaDevolucionReal(LocalDate.now());
        prestamo.setEstado(EstadoPrestamo.DEVUELTO);

        Prestamo prestamoActualizado = prestamoRepository.save(prestamo);

        // Devolver 1 unidad al stock en ms-libro
        libroClient.actualizarStock(prestamo.getLibroId(), 1);

        log.info("Libro devuelto con éxito para el préstamo ID {} y stock repuesto en libro ID {}",
                id, prestamo.getLibroId());

        return prestamoActualizado;
    }

    // ELIMINAR PRÉSTAMO
    public void eliminar(Long id) {
        buscarPorId(id);
        log.info("Eliminando préstamo con ID: {}", id);
        prestamoRepository.deleteById(id);
    }
}