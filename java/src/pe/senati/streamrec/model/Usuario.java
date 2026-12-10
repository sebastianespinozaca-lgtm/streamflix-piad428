package pe.senati.streamrec.model;

import java.util.Collections;
import java.util.List;

/** Suscriptor de StreamFlix. */
public class Usuario {

    private final int id;
    private final String nombre;
    private final int edad;
    private final String pais;
    private final String dispositivo;
    private final List<String> generosFavoritos;

    public Usuario(int id, String nombre, int edad, String pais, String dispositivo,
                   List<String> generosFavoritos) {
        this.id = id;
        this.nombre = nombre;
        this.edad = edad;
        this.pais = pais;
        this.dispositivo = dispositivo;
        this.generosFavoritos = Collections.unmodifiableList(generosFavoritos);
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public int getEdad() {
        return edad;
    }

    public String getPais() {
        return pais;
    }

    public String getDispositivo() {
        return dispositivo;
    }

    public List<String> getGenerosFavoritos() {
        return generosFavoritos;
    }

    @Override
    public String toString() {
        return nombre + " (#" + id + ", " + pais + ", " + dispositivo + ")";
    }
}
