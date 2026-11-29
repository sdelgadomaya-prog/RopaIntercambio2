package es.safareyes.servicios;
import es.safareyes.modelos.Prenda;
import es.safareyes.modelos.Perfil;
import es.safareyes.modelos.Estilo;
import es.safareyes.modelos.EstadoPublicacionPrenda;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.util.ArrayList;
import java.util.List;

public class FiltrosPrenda {
    public static Specification<Prenda> buscarPrendas(
            Long categoria,
            String texto,
            String talla,
            String estado,
            Long idEstilo,
            String ciudad,
            String modalidad) {

        return (root, query, cb) -> {
            List<Predicate> filtros = new ArrayList<>();
            //solo mostrar prendas disponibles
            filtros.add(cb.isTrue(root.get("disponibilidad")));

            filtros.add(
                    cb.equal(root.get("estadoPublicacion"),
                            EstadoPublicacionPrenda.DISPONIBLE));

            //filtrar por categoría
            if (categoria != null) {
                filtros.add(
                        cb.equal(root.get("categoria").get("idCategoria"), categoria)
                );
            }

            //buscar por título
            if (texto != null && !texto.isBlank()) {
                filtros.add(
                        cb.like(cb.lower(root.get("titulo")),
                                "%" + texto.trim().toLowerCase() + "%")
                );
            }

            //filtrar por talla
            if (talla != null && !talla.isBlank()) {
                filtros.add(
                        cb.equal(cb.lower(root.get("talla")), talla.trim().toLowerCase()
                        )
                );
            }

            //filtrar por estado de conservación
            if (estado != null && !estado.isBlank()) {
                filtros.add(
                        cb.equal(cb.lower(root.get("estado")),
                                estado.trim().toLowerCase()
                        )
                );
            }

            //filtrar por estilo del propietario
            if (idEstilo != null) {
                Join<Prenda, Perfil> perfil =
                        root.join("perfil");
                Join<Perfil, Estilo> estilos =
                        perfil.join("estilos");
                filtros.add(cb.equal(estilos.get("id"), idEstilo)
                );

                //evitar prendas repetidas
                query.distinct(true);
            }

            //filtrar por ciudad
            if (ciudad != null && !ciudad.isBlank()) {
                filtros.add(
                        cb.like(cb.lower(root.get("perfil").get("ciudad")),
                                "%" + ciudad.trim().toLowerCase() + "%"
                        )
                );
            }

            //filtrar por modalidad
            if (modalidad != null && !modalidad.isBlank()) {
                if (modalidad.equalsIgnoreCase("PRESTAMO")) {
                    filtros.add(cb.isTrue(root.get("permitePrestamo"))
                    );
                } else if (modalidad.equalsIgnoreCase("INTERCAMBIO")) {
                    filtros.add(cb.isTrue(root.get("permiteIntercambio"))
                    );
                }
            }

            //aplicar todos los filtros juntos
            return cb.and(filtros.toArray(new Predicate[0]));
        };
    }
}