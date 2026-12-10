package pe.senati.streamrec.service;

import java.util.List;
import java.util.Set;

/** Metricas de evaluacion de un sistema de recomendacion. */
public final class Metricas {

    private Metricas() {
    }

    /** Precision@k: aciertos dentro de los primeros k sobre k. */
    public static double precisionEnK(List<Integer> recomendados, Set<Integer> relevantes, int k) {
        int aciertos = 0;
        int limite = Math.min(k, recomendados.size());
        for (int i = 0; i < limite; i++) {
            if (relevantes.contains(recomendados.get(i))) {
                aciertos++;
            }
        }
        return k == 0 ? 0.0 : (double) aciertos / k;
    }

    /** NDCG@k: calidad del orden, descontando por posicion. */
    public static double ndcgEnK(List<Integer> recomendados, Set<Integer> relevantes, int k) {
        double dcg = 0.0;
        int limite = Math.min(k, recomendados.size());
        for (int i = 0; i < limite; i++) {
            if (relevantes.contains(recomendados.get(i))) {
                dcg += 1.0 / (Math.log(i + 2) / Math.log(2.0));
            }
        }
        double idcg = 0.0;
        int ideales = Math.min(k, relevantes.size());
        for (int i = 0; i < ideales; i++) {
            idcg += 1.0 / (Math.log(i + 2) / Math.log(2.0));
        }
        return idcg == 0.0 ? 0.0 : dcg / idcg;
    }

    /** Cobertura del catalogo: fraccion de titulos distintos recomendados. */
    public static double cobertura(Set<Integer> recomendados, int catalogo) {
        return catalogo == 0 ? 0.0 : (double) recomendados.size() / catalogo;
    }

    public static double rmse(double sumaErroresCuadrados, int n) {
        return n == 0 ? 0.0 : Math.sqrt(sumaErroresCuadrados / n);
    }
}
