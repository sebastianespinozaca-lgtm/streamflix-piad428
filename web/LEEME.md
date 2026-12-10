# StreamFlix · página web del prototipo

Sitio estático (HTML, CSS y JavaScript) que muestra el catálogo de StreamFlix y
las recomendaciones calculadas por el motor Java de la carpeta `java/`.

## Cómo abrirla

- Doble clic en `iniciar.bat`, o
- doble clic en `index.html`.

No necesita internet, servidor ni instalación: todo funciona en el navegador.

## Qué incluye

| Sección | Contenido |
|---|---|
| Inicio | Portada con el título destacado, fila «Recomendados para ti», Top 10 y filas por género |
| Películas | Catálogo completo con buscador y filtros por género |
| Mi lista | Títulos guardados en el navegador (localStorage) |
| El motor | Métricas del ranking híbrido, pesos de la fusión y perfil activo |

Cada uno de los 300 títulos tiene su propia portada ilustrada en `img/`
(generadas sin internet ni material con derechos).

Al hacer clic en una tarjeta se abre la ficha con la sinopsis, la afinidad
estimada y el detalle de por qué se recomienda. El botón «Reproducir» abre un
tráiler conceptual de 20 segundos: anima el arte del título y tiene controles
de pausa y avance. El prototipo no incluye video licenciado.

## De dónde salen los datos

`datos.js` lo genera el motor Java:

```
java\run.bat --exportar "..\web"
```

Ese archivo contiene el catálogo, los perfiles de prueba y el top-12 de cada
perfil, calculado con el ranking híbrido (45 % colaborativo, 35 % contenido,
20 % árbol de decisión). Si se vuelve a ejecutar el motor, la página se
actualiza sola al recargar.

## Perfiles de prueba

El selector de la cabecera cambia entre nueve suscriptores sintéticos. Cada uno
tiene gustos, edad, país y dispositivo distintos, así que las recomendaciones
cambian.

## Nota

Es un prototipo académico. Las películas, los usuarios y las calificaciones son
datos sintéticos generados con semilla fija.
