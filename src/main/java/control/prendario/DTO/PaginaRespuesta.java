package control.prendario.DTO;

import org.springframework.data.domain.Page;

import java.util.List;

/** Contrato estable de los listados; la consulta y el conteo se ejecutan en la base de datos. */
public record PaginaRespuesta<T>(List<T> content, int number, int size, long totalElements,
                                 int totalPages, boolean first, boolean last) {
    public static <T> PaginaRespuesta<T> de(Page<T> pagina) {
        return new PaginaRespuesta<>(pagina.getContent(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages(), pagina.isFirst(), pagina.isLast());
    }
}
