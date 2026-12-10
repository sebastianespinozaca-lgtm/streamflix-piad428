package pe.senati.streamrec;

import pe.senati.streamrec.data.GeneradorDatos;
import pe.senati.streamrec.model.Calificacion;
import pe.senati.streamrec.model.Dataset;
import pe.senati.streamrec.model.Pelicula;
import pe.senati.streamrec.model.Usuario;
import pe.senati.streamrec.service.ArbolDecision;
import pe.senati.streamrec.service.Contenido;
import pe.senati.streamrec.service.Factorizacion;
import pe.senati.streamrec.service.Metricas;
import pe.senati.streamrec.service.RankingHibrido;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * StreamRec · motor de recomendacion para StreamFlix.
 *
 * Uso:
 *   java -cp out pe.senati.streamrec.Main
 *   java -cp out pe.senati.streamrec.Main --usuario 42 --top 10
 */
public final class Main {

    private static final Locale ES = Locale.forLanguageTag("es-PE");
    private static final int K = 10;

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        int usuarioDemo = 42;
        int top = 10;
        String rutaExportar = null;
        for (int i = 0; i < args.length; i++) {
            if ("--usuario".equals(args[i]) && i + 1 < args.length) {
                usuarioDemo = Integer.parseInt(args[i + 1]);
            } else if ("--top".equals(args[i]) && i + 1 < args.length) {
                top = Integer.parseInt(args[i + 1]);
            } else if ("--exportar".equals(args[i]) && i + 1 < args.length) {
                rutaExportar = args[i + 1];
            } else if ("--ayuda".equals(args[i]) || "-h".equals(args[i]) || "--help".equals(args[i])) {
                ayuda();
                return;
            }
        }

        linea();
        System.out.println("  StreamRec · motor de recomendacion para StreamFlix");
        System.out.println("  SENATI · PIAD-428 · Inteligencia Artificial con ML en Java");
        linea();

        // ---------------- 1. datos ----------------
        System.out.print("[1/5] Generando dataset sintetico (semilla 42)... ");
        Dataset ds = GeneradorDatos.generar(42L);
        System.out.printf(ES, "OK  %d usuarios, %d peliculas, %d calificaciones%n",
                ds.getUsuarios().size(), ds.getPeliculas().size(), ds.getCalificaciones().size());

        // ---------------- 2. particion 80/20 ----------------
        List<Calificacion> entrenamiento = new ArrayList<>();
        List<Calificacion> prueba = new ArrayList<>();
        Map<Integer, Integer> contador = new HashMap<>();
        for (Calificacion c : ds.getCalificaciones()) {
            int n = contador.merge(c.getUsuarioId(), 1, Integer::sum);
            if (n % 5 == 0) {
                prueba.add(c);
            } else {
                entrenamiento.add(c);
            }
        }
        System.out.printf(ES, "      Entrenamiento: %d   Prueba: %d%n",
                entrenamiento.size(), prueba.size());

        // ---------------- 3. colaborativo ----------------
        System.out.print("[2/5] Entrenando filtrado colaborativo (SVD, 16 factores)... ");
        Factorizacion factorizacion = new Factorizacion(16, 30, 0.01, 0.05);
        factorizacion.entrenar(entrenamiento, ds.getUsuarios().size(), ds.getPeliculas().size());
        double rmseTrain = factorizacion.rmse(entrenamiento);
        double rmseTest = factorizacion.rmse(prueba);
        System.out.printf(ES, "OK  RMSE train %.3f | test %.3f%n", rmseTrain, rmseTest);

        // ---------------- 4. contenido ----------------
        System.out.print("[3/5] Construyendo modelo de contenido (TF-IDF)... ");
        Contenido contenido = new Contenido();
        contenido.ajustar(ds.getPeliculas());
        System.out.printf(ES, "OK  %d terminos%n", contenido.getDimension());

        // ---------------- 5. popularidad y arbol ----------------
        Map<Integer, Integer> popularidad = new HashMap<>();
        for (Calificacion c : entrenamiento) {
            popularidad.merge(c.getPeliculaId(), 1, Integer::sum);
        }
        int maxPop = 1;
        for (int v : popularidad.values()) {
            maxPop = Math.max(maxPop, v);
        }

