package pe.senati.streamrec.data;

import pe.senati.streamrec.model.Calificacion;
import pe.senati.streamrec.model.Dataset;
import pe.senati.streamrec.model.Pelicula;
import pe.senati.streamrec.model.Usuario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generador de un dataset sintético reproducible (semilla fija).
 *
 * El caso StreamFlix trabaja con datos ficticios: el informe lo declara en la
 * sección de metodología. Este generador produce usuarios con gustos marcados
 * y calificaciones con ruido, de modo que el motor tenga señal real que
 * aprender pero sin llegar a un escenario trivial.
 */
public final class GeneradorDatos {

    public static final int N_USUARIOS = 400;
    public static final int N_PELICULAS = 300;

    private static final String[] GENEROS = {
        "Acción", "Aventura", "Ciencia ficción", "Fantasía", "Terror",
        "Suspenso", "Drama", "Comedia", "Romance", "Animación",
        "Documental", "Musical", "Misterio", "Policial", "Bélico",
        "Western", "Biográfico", "Histórico", "Familiar", "Deportes",
        "Crimen", "Superhéroes", "Distopía", "Road movie"
    };

    private static final String[] DIRECTORES = {
        "A. Villalobos", "C. Mendoza", "R. Salazar", "M. Ochoa", "J. Paredes",
        "L. Fuentes", "S. Carrillo", "D. Robles", "P. Guzmán", "E. Rojas",
        "T. Herrera", "N. Campos", "F. Aguilar", "G. Zavaleta", "H. Ponce",
        "I. Medina", "K. Torres", "B. Ramírez", "V. Castro", "O. Delgado"
    };

    private static final String[] PAISES = {"Perú", "México", "Colombia", "Chile", "Argentina", "España"};
    private static final String[] DISPOSITIVOS = {"TV", "Móvil", "Laptop", "Tablet"};

    private static final String[] NOMBRES = {
        "Ana", "Luis", "María", "Jorge", "Carla", "Diego", "Lucía", "Pedro",
        "Sofía", "Miguel", "Valeria", "Andrés", "Rosa", "Javier", "Elena",
        "Ricardo", "Paula", "Fernando", "Camila", "Raúl", "Daniela", "Óscar",
        "Gabriela", "Manuel", "Patricia", "Sergio", "Mónica", "Álvaro"
    };

    private static final String[] APELLIDOS = {
        "Quispe", "Flores", "Rojas", "Huamán", "García", "Torres", "Ramírez",
        "Vargas", "Castillo", "Mendoza", "Ríos", "Chávez", "Salazar", "Paredes",
        "Espinoza", "Gamboa", "Ramos", "Cruz", "Vega", "Pérez"
    };

    private static final String[] VERBOS = {
        "descubre", "persigue", "enfrenta", "recuerda", "busca", "pierde",
        "encuentra", "desafía", "protege", "abandona"
    };

    private GeneradorDatos() {
    }

