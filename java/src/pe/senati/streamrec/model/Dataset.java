package pe.senati.streamrec.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Contenedor inmutable con el catálogo, los usuarios y las interacciones. */
public class Dataset {

    private final List<Usuario> usuarios;
    private final List<Pelicula> peliculas;
    private final List<Calificacion> calificaciones;
    private final Map<Integer, Usuario> indiceUsuarios = new HashMap<>();
    private final Map<Integer, Pelicula> indicePeliculas = new HashMap<>();

    public Dataset(List<Usuario> usuarios, List<Pelicula> peliculas, List<Calificacion> calificaciones) {
        this.usuarios = Collections.unmodifiableList(usuarios);
        this.peliculas = Collections.unmodifiableList(peliculas);
        this.calificaciones = Collections.unmodifiableList(calificaciones);
        for (Usuario u : usuarios) {
            indiceUsuarios.put(u.getId(), u);
        }
        for (Pelicula p : peliculas) {
            indicePeliculas.put(p.getId(), p);
        }
    }

    public List<Usuario> getUsuarios() {
        return usuarios;
    }

    public List<Pelicula> getPeliculas() {
        return peliculas;
    }

    public List<Calificacion> getCalificaciones() {
        return calificaciones;
    }

    public Usuario usuario(int id) {
        return indiceUsuarios.get(id);
    }

    public Pelicula pelicula(int id) {
        return indicePeliculas.get(id);
    }
}
