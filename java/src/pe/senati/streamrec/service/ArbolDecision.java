package pe.senati.streamrec.service;

import pe.senati.streamrec.model.Pelicula;
import pe.senati.streamrec.model.Usuario;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Árbol de decisión C4.5 simplificado (ganancia de información con entropía).
 * Estima la probabilidad de que al usuario le guste una película según el
 * contexto: afinidad de género, popularidad, década, edad y dispositivo.
 */
public class ArbolDecision {

    private static final int MAX_PROFUNDIDAD = 5;
    private static final int MIN_MUESTRAS = 20;
    private static final int MAX_UMBRALES = 10;

    public static final String[] ATRIBUTOS = {
        "afinidad de género", "popularidad", "década", "edad", "dispositivo"
    };

    private Nodo raiz;

    /** Construye el vector de atributos de un par usuario-película. */
    public static double[] atributos(Usuario u, Pelicula p, double popularidad) {
        double afinidad = u.getGenerosFavoritos().contains(p.getGenero()) ? 1.0 : 0.0;
        double decada = (p.getAnio() - 1980) / 45.0;
        double edad = Math.min(1.0, u.getEdad() / 80.0);
        double dispositivo;
        switch (u.getDispositivo()) {
            case "TV":
                dispositivo = 0.0;
                break;
            case "Móvil":
                dispositivo = 0.33;
                break;
            case "Laptop":
                dispositivo = 0.66;
                break;
            default:
                dispositivo = 1.0;
                break;
        }
        return new double[]{afinidad, popularidad, decada, edad, dispositivo};
    }

    public void entrenar(List<double[]> x, List<Integer> y) {
        raiz = construir(x, y, 0);
    }

    public double probabilidad(double[] x) {
        Nodo nodo = raiz;
        while (nodo != null && !nodo.hoja) {
            nodo = x[nodo.atributo] <= nodo.umbral ? nodo.izquierda : nodo.derecha;
        }
        return nodo == null ? 0.0 : nodo.probabilidad;
    }

    public int profundidad() {
        return profundidad(raiz);
    }

    private int profundidad(Nodo n) {
        if (n == null || n.hoja) {
            return n == null ? 0 : 1;
        }
        return 1 + Math.max(profundidad(n.izquierda), profundidad(n.derecha));
    }

    private Nodo construir(List<double[]> x, List<Integer> y, int nivel) {
        Nodo hoja = new Nodo();
        hoja.hoja = true;
        hoja.probabilidad = media(y);
        if (nivel >= MAX_PROFUNDIDAD || y.size() < MIN_MUESTRAS || impureza(y) < 1e-9) {
            return hoja;
        }

        int mejorAtributo = -1;
        double mejorUmbral = 0.0;
        double mejorGanancia = 0.0;

        for (int atributo = 0; atributo < ATRIBUTOS.length; atributo++) {
            List<Double> valores = new ArrayList<>();
            for (double[] fila : x) {
                valores.add(fila[atributo]);
            }
            double[] umbrales = umbrales(valores);
            for (double umbral : umbrales) {
                List<double[]> izqX = new ArrayList<>();
                List<Integer> izqY = new ArrayList<>();
                List<double[]> derX = new ArrayList<>();
                List<Integer> derY = new ArrayList<>();
                for (int i = 0; i < x.size(); i++) {
                    if (x.get(i)[atributo] <= umbral) {
                        izqX.add(x.get(i));
                        izqY.add(y.get(i));
                    } else {
                        derX.add(x.get(i));
                        derY.add(y.get(i));
                    }
                }
                if (izqY.isEmpty() || derY.isEmpty()) {
                    continue;
                }
                double ganancia = impureza(y)
                        - (izqY.size() * impureza(izqY) + derY.size() * impureza(derY)) / y.size();
                if (ganancia > mejorGanancia) {
                    mejorGanancia = ganancia;
                    mejorAtributo = atributo;
                    mejorUmbral = umbral;
                }
            }
        }

        if (mejorAtributo < 0) {
            return hoja;
        }

        List<double[]> izqX = new ArrayList<>();
        List<Integer> izqY = new ArrayList<>();
        List<double[]> derX = new ArrayList<>();
        List<Integer> derY = new ArrayList<>();
        for (int i = 0; i < x.size(); i++) {
            if (x.get(i)[mejorAtributo] <= mejorUmbral) {
                izqX.add(x.get(i));
                izqY.add(y.get(i));
            } else {
                derX.add(x.get(i));
                derY.add(y.get(i));
            }
        }

        Nodo nodo = new Nodo();
        nodo.hoja = false;
        nodo.atributo = mejorAtributo;
        nodo.umbral = mejorUmbral;
        nodo.izquierda = construir(izqX, izqY, nivel + 1);
        nodo.derecha = construir(derX, derY, nivel + 1);
        return nodo;
    }

    private double[] umbrales(List<Double> valores) {
        Set<Double> unicos = new HashSet<>(valores);
        List<Double> ordenados = new ArrayList<>(unicos);
        ordenados.sort(Double::compare);
        if (ordenados.size() <= 1) {
            return new double[0];
        }
        int paso = Math.max(1, ordenados.size() / MAX_UMBRALES);
        List<Double> cortes = new ArrayList<>();
        for (int i = paso; i < ordenados.size(); i += paso) {
            cortes.add((ordenados.get(i - 1) + ordenados.get(i)) / 2.0);
        }
        double[] salida = new double[cortes.size()];
        for (int i = 0; i < salida.length; i++) {
            salida[i] = cortes.get(i);
        }
        return salida;
    }

    private double media(List<Integer> y) {
        if (y.isEmpty()) {
            return 0.0;
        }
        double s = 0.0;
        for (int v : y) {
            s += v;
        }
        return s / y.size();
    }

    private double impureza(List<Integer> y) {
        double p = media(y);
        if (p <= 0.0 || p >= 1.0) {
            return 0.0;
        }
        return -p * log2(p) - (1 - p) * log2(1 - p);
    }

    private double log2(double v) {
        return Math.log(v) / Math.log(2.0);
    }

    private static class Nodo {
        boolean hoja;
        int atributo;
        double umbral;
        double probabilidad;
        Nodo izquierda;
        Nodo derecha;
    }
}
