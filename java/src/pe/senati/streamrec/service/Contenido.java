package pe.senati.streamrec.service;

import pe.senati.streamrec.model.Calificacion;
import pe.senati.streamrec.model.Pelicula;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Filtrado basado en contenido: vectoriza cada película con TF-IDF sobre
 * género, director, quinquenio y palabras de la sinopsis, y compara el perfil
 * del usuario (promedio ponderado por calificación) con cada candidata.
 */
public class Contenido {

    private final Map<String, Integer> vocabulario = new HashMap<>();
    private final Map<Integer, double[]> vectores = new HashMap<>();
    private int dimension;

    public void ajustar(List<Pelicula> peliculas) {
        Map<Integer, Map<String, Integer>> frecuencia = new HashMap<>();
        Map<String, Integer> documento = new HashMap<>();

        for (Pelicula p : peliculas) {
            Map<String, Integer> cuenta = new HashMap<>();
            for (String t : terminos(p)) {
                cuenta.merge(t, 1, Integer::sum);
            }
            frecuencia.put(p.getId(), cuenta);
            for (String t : cuenta.keySet()) {
                documento.merge(t, 1, Integer::sum);
            }
        }

        List<String> vocab = new ArrayList<>(documento.keySet());
        Collections.sort(vocab);
        for (int i = 0; i < vocab.size(); i++) {
            vocabulario.put(vocab.get(i), i);
        }
        dimension = vocab.size();

        int n = peliculas.size();
        for (Pelicula p : peliculas) {
            double[] v = new double[dimension];
            double norma = 0.0;
            for (Map.Entry<String, Integer> e : frecuencia.get(p.getId()).entrySet()) {
                int idx = vocabulario.get(e.getKey());
                double idf = Math.log((1.0 + n) / (1.0 + documento.get(e.getKey()))) + 1.0;
                v[idx] = (1.0 + Math.log(e.getValue())) * idf;
                norma += v[idx] * v[idx];
            }
            norma = Math.sqrt(norma);
            if (norma > 0) {
                for (int i = 0; i < dimension; i++) {
                    v[i] /= norma;
                }
            }
            vectores.put(p.getId(), v);
        }
    }

    private List<String> terminos(Pelicula p) {
        List<String> t = new ArrayList<>();
        t.add("g:" + p.getGenero());
        t.add("d:" + p.getDirector());
        t.add("a:" + (p.getAnio() / 5));
        for (String w : p.getSinopsis().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (w.length() > 3) {
                t.add("w:" + w);
            }
        }
        return t;
    }

    public double similitud(int peliculaA, int peliculaB) {
        double[] a = vectores.get(peliculaA);
        double[] b = vectores.get(peliculaB);
        if (a == null || b == null) {
            return 0.0;
        }
        double s = 0.0;
        for (int i = 0; i < a.length; i++) {
            s += a[i] * b[i];
        }
        return Math.max(0.0, Math.min(1.0, s));
    }

    /** Perfil del usuario: promedio de los vectores de lo que calificó bien. */
    public double[] perfil(List<Calificacion> calificaciones) {
        double[] suma = new double[dimension];
        double pesoTotal = 0.0;
        for (Calificacion c : calificaciones) {
            double[] v = vectores.get(c.getPeliculaId());
            if (v == null) {
                continue;
            }
            double peso = c.getValor() - 2.5;
            if (peso <= 0) {
                continue;
            }
            for (int i = 0; i < dimension; i++) {
                suma[i] += peso * v[i];
            }
            pesoTotal += peso;
        }
        if (pesoTotal > 0) {
            for (int i = 0; i < dimension; i++) {
                suma[i] /= pesoTotal;
            }
        }
        return suma;
    }

    public double puntaje(double[] perfil, int peliculaId) {
        double[] v = vectores.get(peliculaId);
        if (v == null) {
            return 0.0;
        }
        double s = 0.0;
        for (int i = 0; i < v.length; i++) {
            s += perfil[i] * v[i];
        }
        return Math.max(0.0, Math.min(1.0, s));
    }

    public int getDimension() {
        return dimension;
    }
}