        System.out.print("[4/5] Entrenando arbol de decision (C4.5)... ");
        Map<Integer, List<Calificacion>> trainPorUsuario = new LinkedHashMap<>();
        for (Calificacion c : entrenamiento) {
            trainPorUsuario.computeIfAbsent(c.getUsuarioId(), k -> new ArrayList<>()).add(c);
        }
        List<double[]> x = new ArrayList<>();
        List<Integer> y = new ArrayList<>();
        for (Calificacion c : entrenamiento) {
            Usuario u = ds.usuario(c.getUsuarioId());
            Pelicula p = ds.pelicula(c.getPeliculaId());
            double pop = popularidad.getOrDefault(p.getId(), 0) / (double) maxPop;
            x.add(ArbolDecision.atributos(u, p, pop));
            y.add(c.getValor() >= 4 ? 1 : 0);
        }
        ArbolDecision arbol = new ArbolDecision();
        arbol.entrenar(x, y);
        System.out.printf(ES, "OK  profundidad %d, %d ejemplos%n", arbol.profundidad(), y.size());

        RankingHibrido ranking = new RankingHibrido(contenido);

        // ---------------- 6. evaluacion ----------------
        System.out.print("[5/5] Evaluando en el 20 % de retencion... ");
        Map<Integer, Set<Integer>> relevantesPorUsuario = new HashMap<>();
        Map<Integer, Set<Integer>> vistasPorUsuario = new HashMap<>();
        for (Calificacion c : entrenamiento) {
            vistasPorUsuario.computeIfAbsent(c.getUsuarioId(), k -> new HashSet<>())
                    .add(c.getPeliculaId());
        }
        for (Calificacion c : prueba) {
            if (c.getValor() >= 4) {
                relevantesPorUsuario.computeIfAbsent(c.getUsuarioId(), k -> new HashSet<>())
                        .add(c.getPeliculaId());
            }
        }

        double sumaP = 0.0;
        double sumaNdcg = 0.0;
        double sumaPBase = 0.0;
        double sumaNdcgBase = 0.0;
        int evaluados = 0;
        Set<Integer> cubiertos = new HashSet<>();
        Set<Integer> cubiertosBase = new HashSet<>();

        List<Pelicula> catalogo = ds.getPeliculas();
        for (Usuario u : ds.getUsuarios()) {
            Set<Integer> relevantes = relevantesPorUsuario.get(u.getId());
            if (relevantes == null || relevantes.isEmpty()) {
                continue;
            }
            Set<Integer> vistas = vistasPorUsuario.getOrDefault(u.getId(), new HashSet<>());
            List<Calificacion> propias = trainPorUsuario.getOrDefault(u.getId(), new ArrayList<>());

            List<Pelicula> hibrido = recomendar(u, propias, catalogo, vistas, factorizacion,
                    contenido, arbol, ranking, popularidad, maxPop, K);
            List<Integer> idsHibrido = new ArrayList<>();
            for (Pelicula p : hibrido) {
                idsHibrido.add(p.getId());
                cubiertos.add(p.getId());
            }

            List<Pelicula> base = masPopulares(catalogo, vistas, popularidad, K);
            List<Integer> idsBase = new ArrayList<>();
            for (Pelicula p : base) {
                idsBase.add(p.getId());
                cubiertosBase.add(p.getId());
            }

            sumaP += Metricas.precisionEnK(idsHibrido, relevantes, K);
            sumaNdcg += Metricas.ndcgEnK(idsHibrido, relevantes, K);
            sumaPBase += Metricas.precisionEnK(idsBase, relevantes, K);
            sumaNdcgBase += Metricas.ndcgEnK(idsBase, relevantes, K);
            evaluados++;
        }
        System.out.printf(ES, "OK  %d usuarios evaluados%n", evaluados);

