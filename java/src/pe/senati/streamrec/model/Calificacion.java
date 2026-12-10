package pe.senati.streamrec.model;

/** Evento de calificación: un usuario puntúa una película de 1 a 5. */
public class Calificacion {

    private final int usuarioId;
    private final int peliculaId;
    private final int valor;
    private final long marca;

    public Calificacion(int usuarioId, int peliculaId, int valor, long marca) {
        this.usuarioId = usuarioId;
        this.peliculaId = peliculaId;
        this.valor = valor;
        this.marca = marca;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public int getPeliculaId() {
        return peliculaId;
    }

    public int getValor() {
        return valor;
    }

    public long getMarca() {
        return marca;
    }

    @Override
    public String toString() {
        return "u" + usuarioId + " -> p" + peliculaId + " : " + valor;
    }
}
