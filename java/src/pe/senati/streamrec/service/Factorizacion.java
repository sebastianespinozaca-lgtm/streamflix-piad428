package pe.senati.streamrec.service;

import pe.senati.streamrec.model.Calificacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Filtrado colaborativo por factorización de matrices (SVD) entrenado con
 * descenso de gradiente estocástico.
 *
 * predice(u, i) = media + sesgo_usuario[u] + sesgo_pelicula[i] + p[u] · q[i]
 */
public class Factorizacion {

    private final int factores;
    private final int epocas;
    private final double alfa;
    private final double lambda;
    private final Random rnd = new Random(7L);

    private double media;
    private double[] sesgoUsuario;
    private double[] sesgoPelicula;
    private double[][] p;
    private double[][] q;

    public Factorizacion(int factores, int epocas, double alfa, double lambda) {
        this.factores = factores;
        this.epocas = epocas;
        this.alfa = alfa;
        this.lambda = lambda;
    }

    public void entrenar(List<Calificacion> datos, int nUsuarios, int nPeliculas) {
        media = 0.0;
        for (Calificacion c : datos) {
            media += c.getValor();
        }
        media = datos.isEmpty() ? 0.0 : media / datos.size();

        sesgoUsuario = new double[nUsuarios + 1];
        sesgoPelicula = new double[nPeliculas + 1];
        p = new double[nUsuarios + 1][factores];
        q = new double[nPeliculas + 1][factores];
        for (int u = 1; u <= nUsuarios; u++) {
            for (int f = 0; f < factores; f++) {
                p[u][f] = rnd.nextGaussian() * 0.05;
            }
        }
        for (int i = 1; i <= nPeliculas; i++) {
            for (int f = 0; f < factores; f++) {
                q[i][f] = rnd.nextGaussian() * 0.05;
            }
        }

        List<Calificacion> barajado = new ArrayList<>(datos);
        double tasa = alfa;
        for (int epoca = 0; epoca < epocas; epoca++) {
            Collections.shuffle(barajado, rnd);
            for (Calificacion c : barajado) {
                int u = c.getUsuarioId();
                int i = c.getPeliculaId();
                double error = c.getValor() - predecir(u, i);
                sesgoUsuario[u] += tasa * (error - lambda * sesgoUsuario[u]);
                sesgoPelicula[i] += tasa * (error - lambda * sesgoPelicula[i]);
                for (int f = 0; f < factores; f++) {
                    double pu = p[u][f];
                    double qi = q[i][f];
                    p[u][f] = pu + tasa * (error * qi - lambda * pu);
                    q[i][f] = qi + tasa * (error * pu - lambda * qi);
                }
            }
            tasa *= 0.95;   // decaimiento para estabilizar
        }
    }

    public double predecir(int usuarioId, int peliculaId) {
        if (usuarioId >= p.length || peliculaId >= q.length) {
            return media;
        }
        double s = media + sesgoUsuario[usuarioId] + sesgoPelicula[peliculaId];
        for (int f = 0; f < factores; f++) {
            s += p[usuarioId][f] * q[peliculaId][f];
        }
        return Math.max(1.0, Math.min(5.0, s));
    }

    public double rmse(List<Calificacion> datos) {
        if (datos.isEmpty()) {
            return 0.0;
        }
        double suma = 0.0;
        for (Calificacion c : datos) {
            double e = c.getValor() - predecir(c.getUsuarioId(), c.getPeliculaId());
            suma += e * e;
        }
        return Math.sqrt(suma / datos.size());
    }
}