        double p = sumaP / evaluados;
        double ndcg = sumaNdcg / evaluados;
        double pBase = sumaPBase / evaluados;
        double ndcgBase = sumaNdcgBase / evaluados;
        double cobertura = Metricas.cobertura(cubiertos, catalogo.size());
        double coberturaBase = Metricas.cobertura(cubiertosBase, catalogo.size());

        System.out.println();
        linea();
        System.out.println("  METRICAS (top-" + K + ", 20 % de retencion)");
        linea();
        System.out.printf(ES, "  %-22s %-16s %-16s %s%n", "", "POPULARIDAD", "HIBRIDO", "MEJORA");
        System.out.printf(ES, "  %-22s %-16s %-16s %s%n",
                "Precision@10", num(pBase), num(p), cambio(pBase, p));
        System.out.printf(ES, "  %-22s %-16s %-16s %s%n",
                "NDCG@10", num(ndcgBase), num(ndcg), cambio(ndcgBase, ndcg));
        System.out.printf(ES, "  %-22s %-16s %-16s %s%n",
                "Cobertura catalogo", num(coberturaBase), num(cobertura), cambio(coberturaBase, cobertura));
        System.out.printf(ES, "  %-22s %s%n", "RMSE (test)", num(rmseTest));
        System.out.println();
        System.out.println("  Pesos de la fusion: "
                + num(RankingHibrido.W_FC) + " colaborativo + "
                + num(RankingHibrido.W_CB) + " contenido + "
                + num(RankingHibrido.W_ARBOL) + " arbol");

        // ---------------- 7. exportacion para la pagina web ----------------
        if (rutaExportar != null) {
            exportarWeb(rutaExportar, ds, factorizacion, contenido, arbol, ranking, popularidad,
                    maxPop, trainPorUsuario, vistasPorUsuario, p, ndcg, cobertura, rmseTest,
                    pBase, ndcgBase, coberturaBase);
            System.out.println();
            System.out.println("  Exportado para la web: " + rutaExportar + "\\datos.js");
            linea();
            return;
        }

        // ---------------- 8. demo ----------------
        Usuario u = ds.usuario(usuarioDemo);
        if (u == null) {
            u = ds.getUsuarios().get(0);
        }
        Set<Integer> vistas = vistasPorUsuario.getOrDefault(u.getId(), new HashSet<>());
        List<Calificacion> propias = trainPorUsuario.getOrDefault(u.getId(), new ArrayList<>());
        List<Pelicula> recomendadas = recomendar(u, propias, catalogo, vistas, factorizacion,
                contenido, arbol, ranking, popularidad, maxPop, top);

