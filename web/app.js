/* StreamFlix · interfaz del prototipo
   Los datos vienen de datos.js, exportado por el motor Java (--exportar). */

const DATOS = window.STREAMREC;
const APP = document.getElementById("app");
const MODAL = document.getElementById("modal");
const CAJA = document.getElementById("modal-caja");
const SELECT = document.getElementById("perfil");
const BUSCADOR = document.getElementById("buscador");
const AVATAR = document.getElementById("avatar");

const PALETAS = [
  ["#1f3b8a", "#0a1330"],
  ["#7a1e2c", "#1a070c"],
  ["#14504a", "#061a18"],
  ["#5b2a86", "#150a24"],
  ["#8a4b12", "#1c0f05"],
  ["#1a4f7a", "#06121c"],
  ["#6b1f5c", "#1a0716"],
  ["#4a5316", "#121405"],
  ["#2f2f6b", "#0b0b1e"],
  ["#7a3b1e", "#1b0d07"],
  ["#1b6b5a", "#061a16"],
  ["#562036", "#140811"]
];

const PALETAS_GENERO = {
  "Acción": ["#7a1e2c", "#1a070c"],
  "Aventura": ["#8a4b12", "#1c0f05"],
  "Ciencia ficción": ["#1f3b8a", "#0a1330"],
  "Fantasía": ["#5b2a86", "#150a24"],
  "Terror": ["#4a1010", "#0a0404"],
  "Suspenso": ["#1a4f7a", "#06121c"],
  "Drama": ["#14504a", "#061a18"],
  "Comedia": ["#8a5a12", "#1c1205"],
  "Romance": ["#6b1f5c", "#1a0716"],
  "Animación": ["#3a2a86", "#0d0a20"],
  "Documental": ["#2f5a2a", "#0a1508"],
  "Musical": ["#7a1f6b", "#1c0718"],
  "Misterio": ["#2f2f6b", "#0b0b1e"],
  "Policial": ["#1b2f5a", "#070d16"],
  "Bélico": ["#4a5316", "#121405"],
  "Western": ["#7a3b1e", "#1b0d07"],
  "Biográfico": ["#5a3b1e", "#160d05"],
  "Histórico": ["#4a3a1e", "#120d05"],
  "Familiar": ["#1b6b5a", "#061a16"],
  "Deportes": ["#1a6b7a", "#06181c"],
  "Crimen": ["#5a1a1a", "#160505"],
  "Superhéroes": ["#1f3b8a", "#0a1330"],
  "Distopía": ["#2a3a2a", "#0a120a"],
  "Road movie": ["#8a4b12", "#1c0f05"]
};

const porId = new Map(DATOS.catalogo.map(p => [p.id, p]));
const USUARIOS = DATOS.usuarios;

const estado = {
  vista: "inicio",
  usuario: (USUARIOS.find(u => u.id === 42) || USUARIOS[0]).id,
  genero: "Todos",
  busqueda: ""
};

/* ------------------------------------------------------------------ apoyo */

function paleta(genero) {
  if (PALETAS_GENERO[genero]) return PALETAS_GENERO[genero];
  let h = 0;
  for (const ch of genero) h = (h * 31 + ch.charCodeAt(0)) % 997;
  return PALETAS[h % PALETAS.length];
}

