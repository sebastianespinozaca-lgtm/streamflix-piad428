# StreamRec · motor de recomendación en Java

Implementación ejecutable del motor híbrido que describe el informe
PIAD-428: filtrado colaborativo (SVD), filtrado por contenido (TF-IDF),
árbol de decisión (C4.5 simplificado), fusión ponderada, top-k recursivo,
diversificación MMR y métricas de evaluación.

No usa librerías externas: solo la biblioteca estándar de Java.

## Cómo ejecutarlo

| Sistema | Comando |
|---|---|
| Windows | doble clic en `run.bat` o `run.bat --usuario 7` |
| Linux / macOS | `./run.sh` |
| Cualquiera con Java | `java -jar streamrec.jar --usuario 42` |

`run.bat` fija la consola en UTF-8 para que se lean bien las tildes.

Requisito: **Java 8 o superior**. El JAR incluido ya está compilado, así que
no hace falta instalar un JDK para ejecutarlo.

## Opciones

```
--usuario N   usuario del que se muestran recomendaciones (por defecto 42)
--top N       cantidad de recomendaciones (por defecto 10)
--exportar D  genera D\datos.js para la página web (carpeta web/)
--ayuda       muestra la ayuda
```

Ejemplo:

```
java -jar streamrec.jar --usuario 7 --top 5
```

Para regenerar los datos de la página web:

```
java -jar streamrec.jar --exportar ..\web
```

## Qué hace al arrancar

1. Genera un dataset sintético reproducible (semilla 42): 400 usuarios,
   300 películas y ~13 000 calificaciones.
2. Separa el 80 % para entrenamiento y el 20 % para prueba.
3. Entrena el filtrado colaborativo (SVD, 16 factores, SGD).
4. Construye el modelo de contenido (TF-IDF sobre género, director,
   quinquenio y sinopsis).
5. Entrena el árbol de decisión con la etiqueta «le gustó» (valor ≥ 4).
6. Evalúa el ranking híbrido contra un baseline de popularidad y muestra
   precisión@10, NDCG@10, cobertura y RMSE.
7. Imprime el top-10 personalizado del usuario pedido.

## Página web

La carpeta `web/` contiene la interfaz del prototipo (HTML, CSS y JavaScript,
sin dependencias). Se abre con doble clic en `web/index.html` y lee
`web/datos.js`, un archivo que genera este motor con `--exportar`: incluye el
catálogo, nueve perfiles de prueba y el top-12 de cada uno de ellos.

## Estructura

```
src/pe/senati/streamrec/
  Main.java                      menú de línea de comandos y evaluación
  data/GeneradorDatos.java       dataset sintético reproducible
  model/Pelicula.java            título del catálogo
  model/Usuario.java             suscriptor
  model/Calificacion.java        evento usuario-película (1 a 5)
  model/Dataset.java             contenedor de los tres anteriores
  service/Factorizacion.java     filtrado colaborativo (SVD + SGD)
  service/Contenido.java         filtrado por contenido (TF-IDF + coseno)
  service/ArbolDecision.java     árbol C4.5 (entropía y ganancia)
  service/RankingHibrido.java    fusión 0,45 / 0,35 / 0,20, top-k y MMR
  service/Metricas.java          P@10, NDCG@10, cobertura y RMSE
```

Las tres piezas de `RankingHibrido` son las mismas que aparecen en el anexo
A.1.2 del informe y en la diapositiva de respaldo:

- `puntaje()`: fusión ponderada de las tres señales.
- `topk()`: selección recursiva con caso base y fusión.
- `diversificar()`: MMR para evitar recomendar títulos parecidos.

## Recompilar

Con un JDK 8+ en el `PATH`:

```
compilar.bat          (Windows)
./compilar.sh         (Linux / macOS)
```

o manualmente:

```
javac -encoding UTF-8 -d out @fuentes.txt
jar cfe streamrec.jar pe.senati.streamrec.Main -C out .
```

## Sobre las cifras

Las métricas que imprime el programa son una **evaluación offline** sobre el
20 % de retención del dataset sintético. Sirven para comprobar que el
pipeline funciona y que el ranking híbrido supera al baseline de popularidad.

Las cifras del informe y de la presentación (precisión@10 de 0,081 a 0,231,
cobertura de 28,7 % a 46,3 %) provienen de la **simulación A/B de cuatro
semanas** descrita en el caso StreamFlix, que usa otro protocolo (impresiones
simuladas sobre 10 000 títulos). Por eso no coinciden número a número con
esta corrida: la dirección de la mejora sí es la misma.

## Datos

Todos los datos son ficticios y se regeneran igual en cada ejecución
(semilla fija). No se descarga ni se usa información real de usuarios.