        System.out.println();
        linea();
        System.out.println("  RECOMENDACIONES PARA " + u.toString().toUpperCase(ES));
        System.out.println("  Generos favoritos: " + String.join(", ", u.getGenerosFavoritos()));
        linea();
        System.out.printf(ES, "  %-3s %-44s %-20s %-6s %s%n",
                "#", "TITULO", "GENERO", "ANIO", "PUNTAJE");
        int pos = 1;
        for (Pelicula r : recomendadas) {
            System.out.printf(ES, "  %-3d %-44s %-20s %-6d %.3f%n",
                    pos++, recortar(r.getTitulo(), 44), r.getGenero(), r.getAnio(), r.getPuntaje());
        }
        System.out.println();
        System.out.println("  Explicacion: 45 % afinidad con usuarios parecidos, 35 % parecido con");
        System.out.println("  lo que ya viste y 20 % contexto; luego se aplica diversidad MMR.");
        System.out.println();
        System.out.println("  Nota: el informe reporta la simulacion A/B del caso (P@10 0,081 -> 0,231).");
        System.out.println("  Esta corrida es una evaluacion offline sobre el 20 % de retencion:");
        System.out.println("  sirve para verificar el pipeline, no para replicar esas cifras.");
        linea();
    }

    // ------------------------------------------------------------------ apoyo

    private static void exportarWeb(String carpeta, Dataset ds, Factorizacion f, Contenido c,
                                    ArbolDecision a, RankingHibrido r,
                                    Map<Integer, Integer> popularidad, int maxPop,
                                    Map<Integer, List<Calificacion>> trainPorUsuario,
                                    Map<Integer, Set<Integer>> vistasPorUsuario,
                                    double precision, double ndcg, double cobertura, double rmse,
                                    double precisionBase, double ndcgBase, double coberturaBase)
            throws IOException {
        Map<Integer, Double> sumaNotas = new HashMap<>();
        Map<Integer, Integer> cuentaNotas = new HashMap<>();
        for (Calificacion cal : ds.getCalificaciones()) {
            sumaNotas.merge(cal.getPeliculaId(), (double) cal.getValor(), Double::sum);
            cuentaNotas.merge(cal.getPeliculaId(), 1, Integer::sum);
        }

        int[] idsDemo = {7, 42, 100, 150, 200, 250, 300, 350, 400};
        List<Usuario> demo = new ArrayList<>();
        for (int id : idsDemo) {
            Usuario u = ds.usuario(id);
            if (u != null) {
                demo.add(u);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("// Generado por pe.senati.streamrec.Main --exportar\n");
        sb.append("window.STREAMREC = {\n");
        sb.append("  generado: \"").append(LocalDate.now()).append("\",\n");
        sb.append("  metricas: {")
          .append(" precision: ").append(dec(precision))
          .append(", base: ").append(dec(precisionBase))
          .append(", ndcg: ").append(dec(ndcg))
          .append(", ndcgBase: ").append(dec(ndcgBase))
          .append(", cobertura: ").append(dec(cobertura))
          .append(", coberturaBase: ").append(dec(coberturaBase))
          .append(", rmse: ").append(dec(rmse))
          .append(" },\n");

        sb.append("  catalogo: [\n");
        List<Pelicula> peliculas = ds.getPeliculas();
        for (int i = 0; i < peliculas.size(); i++) {
            Pelicula pel = peliculas.get(i);
            int n = cuentaNotas.getOrDefault(pel.getId(), 0);
            double prom = n == 0 ? 0.0 : sumaNotas.get(pel.getId()) / n;
            sb.append("    {id:").append(pel.getId())
              .append(",titulo:\"").append(esc(pel.getTitulo())).append("\"")
              .append(",genero:\"").append(esc(pel.getGenero())).append("\"")
              .append(",director:\"").append(esc(pel.getDirector())).append("\"")
              .append(",anio:").append(pel.getAnio())
              .append(",sinopsis:\"").append(esc(pel.getSinopsis())).append("\"")
              .append(",pop:").append(popularidad.getOrDefault(pel.getId(), 0))
              .append(",nota:").append(dec(prom))
              .append("}");
            if (i < peliculas.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  usuarios: [\n");
        for (int i = 0; i < demo.size(); i++) {
            Usuario u = demo.get(i);
            sb.append("    {id:").append(u.getId())
              .append(",nombre:\"").append(esc(u.getNombre())).append("\"")
              .append(",edad:").append(u.getEdad())
              .append(",pais:\"").append(esc(u.getPais())).append("\"")
              .append(",dispositivo:\"").append(esc(u.getDispositivo())).append("\"")
              .append(",vistos:").append(vistasPorUsuario.getOrDefault(u.getId(), new HashSet<>()).size())
              .append(",generos:[");
            List<String> generos = u.getGenerosFavoritos();
            for (int j = 0; j < generos.size(); j++) {
                sb.append("\"").append(esc(generos.get(j))).append("\"");
                if (j < generos.size() - 1) {
                    sb.append(",");
                }
            }
            sb.append("]}");
            if (i < demo.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  recomendaciones: {\n");
        for (int k = 0; k < demo.size(); k++) {
            Usuario u = demo.get(k);
            Set<Integer> vistas = vistasPorUsuario.getOrDefault(u.getId(), new HashSet<>());
            List<Calificacion> propias = trainPorUsuario.getOrDefault(u.getId(), new ArrayList<>());
            List<Pelicula> rec = recomendar(u, propias, peliculas, vistas, f, c, a, r,
                    popularidad, maxPop, 12);
            sb.append("    \"").append(u.getId()).append("\": [");
            for (int j = 0; j < rec.size(); j++) {
                Pelicula pel = rec.get(j);
                sb.append("{id:").append(pel.getId())
                  .append(",puntaje:").append(dec(pel.getPuntaje())).append("}");
                if (j < rec.size() - 1) {
                    sb.append(",");
                }
            }
            sb.append("]");
            if (k < demo.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  }\n};\n");

        Files.createDirectories(Paths.get(carpeta));
        Files.write(Paths.get(carpeta, "datos.js"), sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String dec(double v) {
        return String.format(Locale.US, "%.3f", v);
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", " ").replace("\r", " ");
    }


    private static List<Pelicula> recomendar(Usuario u, List<Calificacion> propias,
                                             List<Pelicula> catalogo, Set<Integer> vistas,
                                             Factorizacion f, Contenido c, ArbolDecision a,
                                             RankingHibrido r, Map<Integer, Integer> popularidad,
                                             int maxPop, int top) {
        double[] perfil = c.perfil(propias);
        List<Pelicula> candidatos = new ArrayList<>();
        for (Pelicula p : catalogo) {
            if (!vistas.contains(p.getId())) {
                candidatos.add(p);
            }
        }

        // Las tres senales viven en escalas distintas: se normalizan al rango
        // 0..1 sobre el propio conjunto de candidatos antes de fusionarlas.
        int n = candidatos.size();
        double[] fc = new double[n];
        double[] cb = new double[n];
        double[] ar = new double[n];
        for (int i = 0; i < n; i++) {
            Pelicula p = candidatos.get(i);
            fc[i] = (f.predecir(u.getId(), p.getId()) - 1.0) / 4.0;
            cb[i] = c.puntaje(perfil, p.getId());
            ar[i] = a.probabilidad(ArbolDecision.atributos(
                    u, p, popularidad.getOrDefault(p.getId(), 0) / (double) maxPop));
        }
        double[] fcN = minMax(fc);
        double[] cbN = minMax(cb);
        double[] arN = minMax(ar);
        for (int i = 0; i < n; i++) {
            candidatos.get(i).setPuntaje(r.puntaje(fcN[i], cbN[i], arN[i], false));
        }

        List<Pelicula> preseleccion = r.topk(candidatos, Math.max(top * 6, top));
        return r.diversificar(preseleccion, top, 0.85);
    }

    private static double[] minMax(double[] valores) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double v : valores) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        double rango = max - min;
        double[] salida = new double[valores.length];
        if (rango <= 0) {
            return salida;
        }
        for (int i = 0; i < valores.length; i++) {
            salida[i] = (valores[i] - min) / rango;
        }
        return salida;
    }

    private static List<Pelicula> masPopulares(List<Pelicula> catalogo, Set<Integer> vistas,
                                               Map<Integer, Integer> popularidad, int k) {
        List<Pelicula> lista = new ArrayList<>();
        for (Pelicula p : catalogo) {
            if (!vistas.contains(p.getId())) {
                lista.add(p);
            }
        }
        lista.sort(Comparator.comparingInt(
                (Pelicula p) -> popularidad.getOrDefault(p.getId(), 0)).reversed());
        return lista.subList(0, Math.min(k, lista.size()));
    }

    private static String num(double v) {
        return String.format(ES, "%.3f", v);
    }

    private static String cambio(double base, double nuevo) {
        if (base <= 0) {
            return "n/d";
        }
        return String.format(ES, "%+.1f %%", (nuevo - base) / base * 100.0);
    }

    private static String recortar(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + ".";
    }

    private static void linea() {
        System.out.println("==================================================================");
    }

    private static void ayuda() {
        System.out.println("StreamRec · motor de recomendacion para StreamFlix");
        System.out.println();
        System.out.println("  --usuario N   usuario del que se muestran recomendaciones (por defecto 42)");
        System.out.println("  --top N       cantidad de recomendaciones (por defecto 10)");
        System.out.println("  --exportar D  genera D\\datos.js para la pagina web");
        System.out.println("  --ayuda       muestra esta ayuda");
    }
}
