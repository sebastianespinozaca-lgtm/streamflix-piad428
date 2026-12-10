package pe.senati.streamrec.model;

/**
 * Película del catálogo de StreamFlix.
 *
 * El campo {@code puntaje} no forma parte de los datos originales: lo escribe
 * {@link pe.senati.streamrec.service.RankingHibrido} antes de ordenar el top-k.
 */
public class Pelicula {

    private final int id;
    private final String titulo;
    private final String genero;
    private final String director;
    private final int anio;
    private final String sinopsis;
    private double puntaje;

    public Pelicula(int id, String titulo, String genero, String director, int anio, String sinopsis) {
        this.id = id;
        this.titulo = titulo;
        this.genero = genero;
        this.director = director;
        this.anio = anio;
        this.sinopsis = sinopsis;
    }

    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getGenero() {
        return genero;
    }

    public String getDirector() {
        return director;
    }

    public int getAnio() {
        return anio;
    }

    public String getSinopsis() {
        return sinopsis;
    }

    public double getPuntaje() {
        return puntaje;
    }

    public void setPuntaje(double puntaje) {
        this.puntaje = puntaje;
    }

    @Override
    public String toString() {
        return titulo + " [" + genero + ", " + anio + "]";
    }
}