    public static Dataset generar(long semilla) {
        Random rnd = new Random(semilla);
        List<Pelicula> peliculas = new ArrayList<>();
        List<Usuario> usuarios = new ArrayList<>();
        List<Calificacion> calificaciones = new ArrayList<>();

        // ---------- catálogo ----------
        Set<String> titulosUsados = new HashSet<>();
        Map<Integer, Double> calidad = new HashMap<>();
        for (int i = 1; i <= N_PELICULAS; i++) {
            String genero = GENEROS[rnd.nextInt(GENEROS.length)];
            String director = DIRECTORES[rnd.nextInt(DIRECTORES.length)];
            int anio = 1980 + rnd.nextInt(45);
            String titulo = tituloUnico(rnd, titulosUsados);
            String sinopsis = sinopsis(rnd, genero);
            peliculas.add(new Pelicula(i, titulo, genero, director, anio, sinopsis));
            calidad.put(i, rnd.nextGaussian());
        }

        // ---------- usuarios ----------
        for (int i = 1; i <= N_USUARIOS; i++) {
            String nombre = NOMBRES[rnd.nextInt(NOMBRES.length)] + " "
                    + APELLIDOS[rnd.nextInt(APELLIDOS.length)];
            int edad = 16 + rnd.nextInt(55);
            String pais = PAISES[rnd.nextInt(PAISES.length)];
            String dispositivo = DISPOSITIVOS[rnd.nextInt(DISPOSITIVOS.length)];
            List<String> favoritos = new ArrayList<>();
            while (favoritos.size() < 4) {
                String g = GENEROS[rnd.nextInt(GENEROS.length)];
                if (!favoritos.contains(g)) {
                    favoritos.add(g);
                }
            }
            usuarios.add(new Usuario(i, nombre, edad, pais, dispositivo, favoritos));
        }

        // ---------- calificaciones ----------
        Map<String, List<Pelicula>> porGenero = new HashMap<>();
        for (Pelicula p : peliculas) {
            porGenero.computeIfAbsent(p.getGenero(), k -> new ArrayList<>()).add(p);
        }

        long marca = 1_700_000_000_000L;
        for (Usuario u : usuarios) {
            Set<Integer> vistas = new HashSet<>();
            int cuantas = 20 + rnd.nextInt(26);   // entre 20 y 45 por usuario
            while (vistas.size() < cuantas) {
                Pelicula p;
                if (rnd.nextDouble() < 0.65) {
                    String g = u.getGenerosFavoritos().get(rnd.nextInt(u.getGenerosFavoritos().size()));
                    List<Pelicula> lista = porGenero.get(g);
                    p = lista.get(rnd.nextInt(lista.size()));
                } else {
                    p = peliculas.get(rnd.nextInt(peliculas.size()));
                }
                if (!vistas.add(p.getId())) {
                    continue;
                }
                double afinidad = u.getGenerosFavoritos().contains(p.getGenero()) ? 1.0 : 0.0;
                double latente = 2.75 + 1.30 * afinidad + 0.45 * calidad.get(p.getId())
                        + rnd.nextGaussian() * 0.85;
                int valor = (int) Math.round(Math.max(1.0, Math.min(5.0, latente)));
                calificaciones.add(new Calificacion(u.getId(), p.getId(), valor, marca));
                marca += 1000L;
            }
        }

        return new Dataset(usuarios, peliculas, calificaciones);
    }

    private static String tituloUnico(Random rnd, Set<String> usados) {
        String[] articulos = {"El", "Un"};
        String[] adjetivos = {"último", "primer", "secreto", "eterno", "oscuro",
                "perdido", "nuevo", "viejo", "gran", "pequeño"};
        String[] sustantivos = {"horizonte", "silencio", "viaje", "jardín", "código",
                "abismo", "eco", "camino", "fuego", "invierno"};
        String[] complementos = {"de la ciudad", "del mar", "de cristal", "sin retorno",
                "del norte", "de nadie", "en llamas", "de acero", "del sur", "de otoño"};
        String t;
        do {
            t = articulos[rnd.nextInt(articulos.length)] + " "
                    + adjetivos[rnd.nextInt(adjetivos.length)] + " "
                    + sustantivos[rnd.nextInt(sustantivos.length)] + " "
                    + complementos[rnd.nextInt(complementos.length)];
        } while (!usados.add(t));
        return t;
    }

    private static String sinopsis(Random rnd, String genero) {
        String[] escenarios = {"una ciudad sin nombre", "un pueblo costero", "una estación abandonada",
                "el último verano", "una carretera del norte", "un laboratorio secreto"};
        String[] objetivos = {"la verdad", "una segunda oportunidad", "el regreso a casa",
                "un amor perdido", "su propia libertad", "el origen del misterio"};
        return "Una historia de " + genero.toLowerCase(Locale.ROOT) + " en "
                + escenarios[rnd.nextInt(escenarios.length)] + ", donde el protagonista "
                + VERBOS[rnd.nextInt(VERBOS.length)] + " " + objetivos[rnd.nextInt(objetivos.length)] + ".";
    }
}
