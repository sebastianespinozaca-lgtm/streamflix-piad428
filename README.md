# StreamFlix · PIAD-428

Prototipo de plataforma de streaming con un **recomendador híbrido escrito en Java** y una **página web** que consume sus resultados. Trabajo final del curso *Inteligencia Artificial con Machine Learning en Java* del SENATI.

![Inicio de StreamFlix](docs/capturas/inicio.png)

## El proyecto

StreamFlix no ordena el catálogo por popularidad. Cada fila de la página sale de un ranking que combina tres modelos y una etapa de diversidad:

| Señal | Modelo | Peso |
|---|---|---|
| Usuarios parecidos | Factorización matricial (SVD) sobre la matriz de calificaciones | 45 % |
| Parecido con lo ya visto | TF-IDF + similitud de coseno sobre género, sinopsis, etiquetas y reparto | 35 % |
| Contexto del perfil | Árbol de decisión C4.5 (edad, país, dispositivo, género favorito) | 20 % |
| Diversidad | Reordenamiento MMR para no repetir títulos parecidos | — |

El motor se entrena con un catálogo sintético de **300 películas**, **400 usuarios** y **20 000 calificaciones** generadas con semilla fija. Todo el código está en `java/`, sin librerías externas.

## La página web

![Ficha de una película](docs/capturas/ficha.png)

- **Inicio**: portada con la recomendación principal, fila «Recomendados para ti», Top 10 y filas por género.
- **Películas**: catálogo completo con buscador y filtros.
- **Mi lista**: títulos guardados en el navegador.
- **El motor**: métricas del ranking, pesos de la fusión y explicación del proceso.
- **Nueve perfiles de prueba**: al cambiar de perfil se recalculan la portada y todas las filas.
- **300 portadas ilustradas** generadas por código, sin internet ni material con derechos.
- **Reproducir**: tráiler conceptual de 20 segundos que anima el arte del título, con pausa y avance. No hay video licenciado: el catálogo es sintético.

![Tráiler conceptual](docs/capturas/reproductor.png)

Se abre con doble clic en `web/index.html`; no necesita servidor, instalación ni conexión.

![Vista del motor](docs/capturas/motor.png)

Los datos de la página los exporta el propio motor:

```bash
java -jar java/streamrec.jar --exportar web
```

Eso reescribe `web/datos.js` con el catálogo, los perfiles y el top-12 de cada perfil.

## El motor en Java

```bash
cd java
java -jar streamrec.jar --usuario 7 --top 10
java -jar streamrec.jar --evaluar
java -jar streamrec.jar --exportar ..\web
```

Resultados de la evaluación offline sobre el 20 % de retención:

| Métrica | Popularidad | Híbrido |
|---|---|---|
| Precisión@10 | 0,019 | **0,097** |
| NDCG@10 | 0,045 | **0,211** |
| Cobertura del catálogo | 6,0 % | **77,3 %** |
| RMSE | — | **1,033** |

> El informe presenta además la simulación A/B de cuatro semanas del caso (0,081 → 0,231). Son escenarios distintos: la evaluación offline verifica el pipeline; la simulación A/B mide el efecto en producción.

## Estructura

```
web/                  Página estática (HTML, CSS, JS) + 300 portadas
java/                 Motor Java: SVD, TF-IDF, C4.5 y MMR
docs/                 Informe, presentación y capturas
tools/                Generador de portadas
```

## Equipo

- Sebastián Espinoza
- Sebastián Ríos
- Angelo Rojas
- Gabriel Gamboa
- Jeremy Ramírez

4.º semestre · Ingeniería de Software con Inteligencia Artificial · SENATI CFP Lima Independencia

## Documentos

- `docs/informe.pdf` — informe individual del proyecto (25 páginas).
- `docs/presentacion.pdf` — presentación de la expo (18 diapositivas).
- Las versiones editables `.docx` y `.pptx` están en la misma carpeta.

---

Proyecto académico. Películas, usuarios y calificaciones son datos sintéticos.
