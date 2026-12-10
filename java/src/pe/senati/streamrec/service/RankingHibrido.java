package pe.senati.streamrec.service;

import pe.senati.streamrec.model.Pelicula;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Nucleo del recomendador: combina las tres senales, selecciona el top-k de
 * forma recursiva (divide y venceras) y diversifica con MMR.
 *
 * Los tres metodos de esta clase son exactamente los que aparecen en el
 * fragmento del anexo A.1.2 del informe y en la diapositiva de respaldo.
 */
public class RankingHibrido {

    /** Pesos de la fusion, ajustados por validacion cruzada. */
    public static final double W_FC = 0.45;      // filtrado colaborativo
    public static final double W_CB = 0.35;      // basado en contenido
    public static final double W_ARBOL = 0.20;   // arbol de decision
    public static final double CASTIGO_REPETIDO = 0.10;

    private final Contenido contenido;

    public RankingHibrido(Contenido contenido) {
        this.contenido = contenido;
    }

    /**
     * Fusion ponderada de las tres senales. Recibe valores ya normalizados
     * entre 0 y 1 y resta un castigo si el usuario ya vio el titulo.
     */
    public double puntaje(double fc, double cb, double arbol, boolean repetido) {
        double s = W_FC * normalizar(fc)
                 + W_CB * normalizar(cb)
                 + W_ARBOL * normalizar(arbol);
        return repetido ? s - CASTIGO_REPETIDO : s;
    }

    private static double normalizar(double v) {
        if (v < 0.0) {
            return 0.0;
        }
        return Math.min(v, 1.0);
    }

    /**
     * Selecciona los k mejores por puntaje. Caso base: si la lista cabe en k,
     * se ordena y se devuelve. Caso recursivo: se parte en dos mitades, se
     * resuelve cada una y se fusionan los resultados.
     */
    public List<Pelicula> topk(List<Pelicula> lista, int k) {
        if (lista.size() <= k) {
            return ordenarDescendente(lista);
        }
        int medio = lista.size() / 2;
        List<Pelicula> izquierda = topk(new ArrayList<>(lista.subList(0, medio)), k);
        List<Pelicula> derecha = topk(new ArrayList<>(lista.subList(medio, lista.size())), k);
        return fusionar(izquierda, derecha, k);
    }

    private List<Pelicula> ordenarDescendente(List<Pelicula> lista) {
        List<Pelicula> copia = new ArrayList<>(lista);
        copia.sort(Comparator.comparingDouble(Pelicula::getPuntaje).reversed());
        return copia;
    }

    private List<Pelicula> fusionar(List<Pelicula> a, List<Pelicula> b, int k) {
        List<Pelicula> salida = new ArrayList<>(Math.min(k, a.size() + b.size()));
        int i = 0;
        int j = 0;
        while (salida.size() < k && (i < a.size() || j < b.size())) {
            if (i >= a.size()) {
                salida.add(b.get(j++));
            } else if (j >= b.size()) {
                salida.add(a.get(i++));
            } else if (a.get(i).getPuntaje() >= b.get(j).getPuntaje()) {
                salida.add(a.get(i++));
            } else {
                salida.add(b.get(j++));
            }
        }
        return salida;
    }

    /**
     * Diversificacion por maxima relevancia marginal (MMR): elige el titulo
     * que maximiza relevancia menos redundancia con lo ya recomendado.
     */
    public List<Pelicula> diversificar(List<Pelicula> candidatos, int n, double lambda) {
        List<Pelicula> salida = new ArrayList<>(n);
        List<Pelicula> resto = new ArrayList<>(candidatos);
        while (salida.size() < n && !resto.isEmpty()) {
            Pelicula elegido = null;
            double mejor = Double.NEGATIVE_INFINITY;
            for (Pelicula p : resto) {
                double valor = lambda * p.getPuntaje()
                        - (1 - lambda) * redundancia(p, salida);
                if (valor > mejor) {
                    mejor = valor;
                    elegido = p;
                }
            }
            salida.add(elegido);
            resto.remove(elegido);
        }
        // El conjunto se elige con MMR; el orden de presentacion se deja por
        // relevancia para que la lista sea legible.
        salida.sort(Comparator.comparingDouble(Pelicula::getPuntaje).reversed());
        return salida;
    }

    /** Redundancia = maxima similitud de contenido con lo ya elegido. */
    private double redundancia(Pelicula p, List<Pelicula> salida) {
        double max = 0.0;
        for (Pelicula s : salida) {
            max = Math.max(max, contenido.similitud(p.getId(), s.getId()));
        }
        return max;
    }
}