function esc(t) {
  return String(t)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function sinTildes(t) {
  return String(t).toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}

function pct(v) {
  return (v * 100).toFixed(1).replace(".", ",") + " %";
}

function num(v) {
  return v.toFixed(3).replace(".", ",");
}

function usuario() {
  return USUARIOS.find(u => u.id === Number(estado.usuario)) || USUARIOS[0];
}

function recsDe(id) {
  const lista = DATOS.recomendaciones[String(id)] || [];
  return lista
    .map(r => {
      const pel = porId.get(r.id);
      return pel ? Object.assign({}, pel, { puntaje: r.puntaje }) : null;
    })
    .filter(Boolean);
}

function miLista() {
  try {
    return JSON.parse(localStorage.getItem("streamflix-lista") || "[]");
  } catch (e) {
    return [];
  }
}

function guardarLista(lista) {
  try {
    localStorage.setItem("streamflix-lista", JSON.stringify(lista));
  } catch (e) {
    /* modo privado: la lista vive solo en memoria */
  }
}

function enLista(id) {
  return miLista().indexOf(id) !== -1;
}

function alternarLista(id) {
  const lista = miLista();
  const i = lista.indexOf(id);
  if (i === -1) lista.push(id); else lista.splice(i, 1);
  guardarLista(lista);
  return enLista(id);
}

/* ------------------------------------------------------------------ tarjetas */

function arte(p, opciones) {
  const op = opciones || {};
  const [c1, c2] = paleta(p.genero);
  const afinidad = op.puntaje != null
    ? `<span class="puntaje-mini">${Math.round(op.puntaje * 100)} %</span>` : "";
  return `
    <div class="arte" style="--c1:${c1};--c2:${c2}">
      <img class="arte-img" src="img/p${p.id}.jpg" alt="" loading="lazy" decoding="async"
           onerror="this.remove()">
      <span class="arte-genero">${esc(p.genero)}</span>
      ${afinidad}
      <h3 class="arte-titulo">${esc(p.titulo)}</h3>
      <div class="arte-jugar">
        <button type="button" aria-label="Ver ${esc(p.titulo)}">
          <svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
        </button>
      </div>
    </div>`;
}

function tarjeta(p, opciones) {
  const op = opciones || {};
  return `
    <article class="tarjeta" data-ver="${p.id}" tabindex="0" role="button"
             aria-label="Ver ${esc(p.titulo)}">
      ${arte(p, op)}
    </article>`;
}

function tarjetaTop(p, numero) {
  return `
    <article class="tarjeta" data-ver="${p.id}" tabindex="0" role="button"
             aria-label="Ver ${esc(p.titulo)}">
      <span class="numero">${numero}</span>
      ${arte(p, { puntaje: p.puntaje })}
    </article>`;
}

function pilaPortadas(recs) {
  const tres = recs.slice(0, 3);
  if (!tres.length) return "";
  const capas = tres.map((p, i) => {
    const [c1, c2] = paleta(p.genero);
    const clase = ["frente", "medio", "atras"][i];
    const interior = i === 0
      ? `<div class="pila-texto">
           <em>Streamflix original</em>
           <strong>${esc(p.titulo)}</strong>
           <i>${esc(p.genero)} · ${p.anio}</i>
         </div>`
      : "";
    return `<div class="pila-card ${clase}" style="--c1:${c1};--c2:${c2}">
      <img src="img/p${p.id}.jpg" alt="" onerror="this.remove()">${interior}</div>`;
  }).join("");
  return `<div class="hero-pila">${capas}</div>`;
}

/* ------------------------------------------------------------------ vistas */

function vistaInicio() {
  const u = usuario();
  const recs = recsDe(u.id);
  const destacada = recs[0] || DATOS.catalogo[0];
  const [c1, c2] = paleta(destacada.genero);

  const filas = generosPopulares().map(g => {
    const lista = DATOS.catalogo
      .filter(p => p.genero === g)
      .sort((a, b) => b.nota - a.nota || b.pop - a.pop)
      .slice(0, 18);
    return `
      <section class="seccion">
        <div class="seccion-cabeza">
          <h2>${esc(g)}</h2>
          <a href="#" data-genero="${esc(g)}">Ver todo</a>
        </div>
        <div class="fila">${lista.map(p => tarjeta(p)).join("")}</div>
      </section>`;
  }).join("");

  return `
    <section class="hero" style="--c1:${c1};--c2:${c2}">
      <img class="hero-fondo" src="img/p${destacada.id}.jpg" alt="" onerror="this.remove()">
      <div class="hero-arte"></div>
      ${pilaPortadas(recs)}
      <div class="hero-contenido">
        <div class="etiqueta">Recomendado para ti · motor StreamRec</div>
        <h1>${esc(destacada.titulo)}</h1>
        <div class="hero-meta">
          <span class="insignia">16+</span>
          <span>${destacada.anio}</span>
          <span class="punto"></span>
          <span>${esc(destacada.genero)}</span>
          <span class="punto"></span>
          <span>${duracion(destacada)}</span>
          <span class="punto"></span>
          <span>★ ${num(destacada.nota)}</span>
        </div>
        <p class="hero-sinopsis">${esc(destacada.sinopsis)}</p>
        <div class="hero-botones">
          <button class="boton boton-claro" data-reproducir="${destacada.id}">
            <span class="boton-icono"><svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg></span>
            Reproducir
          </button>
          <button class="boton boton-tenue" data-lista="${destacada.id}">
            ＋ Mi lista
          </button>
          <span class="afinidad">Afinidad <b>${Math.round((destacada.puntaje || 0) * 100)} %</b></span>
        </div>
      </div>
    </section>

    <section class="seccion">
      <div class="seccion-cabeza">
        <h2>Recomendados para ti</h2>
        <span>${esc(u.nombre)} · ${u.vistos} títulos vistos · ${esc(u.dispositivo)}</span>
      </div>
      <div class="fila">${recs.map(p => tarjeta(p, { puntaje: p.puntaje })).join("")}</div>
    </section>

    <section class="seccion">
      <div class="seccion-cabeza">
        <h2>Top 10 de StreamFlix</h2>
        <span>Calculado hoy por el ranking híbrido</span>
      </div>
      <div class="fila fila-top">
        ${recs.slice(0, 10).map((p, i) => tarjetaTop(p, i + 1)).join("")}
      </div>
    </section>

    ${filas}`;
}

function vistaPeliculas() {
  const generos = ["Todos"].concat(generosPopulares(99));
  const chips = generos.map(g =>
    `<button class="chip ${g === estado.genero ? "activo" : ""}" data-chip="${esc(g)}">${esc(g)}</button>`
  ).join("");

  let lista = DATOS.catalogo.slice();
  if (estado.genero !== "Todos") {
    lista = lista.filter(p => p.genero === estado.genero);
  }
  if (estado.busqueda) {
    const q = sinTildes(estado.busqueda);
    lista = lista.filter(p =>
      sinTildes(p.titulo).indexOf(q) !== -1 ||
      sinTildes(p.genero).indexOf(q) !== -1 ||
      sinTildes(p.director).indexOf(q) !== -1);
  }
  lista.sort((a, b) => b.nota - a.nota || b.pop - a.pop);

  const contenido = lista.length
    ? `<div class="grilla">${lista.map(p => tarjeta(p)).join("")}</div>`
    : `<div class="vacio"><h2>Sin resultados</h2><p>Prueba con otro título o género.</p></div>`;

  return `
    <div class="motor" style="padding-top:120px">
      <h1>Películas</h1>
      <p class="motor-intro">${lista.length} títulos disponibles en el catálogo de prueba.
        Ordenados por calificación promedio de los suscriptores.</p>
      <div class="buscador buscador-interno">
        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"></circle><path d="M20 20l-3.5-3.5"></path></svg>
        <input id="buscador2" type="search" placeholder="Buscar títulos o géneros" autocomplete="off">
      </div>
      <div class="chips">${chips}</div>
      ${contenido}
    </div>`;
}

function vistaMiLista() {
  const ids = miLista();
  const lista = ids.map(id => porId.get(id)).filter(Boolean);
  if (!lista.length) {
    return `
      <div class="motor" style="padding-top:140px">
        <h1>Mi lista</h1>
        <div class="vacio">
          <h2>Tu lista está vacía</h2>
          <p>Agrega títulos con el botón «＋ Mi lista» y aparecerán aquí.</p>
          <p style="margin-top:18px">
            <button class="boton boton-claro" data-vista="peliculas">Explorar catálogo</button>
          </p>
        </div>
      </div>`;
  }
  return `
    <div class="motor" style="padding-top:120px">
      <h1>Mi lista</h1>
      <p class="motor-intro">${lista.length} títulos guardados en este navegador.</p>
      <div class="grilla">${lista.map(p => tarjeta(p)).join("")}</div>
    </div>`;
}

function vistaMotor() {
  const m = DATOS.metricas;
  const u = usuario();
  const mejora = m.base > 0 ? ((m.precision - m.base) / m.base) * 100 : 0;

  return `
    <div class="motor">
      <div class="etiqueta">Bajo el capó</div>
      <h1>El motor que ordena este catálogo</h1>
      <p class="motor-intro">StreamFlix no recomienda por popularidad. Cada fila de esta página
        sale de un ranking híbrido que combina tres modelos entrenados en Java: filtrado
        colaborativo, similitud de contenido y un árbol de decisión. Los datos que ves se
        exportaron desde ese motor con <b>--exportar</b>.</p>

      <div class="ficha-perfil">
        <div class="avatar">${esc(u.nombre.charAt(0))}</div>
        <div>
          <h3>${esc(u.nombre)}</h3>
          <p>${u.edad} años · ${esc(u.pais)} · ${esc(u.dispositivo)} · ${u.vistos} títulos vistos</p>
        </div>
        <div class="generos">
          ${u.generos.map(g => `<span>${esc(g)}</span>`).join("")}
        </div>
      </div>

      <div class="metricas">
        <div class="metrica">
          <span>Precisión@10</span>
          <strong>${num(m.precision)}</strong>
          <em>vs ${num(m.base)} de popularidad · +${mejora.toFixed(1).replace(".", ",")} %</em>
        </div>
        <div class="metrica">
          <span>NDCG@10</span>
          <strong>${num(m.ndcg)}</strong>
          <em>vs ${num(m.ndcgBase)} del baseline</em>
        </div>
        <div class="metrica">
          <span>Cobertura del catálogo</span>
          <strong>${pct(m.cobertura)}</strong>
          <em>vs ${pct(m.coberturaBase)} del baseline</em>
        </div>
        <div class="metrica">
          <span>RMSE</span>
          <strong>${num(m.rmse)}</strong>
          <em>error de predicción de nota (escala 1–5)</em>
        </div>
      </div>

      <h2 style="margin:0 0 18px">Cómo se arma cada recomendación</h2>
      <div class="pasos">
        <div class="paso"><b>1 · Tres señales</b><p>Cada película recibe un puntaje del modelo
          colaborativo, uno del modelo de contenido y uno del árbol de decisión.</p></div>
        <div class="paso"><b>2 · Fusión ponderada</b><p>Los tres puntajes se normalizan y se suman
          con pesos: 45 % colaborativo, 35 % contenido y 20 % contexto.</p></div>
        <div class="paso"><b>3 · Top-k recursivo</b><p>El motor parte la lista en dos mitades,
          resuelve cada una y fusiona para quedarse con los mejores.</p></div>
        <div class="paso"><b>4 · Diversidad MMR</b><p>Reordena para no llenar la fila con diez
          títulos parecidos.</p></div>
      </div>

      <h2 style="margin:0 0 6px">Pesos de la fusión</h2>
      <div class="pesos">
        <div class="peso"><strong>45 %</strong><span>Filtrado colaborativo (SVD): usuarios con gustos parecidos.</span>
          <div class="barra-peso"><i style="width:45%"></i></div></div>
        <div class="peso"><strong>35 %</strong><span>Contenido (TF-IDF): género, director, década y sinopsis.</span>
          <div class="barra-peso"><i style="width:35%"></i></div></div>
        <div class="peso"><strong>20 %</strong><span>Árbol de decisión: contexto del suscriptor.</span>
          <div class="barra-peso"><i style="width:20%"></i></div></div>
      </div>

      <p class="motor-intro" style="font-size:.82rem;opacity:.75">Datos sintéticos generados con
        semilla fija. Las cifras del informe (precisión@10 de 0,081 a 0,231) provienen de la
        simulación A/B de cuatro semanas; las de esta página son la evaluación offline del
        prototipo.</p>
    </div>`;
}

/* ------------------------------------------------------------------ piezas */

let cacheGeneros = null;

function generosPopulares(limite) {
  if (!cacheGeneros) {
    const cuenta = new Map();
    for (const p of DATOS.catalogo) cuenta.set(p.genero, (cuenta.get(p.genero) || 0) + 1);
    cacheGeneros = Array.from(cuenta.entries())
      .filter(e => e[1] >= 8)
      .sort((a, b) => b[1] - a[1])
      .map(e => e[0]);
  }
  return cacheGeneros.slice(0, limite || 8);
}

function duracion(p) {
  const minutos = 88 + ((p.id * 7) % 46);
  const h = Math.floor(minutos / 60);
  const m = minutos % 60;
  return `${h} h ${m} min`;
}

/* ------------------------------------------------------------------ render */

function render() {
  if (estado.vista === "peliculas") APP.innerHTML = vistaPeliculas();
  else if (estado.vista === "milista") APP.innerHTML = vistaMiLista();
  else if (estado.vista === "motor") APP.innerHTML = vistaMotor();
  else APP.innerHTML = vistaInicio();

  document.querySelectorAll(".menu a").forEach(a => {
    a.classList.toggle("activo", a.dataset.vista === estado.vista);
  });

  const u = usuario();
  AVATAR.textContent = u.nombre.charAt(0).toUpperCase();
  AVATAR.title = u.nombre;

  const b2 = document.getElementById("buscador2");
  if (b2) b2.value = estado.busqueda;
}

/* ------------------------------------------------------------------ modal */

function abrirDetalle(id) {
  const p = porId.get(id);
  if (!p) return;
  const [c1, c2] = paleta(p.genero);
  const u = usuario();
  const rec = recsDe(u.id).find(r => r.id === id);
  const afinidad = rec ? Math.round(rec.puntaje * 100) : Math.round(p.nota * 20);
  const coincide = u.generos.indexOf(p.genero) !== -1;
  const guardada = enLista(id);

  CAJA.innerHTML = `
    <div class="modal-cabecera" style="--c1:${c1};--c2:${c2}">
      <img class="modal-foto" src="img/p${p.id}.jpg" alt="" onerror="this.remove()">
      <img class="modal-poster" src="img/p${p.id}.jpg" alt="" onerror="this.remove()">
      <button class="modal-cerrar" data-cerrar aria-label="Cerrar">✕</button>
      <div>
        <h2>${esc(p.titulo)}</h2>
        <div class="modal-meta">
          <span class="insignia">16+</span>
          <span>${p.anio}</span>
          <span class="punto"></span>
          <span>${esc(p.genero)}</span>
          <span class="punto"></span>
          <span>${duracion(p)}</span>
          <span class="punto"></span>
          <span>★ ${num(p.nota)}</span>
        </div>
      </div>
    </div>
    <div class="modal-cuerpo">
      <div class="barra-afinidad">
        <div class="pista"><i style="width:${afinidad}%"></i></div>
        <span>Afinidad estimada ${afinidad} %</span>
      </div>
      <p>${esc(p.sinopsis)}</p>
      <p style="color:#9c9cb0;font-size:.86rem">Dirigida por ${esc(p.director)}.</p>
      <div class="razones">
        <span class="razon"><b>45 %</b> usuarios parecidos</span>
        <span class="razon"><b>35 %</b> afinidad de contenido</span>
        <span class="razon"><b>20 %</b> contexto del perfil</span>
        ${coincide ? `<span class="razon"><b>✓</b> coincides en ${esc(p.genero)}</span>` : ""}
      </div>
      <div class="modal-botones">
        <button class="boton boton-claro" data-reproducir="${p.id}">
          <span class="boton-icono"><svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg></span>
          Reproducir
        </button>
        <button class="boton boton-tenue" data-lista="${p.id}">
          ${guardada ? "✓ En mi lista" : "＋ Mi lista"}
        </button>
      </div>
    </div>`;

  MODAL.classList.add("abierto");
  MODAL.setAttribute("aria-hidden", "false");
  document.body.style.overflow = "hidden";
}

/* Reproductor de "trailer conceptual": el catalogo es sintetico, asi que no
   hay video real. Se anima el arte del titulo y se simula la reproduccion. */

let reproductor = null;

const ICONO_PAUSA = '<svg viewBox="0 0 24 24"><path d="M7 5h4v14H7zM13 5h4v14h-4z"/></svg>';
const ICONO_PLAY = '<svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>';
const ICONO_REPETIR = '<svg viewBox="0 0 24 24"><path d="M12 4V1L7 6l5 5V7a5 5 0 1 1-5 5H5a7 7 0 1 0 7-8z"/></svg>';

function reloj(seg) {
  const s = Math.max(0, Math.floor(seg));
  return Math.floor(s / 60) + ":" + String(s % 60).padStart(2, "0");
}

function reproducir(id) {
  const p = porId.get(id);
  if (!p) return;
  pararReproductor();
  const [c1, c2] = paleta(p.genero);
  CAJA.innerHTML = `
    <div class="player" id="player" style="--c1:${c1};--c2:${c2}">
      <img class="player-foto" src="img/p${p.id}.jpg" alt="" onerror="this.remove()">
      <button class="modal-cerrar" data-cerrar aria-label="Cerrar">✕</button>
      <div class="player-centro">
        <p class="player-marca">STREAMFLIX ORIGINAL · TRÁILER CONCEPTUAL</p>
        <h2>${esc(p.titulo)}</h2>
        <p class="player-meta">${esc(p.genero)} · ${p.anio} · ${duracion(p)}</p>
        <button class="player-play" data-play aria-label="Pausar tráiler"></button>
        <div class="player-barra" data-barra><i></i></div>
        <div class="player-tiempo"><span data-transcurrido>0:00</span><span>0:20</span></div>
        <p class="player-nota">Clip simulado con el arte del título. El prototipo no incluye video licenciado.</p>
      </div>
    </div>`;
  MODAL.classList.add("abierto");
  MODAL.setAttribute("aria-hidden", "false");
  document.body.style.overflow = "hidden";
  montarReproductor();
}

function montarReproductor() {
  const player = CAJA.querySelector("#player");
  if (!player) return;
  const boton = player.querySelector("[data-play]");
  const barra = player.querySelector("[data-barra]");
  const relleno = barra.querySelector("i");
  const tiempo = player.querySelector("[data-transcurrido]");
  const DURACION = 20;
  const est = { t: 0, on: true, timer: null };
  reproductor = est;

  const pintar = () => {
    relleno.style.width = (est.t / DURACION * 100) + "%";
    tiempo.textContent = reloj(est.t);
  };

  const icono = () => {
    const fin = est.t >= DURACION - 0.05;
    boton.innerHTML = fin ? ICONO_REPETIR : (est.on ? ICONO_PAUSA : ICONO_PLAY);
    boton.setAttribute("aria-label",
      fin ? "Repetir tráiler" : (est.on ? "Pausar tráiler" : "Reproducir tráiler"));
    player.classList.toggle("pausado", !est.on);
  };

  const parar = () => {
    if (est.timer) { clearInterval(est.timer); est.timer = null; }
  };

  const andar = () => {
    parar();
    if (!est.on) return;
    est.timer = setInterval(() => {
      est.t += 0.1;
      if (est.t >= DURACION) { est.t = DURACION; est.on = false; parar(); }
      pintar();
      icono();
    }, 100);
  };

  const alternar = () => {
    if (est.t >= DURACION - 0.05) {
      est.t = 0;
      est.on = true;
      pintar();
      icono();
      andar();
      return;
    }
    est.on = !est.on;
    icono();
    if (est.on) andar(); else parar();
  };

  boton.addEventListener("click", alternar);
  barra.addEventListener("click", e => {
    const r = barra.getBoundingClientRect();
    est.t = Math.min(DURACION, Math.max(0, (e.clientX - r.left) / r.width * DURACION));
    pintar();
    icono();
    if (est.on) andar();
  });

  pintar();
  icono();
  andar();
}

function pararReproductor() {
  if (reproductor && reproductor.timer) clearInterval(reproductor.timer);
  reproductor = null;
}

function cerrarModal() {
  pararReproductor();
  MODAL.classList.remove("abierto");
  MODAL.setAttribute("aria-hidden", "true");
  document.body.style.overflow = "";
}

/* ------------------------------------------------------------------ eventos */

document.addEventListener("click", e => {
  const ver = e.target.closest("[data-ver]");
  if (ver) {
    abrirDetalle(Number(ver.dataset.ver));
    return;
  }

  const repro = e.target.closest("[data-reproducir]");
  if (repro) {
    reproducir(Number(repro.dataset.reproducir));
    return;
  }

  const lista = e.target.closest("[data-lista]");
  if (lista) {
    const id = Number(lista.dataset.lista);
    const dentro = alternarLista(id);
    lista.textContent = dentro ? "✓ En mi lista" : "＋ Mi lista";
    return;
  }

  if (e.target.closest("[data-cerrar]") || e.target === MODAL) {
    cerrarModal();
    return;
  }

  const menu = e.target.closest("[data-vista]");
  if (menu) {
    e.preventDefault();
    estado.vista = menu.dataset.vista;
    if (estado.vista === "peliculas") estado.genero = "Todos";
    if (location.hash !== "#" + estado.vista) location.hash = estado.vista;
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
    return;
  }

  const chip = e.target.closest("[data-chip]");
  if (chip) {
    estado.genero = chip.dataset.chip;
    render();
    return;
  }

  const gen = e.target.closest("[data-genero]");
  if (gen) {
    e.preventDefault();
    estado.genero = gen.dataset.genero;
    estado.vista = "peliculas";
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }
});

document.addEventListener("keydown", e => {
  if (e.key === "Escape") cerrarModal();
  if (e.key === "Enter") {
    const foco = document.activeElement;
    if (foco && foco.dataset && foco.dataset.ver) abrirDetalle(Number(foco.dataset.ver));
  }
});

BUSCADOR.addEventListener("input", () => {
  estado.busqueda = BUSCADOR.value.trim();
  if (estado.busqueda && estado.vista !== "peliculas") {
    estado.vista = "peliculas";
  }
  if (!estado.busqueda && estado.vista === "peliculas") {
    estado.genero = "Todos";
  }
  render();
});

document.addEventListener("input", e => {
  if (!e.target || e.target.id !== "buscador2") return;
  const pos = e.target.selectionStart || 0;
  estado.busqueda = e.target.value.trim();
  estado.vista = "peliculas";
  if (!estado.busqueda) estado.genero = "Todos";
  render();
  const b2 = document.getElementById("buscador2");
  if (b2) {
    b2.focus();
    b2.setSelectionRange(pos, pos);
  }
});

SELECT.addEventListener("change", () => {
  estado.usuario = Number(SELECT.value);
  estado.vista = "inicio";
  render();
});

window.addEventListener("scroll", () => {
  document.getElementById("barra").classList.toggle("solida", window.scrollY > 30);
});

/* ------------------------------------------------------------------ inicio */

function aplicarHash() {
  const h = (location.hash || "").replace("#", "");
  if (["inicio", "peliculas", "milista", "motor"].indexOf(h) !== -1) {
    estado.vista = h;
  }
}

window.addEventListener("hashchange", () => {
  aplicarHash();
  render();
  window.scrollTo({ top: 0 });
});

USUARIOS.forEach(u => {
  const o = document.createElement("option");
  o.value = u.id;
  o.textContent = u.nombre + " · " + u.dispositivo;
  SELECT.appendChild(o);
});
SELECT.value = String(estado.usuario);

const params = new URLSearchParams(location.search);
const usuarioUrl = Number(params.get("usuario"));
if (usuarioUrl && USUARIOS.some(u => u.id === usuarioUrl)) {
  estado.usuario = usuarioUrl;
  SELECT.value = String(usuarioUrl);
}

aplicarHash();
render();

const detalleUrl = Number(params.get("detalle"));
if (detalleUrl) abrirDetalle(detalleUrl);
const reproducirUrl = Number(params.get("reproducir"));
if (reproducirUrl) reproducir(reproducirUrl);
