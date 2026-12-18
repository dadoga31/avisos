# Contexto para trabajar en esta app

Lo que una sesión nueva necesita saber antes de tocar nada. El funcionamiento
para el usuario está en el `README.md`; esto es cómo se trabaja en el código.

Habla en español. La app la usa un instalador de sistemas de seguridad en su
móvil **Android**, instalada con la APK de este repo.

## Rumbo: app nativa de Android (decidido en noviembre de 2026)

- El iPhone se ha dejado. No hay que mantener la PWA de Safari ni nada de iOS.
- La app tiene que ser **nativa**: Kotlin + Jetpack Compose + Material 3, no
  una web dentro de un WebView. Se reescribe la interfaz y los datos; el
  servicio de correo, el widget y las notificaciones (Java en `android/`) se
  aprovechan.
- Los avisos de la APK web actual no se migran: el usuario acepta perderlos.
- El diseño vigente es «Foco» (4.0.0): el usuario aprobó su maqueta
  (`diseno/foco/`) y cómo queda en la app está en `diseno/capturas-app/`.
  Mira esas capturas antes de escribir una pantalla. En `diseno/README.md`
  siguen el icono (escudo con ✓) y los criterios de uso; las maquetas
  Material 3 de `diseno/capturas/` son historia.
- Se compila aquí: el entorno «avisos» instala el Android SDK al arrancar
  (`/root/android-sdk`, y escribe `android/local.properties`). Luego
  `cd android && ./gradlew assembleRelease`. El workflow `apk.yml` además
  publica la release `apk`: no lo lances sin que el usuario lo pida.
- Mientras dure la reescritura, lo que se cuenta abajo sobre la web y el diseño
  de iPhone describe el código que hay, no el que se quiere. No añadas nada
  nuevo de iOS (Liquid Glass, Atajos, barra de estado de Safari, etc.).

## App nativa (`android/`)

- Kotlin + Jetpack Compose + Material 3 (BOM 2024.12.01, M3 1.3.1), Room 2.6.1
  con KSP, AGP 8.5.2, compileSdk 34, minSdk 26. Las versiones van atadas a esa
  cadena de herramientas: no las subas sin necesidad.
- `datos/`: `Modelo.kt` (mismos campos y valores que la web, para poder
  importar sus copias), `BaseDatos.kt` (Room), `Reglas.kt` (reglas puras:
  lo que enseña «Hoy», grupos de «Avisos», lo nuevo por correo, horas de la
  hoja de cierre, panel del Resumen, siguiente aviso, búsqueda, referencias,
  textos), `Repositorio.kt` (todo cambio pasa por aquí: referencia, cierre,
  inicio, «me lo quedo», widget) y `Ajustes.kt`. `ui/`: `Tema.kt` (paleta,
  letra Geist y colores de estado), `Piezas.kt` (cabeceras, botones, fichas,
  interruptor, segmentado, buscador, relojes), `Comun.kt` (fila de aviso,
  tarjetas, avatar), `Armazon.kt` (barra de abajo, cápsula de lo que está en
  curso y menú del +), `Hoy.kt`, `Avisos.kt`, `Deslizable.kt`, `Ficha.kt`,
  `Cierre.kt` (hoja de cierre y celebración), `Formulario.kt`, `Secciones.kt`
  (Resumen, Más, Equipo), `Correo.kt`, `Redactar.kt`, `Navegacion.kt`.
  `correo/` y `WidgetAvisos.java` vienen de antes.
- Las pantallas no tienen estado propio de datos: reciben avisos y acciones.
  Así se prueban y se capturan sin base de datos.
- Pruebas: `cd android && ./gradlew testDebugUnitTest`. `ReglasTest` (JVM),
  `RepositorioTest` (Robolectric + Room en memoria), `ActualizadorTest`,
  `BorrarTest` y `CierreTest` (la app entera: borrar desde la ficha y cerrar
  pasando por la hoja), `FirmaTest`, `EnviadorCorreoTest`, `HilosTest`,
  `GestosTest` (Compose: la tarjeta de «Hoy» con «Hecho» y «Empezar», lo que
  llega por correo, deslizar filas, la hoja de cierre, la ficha, «Avisos» y la
  barra) y `CapturasTest` (Roborazzi, con `-Proborazzi.test.record=true`):
  deja en `diseno/capturas-app/` cada pantalla en claro y oscuro a tamaño
  Pixel 7. Tras un cambio visual, mira esas capturas (borra antes las `.png`
  si cambias nombres: las viejas no se quitan solas). Sin «ñ» ni tildes en los
  nombres de las pruebas: el compilador no sabe escribir esas clases en disco.
  Maven Central a veces contesta 429 desde aquí: si Gradle no baja algo,
  reintenta o usa el espejo `maven-central.storage-download.googleapis.com`
  desde un `~/.gradle/init.d` (no lo metas en el repo).
- Al publicar una APK nueva sube `versionCode` y `versionName` en
  `app/build.gradle`. Se firma con `keystore/depuracion.keystore`, la de
  siempre: con otra firma Android no deja actualizar la app instalada.
- Correo → aviso (3.1.0): `ServicioCorreo` (Java) descarga y guarda en
  `AlmacenCorreo`; `ProcesadorCorreo` los convierte en el momento, uno a uno
  y con cerrojo (no volver a dejar dos pasadas a la vez: así entraban
  duplicados), y `Notificaciones` saca una por aviso con «Me lo quedo»,
  «Llamar» y «Ver». `ConversorCorreo` es `assets/js/correo.js` traducido:
  `ConversorCorreoTest` comprueba que da lo mismo que la web; si cambias una
  regla, cámbiala en los dos o borra la web. Los adjuntos se copian a
  `filesDir/adjuntos/<aviso>/` y se abren con FileProvider.
- Responder y reenviar (3.7.0): `EnviadorCorreo` manda por el SMTP del
  hosting (servidor, puerto 465 SSL o 587 STARTTLS, y por defecto el mismo
  usuario y contraseña del buzón; todo en `Cuenta`, cifrado). Texto y HTML,
  firma con sus imágenes en línea (cid:), adjuntos del aviso, `In-Reply-To`
  con el Message-ID del correo original (la respuesta cae en la misma
  conversación) y «Re:» / «RV:». Con IMAP se guarda copia en «Enviados»; con
  POP3 no hay «Enviados» y va copia oculta a la propia cuenta. Lo enviado
  lleva Message-ID `<avisos-…>` y `ProcesadorCorreo` no lo convierte en aviso
  (si no, la copia oculta volvería como aviso nuevo). Pantalla `Redactar`
  desde el bloque «Correo» de la ficha (o «Enviar por correo» en «⋯» si el
  aviso no vino por correo), con respuestas rápidas (`Plantillas`) y una nota
  en el registro al enviar. `EnviadorCorreoTest` mira el mensaje tal como
  saldría.
- Hilos (3.8.0, `correo/Hilos.kt`): una respuesta a un correo que ya es
  aviso (la mande quien la mande; el usuario suele ir en copia) no crea otro
  aviso: se añade al que hay como nota «✉ Respuesta de …» con sus adjuntos y
  una notificación. Se reconoce por In-Reply-To y References (Message-ID de
  los anteriores), por la conversación de Outlook (primeros 22 bytes del
  Thread-Index) y, solo si no hay nada de eso, por el mismo asunto con «Re:»
  del mismo dominio en 30 días. El aviso guarda las claves de su hilo en la
  columna `hilo` (BD versión 3), incluido el Message-ID de lo que se manda
  desde él. El estado no cambia: un «gracias» no reabre un aviso hecho.
- Menú del + (3.8.0): mantenerlo pulsado desenfoca la pantalla, saca una onda
  y dos opciones (Nuevo correo, Nuevo aviso); el + gira a ×. «Nuevo correo» es
  `Redactar` sin aviso: a cualquier dirección (sugiere las de los clientes),
  con adjuntos del móvil y la firma. Con IMAP no lleva copia oculta: ya se
  guarda en «Enviados» y se ve en Outlook.
- Firma (3.7.0, `correo/Firma.kt`): el usuario quiere la de Outlook tal cual.
  Se pega (si se copia de un correo abierto en el móvil, el portapapeles trae
  el HTML) o se abre el `.htm` de la carpeta de firmas de Outlook (respeta
  windows-1252). Se limpia (fragmento, estilos delante, fuera scripts,
  eventos y marcas de Office). Las imágenes que no se pueden traer (ficheros
  sueltos o «cid:») se eligen a mano y quedan dentro como data: URI. Vista
  previa en un WebView sin JavaScript (en las capturas sale en blanco). No
  hay editor de negritas a propósito: cada programa de correo lo pinta
  distinto.
- POP3 se consulta cada 2 minutos (`ESPERA_POP3`, lo pidió el usuario); con
  IMAP es al instante (IDLE). No bajar de 1 minuto: hay servidores de empresa
  que bloquean la cuenta si inicia sesión tan a menudo.
- Actualizar desde la app (3.6.0): el workflow publica en la release «apk»,
  junto a `avisos.apk`, un `version.json` con el `versionCode` y el
  `versionName` de `app/build.gradle`. `Actualizador` lo mira al abrir y al
  volver a la app (como mucho cada 30 min) y dos veces al día con una alarma
  inexacta (`ReceptorActualizacion`); si hay una más nueva saca una
  notificación por versión y una franja en «Hoy» y en «Más». «Actualizar»
  baja la APK a `cache/actualizacion/`, comprueba que es de esta app y más
  nueva, y abre el instalador del sistema (FileProvider). La primera vez
  Android pide permitir que Avisos instale apps (`REQUEST_INSTALL_PACKAGES`):
  al volver de ese ajuste sigue solo. Android siempre pide el toque en
  «Instalar»; eso no se puede quitar. Si cambias la release o su nombre, cambia
  también las URL de `Actualizador`: las versiones instaladas las tienen fijas.
- La base de datos va por la versión 3. Cada cambio de esquema necesita su
  migración (aquí `AutoMigration`) y su prueba: quien actualiza no puede
  perder sus avisos.
- Recordatorios (3.2.0): `Recordatorios.reprogramar` pone una alarma exacta
  por aviso mío o sin asignar, abierto, sin empezar y con fecha y hora
  (`Reglas.momentoRecordatorio`). Se llama tras cada cambio de datos (desde
  `AvisosApp`), al cambiar la antelación y desde `ReceptorHora` (arranque,
  cambio de hora o zona, actualización). El receptor comprueba que la alarma
  sigue valiendo antes de avisar. «Avisar en 15 min» usa otra alarma (otro
  Uri): si compartiera la de siempre, el siguiente reprogramar la borraría.
  Exacta gracias a `USE_EXACT_ALARM`, que vale porque la app no está en Play.
- Copia de seguridad (3.3.0): `CopiaSeguridad` escribe y lee el formato de
  la web («avisos-backup», ficheros en base64), versión 2 la nativa y 1 la
  web; `Repositorio.importar` añade lo que falte. `CopiaTest` recupera una
  copia real generada con `store.js` (`src/test/resources/copia-web.json`):
  horas en lista, correo de origen, materiales y el «Yo» de la web.
- Fotos (3.3.0): `Fotos` reduce a 1600 px, endereza por EXIF y guarda JPEG en
  `adjuntos/<aviso>/`. La cámara va por `TakePicture` con un fichero en
  `cache/camara/` (FileProvider): sin permiso de cámara. Si alguna librería
  metiera `CAMERA` en el manifiesto, habría que pedirlo antes de abrirla.
- UI «Foco» (4.0.0). El usuario dijo que no usaba la app porque la interfaz
  no le resultaba cómoda y pidió cambiarla entera («moderna y tecnológica»,
  con movimiento, «que quiera usar todos los días»). Aprobó la maqueta de
  `diseno/foco/` con dos ajustes: el correo va lo primero y «Hecho» se puede
  dar sin pasar por «Empezar». Lo que hay que respetar:
  - Paleta del usuario (3.4.0): Off-White #F9F9F9, Matte Black #28282B y Red
    Orange #FF4200, en claro y oscuro. La interfaz es neutra; el naranja va en
    la acción principal y en lo que está en curso. #FF4200 no llega al
    contraste mínimo para texto pequeño (3,3:1 sobre el Off-White): los
    botones naranjas llevan letra casi negra (`TintaNaranja`) y el texto
    naranja pequeño usa `Superficies.acentoTexto`. «Material You» ya no se
    ofrece: `AvisosTema` ignora ese ajuste.
  - Letra Geist (`res/font`, licencia OFL en `android/licencias-fuentes/`),
    cifras tabulares (`letra(..., cifras = true)`). Texto en frase, de 13 sp
    para arriba: nada de etiquetas en mayúsculas ni mono, ni rejilla de puntos
    (eso era la 3.5.0 y es lo que no le resultaba cómodo). Todo lo que se toca
    mide 44 dp o más. Líneas finas en vez de sombras (`Modifier.tarjeta`).
  - Secciones: Hoy · Avisos · **+** · Resumen · Más (`Seccion`), en una barra
    flotante de cristal (Haze 1.0.2: desenfoque en Android 12+, translúcida
    antes) con el nombre bajo cada icono y una pastilla que se desliza. El +
    siempre crea un aviso. Los enlaces de antes (`#/agenda` del widget,
    `hechos`, `equipo`, `ajustes`) los traduce `Seccion.deEnlace`. Equipo y
    Correo se abren desde «Más».
  - «Hoy» (`Reglas.hoy`): una sola cosa en grande. La tarjeta es del aviso en
    curso (se inunda de naranja, cronómetro, Llamar, Ir, «⋯» y «Terminar») o,
    si no hay nada en marcha, del siguiente (oscura, su hora, Llamar, Ir,
    «Hecho» y «Empezar»). Con varios en curso se pasan de lado. Debajo:
    «Nuevos por correo» (`Reglas.nuevoPorCorreo`: llegó por correo, pendiente
    y de nadie) con «Responder» y «Me lo quedo»; «Después»; «Sin fecha»;
    «Hecho hoy». Vencidos y «más adelante» solo se cuentan y llevan a
    «Avisos». Cada aviso sale en un solo sitio.
  - «Avisos»: el buscador siempre arriba, fichas (Todos, Pendientes, Hechos,
    Vencidos…) y todo aviso abierto en algún grupo («Requieren atención», «En
    curso» y los de `Reglas.grupos`). Buscar enseña abiertos y cerrados. Atrás
    quita el filtro. Desde «Hoy» se llega con `FiltroAvisos`.
  - Fuera de «Hoy», lo que está en curso sigue a un toque en una cápsula
    naranja sobre la barra (`MarcoSeccion(enCurso = …)`).
  - Cerrar: «Hecho» y «Terminar» abren la hoja de cierre (`HojaCierre`): horas
    con − y + de cuarto en cuarto, ya puestas (`Reglas.horasTrabajadas`: lo
    apuntado más el cronómetro, que solo cuenta mientras está en curso), qué
    se ha hecho (se puede dictar) y foto. Al cerrar, `Celebracion` y luego el
    aviso de abajo con «Deshacer». Deslizar una fila del todo sigue siendo
    cerrar sin hoja. El usuario cierra el aviso en el momento en que lo hace,
    muchas veces sin haberlo empezado: no escondas «Hecho» tras «Empezar».
  - Deslizar filas (`Deslizable`): a la izquierda descubre Cancelar y Hecho, y
    deslizar del todo es hecho; a la derecha, empezar (o en espera). Cancelar
    pone el aviso en cancelado y lo borra cuando se va el aviso de abajo,
    salvo «Deshacer» (pedido por el usuario: cancelar = borrar). Con TalkBack
    son acciones de la fila.
  - Ficha: sube desde abajo y la pantalla de detrás se aleja. Título, fichas
    de estado (tocarla abre la hoja de estados), fecha y prioridad; si el
    aviso vino por correo, lo primero es el correo con «Responder» y
    «Reenviar» (el usuario contestaba desde Outlook: aquí tiene que ser más
    cómodo); cliente con Llamar, WhatsApp y Cómo llegar; detalles; fotos;
    actividad con la nota en línea. Abajo, barra flotante: «Hecho» y «Empezar
    trabajo», o cronómetro y «Terminar», o «Descartar» y «Me lo quedo» si
    acaba de llegar por correo, o «Reabrir».
  - Al borrar desde la ficha, la ficha solo vuelve atrás si es la pantalla de
    delante: si no, mientras salía volvía otra vez, se llevaba la pantalla de
    detrás y la app se quedaba en blanco (fallo de la 3.6.0, lo prueba
    `BorrarTest`).
  - Nuevo aviso: cuatro preguntas (qué pasa, con dictado; cliente, que
    rellena dirección y teléfono del anterior; cuándo; para quién) y «Más
    detalles» plegado. Al crear vuelve atrás y lo dice abajo con «Ver».
  - Las fotos (cámara y galería) se piden desde la ficha y desde la hoja de
    cierre: los lanzadores viven en `AppAvisos` y recuerdan para qué aviso son.
  - Relojes: `ahoraVivo` da la hora al segundo; `LocalRelojVivo = false` la
    congela en las capturas y en `GestosTest` (si no, nunca quedan quietas).
  - Los avisos de ejemplo: uno en curso desde las 09:00, uno hecho a las
    08:42, otro a las 11:30 y un vencido de ayer.
- Movimiento (`ui/Movimiento.kt`): muelles comunes, pulsar que encoge,
  entrada escalonada solo al abrir la pantalla, cifras que cuentan, el pulso
  de lo que está en curso, la pastilla de la barra que se desliza, vibración
  al pasar el umbral del deslizamiento, la tarjeta que se inunda de naranja al
  empezar y la celebración al cerrar. Atrás predictivo activado.
  `LocalMovimiento` lo apaga todo: con «Quitar animaciones» del sistema y en
  las capturas (el pulso es infinito y si no la captura no termina; la
  celebración, sin movimiento, no sale).
- Widget (3.3.0): `WidgetAvisos.vistas` lo pinta con lo que deja
  `AvisosApp.publicarResumen` (hoy, vencidos, hechos, siguiente). Cada
  refresco de Android (30 min) llama a `AvisosApp.recalcular` para que no se
  quede con los datos de ayer. `WidgetTest` lo pinta en claro y oscuro.

## Rama y despliegue

- Se trabaja **solo** en `claude/app-gestion-avisos-408zhn`. Es la rama por
  defecto de GitHub y la que Vercel publica en producción: cada push despliega.
- No se usa `main`. No cambies la rama por defecto en GitHub sin cambiar antes
  la de producción en Vercel: lo que se subiera iría a una rama que solo hace
  despliegues de prueba y el iPhone dejaría de recibir versiones.
- Lo que no es web va en `.vercelignore` para que no se publique.

## Versiones

- Si cambias cualquier fichero que sirve la web, sube `VERSION` en `sw.js` y
  `APP_VERSION` en `assets/js/app.js` **al mismo número**. Sin eso, los móviles
  instalados no se enteran del cambio.
- Si añades un `.js`, va en `SHELL` de `sw.js` y en `index.html`, en su orden.
- El service worker sirve la página y sus `.js` siempre de la misma versión, y
  el aviso de *Actualizar* no desaparece solo. Las dos cosas son a propósito
  (fallo de la 1.8.1: página nueva con `.js` viejos, secciones que no salían).

## Cómo está hecha

- Ficheros estáticos sin compilación ni dependencias. Scripts clásicos con
  espacios de nombres globales, no módulos ES.
- Los datos viven en IndexedDB del móvil (`avisos`, `tecnicos`, `fotos`,
  `ajustes`). No hay servidor salvo `api/buzon.js` (función de Vercel + Redis de
  Upstash) para los avisos que llegan desde Atajos.
- En el iPhone no hay correo → aviso, widget ni notificaciones en segundo
  plano. Eso solo existe en la APK de Android (`android/`), que se compila a
  mano con el workflow `apk.yml`.
- No montes un puente de correo en el servidor sin que el usuario lo pida
  expresamente: obliga a guardar la contraseña del correo de su empresa en un
  servidor.

## Pruebas

- `cd tests && npm install && npm test` (o `node run.js gestos` para un solo
  fichero). Usan `playwright-core` con el Chromium preinstalado y un iPhone
  emulado: UA de iPhone, `navigator.standalone = true`, tamaño del modelo y
  movimiento reducido salvo donde se pide lo contrario (`movimiento: true`).
- Nada de push con una prueba en rojo. Las pruebas usan atributos estables
  (`data-aviso`, `data-swipe`, `data-estado`, ids del armazón): si cambias el
  marcado, conserva esos ganchos.
- Los gestos táctiles van por CDP (`Input.dispatchTouchEvent`). El puente de
  Android se simula con un `window.AvisosNativo` falso en `addInitScript`.
- Ante un fallo que cuenta el usuario: reprodúcelo con una prueba antes de
  arreglarlo y comprueba después que pasa.
- `node tests/capturas.js [carpeta] [modelos] [temas] [pantallas]` saca fotos
  de cada pantalla con la barra de estado simulada encima. Revísalas en claro y
  oscuro a 375, 393, 402 y 430 px antes de dar por bueno un cambio visual:
  que el + esté centrado, que la lente caiga bajo su pestaña, que nada se corte
  y que no haya errores de consola. Chromium sin pantalla no pinta bien
  `backdrop-filter` ni la tipografía SF: el resultado final se mira en el iPhone.

## Sistema de diseño: app nativa de iPhone (iOS 26 / Liquid Glass)

Viene del proyecto Investor del mismo usuario (Preact) y aquí está hecho sin
compilar: tokens y componentes en `assets/css/app.css`, comportamiento en
`assets/js/ios.js`. Mantenerlo al tocar cualquier pantalla.

- Tiene que parecer **una app de Apple**: materiales translúcidos, esquinas
  redondeadas y concéntricas, tipografía del sistema, colores del sistema y
  movimiento con muelles. Llamativa, pero con contención.
- La interfaz es neutra y **el color lo llevan los datos y las acciones**: el
  tinte es `systemBlue` (`--tint`) y cada estado del aviso tiene su color
  (`.e-<estado>` pone `--c` y `--ct`). La tarjeta de hoy cambia de degradado
  con los datos: rojizo con vencidos, violeta-naranja con urgentes, azul si no.
- Navegación: Agenda · Hechos · **+** · Equipo · Ajustes. No hay lista de
  avisos aparte: la Agenda lleva el buscador encima y, al buscar o filtrar,
  enseña los resultados (abiertos y cerrados); `#/avisos?v=…` es un alias que
  llega a ella ya filtrada. Todo aviso abierto tiene que salir en algún grupo
  de la Agenda (por eso existe «Más adelante»). Las pantallas de primer nivel llevan título grande (34 px) que se
  recoge en la barra al bajar; las que se abren desde ellas (`atras` en la
  vista) llevan el título pequeño en la barra y botón de volver
  (`data-vista="apilada"`). En los formularios no hay barra de pestañas.
- **Barra de estado**: `apple-mobile-web-app-status-bar-style` en `default`,
  nunca `black-translucent` (hora y batería en blanco, ilegibles en claro).
  `theme-color` lo pone `Ios.barraEstado()` según el tema de la app, sin
  `media`, y se oscurece a `#b6b6b9` con la hoja abierta en modo claro. El
  borde de arriba de la página es `--bg` liso y el fondo ambiental entra con
  una máscara en 150 px para que no se vea la unión.
- **Esquinas concéntricas** de la barra de pestañas: el radio de la pantalla
  se deduce del modelo (`RADIOS` en `ios.js`), solo con la app instalada.
  Margen igual por los lados y por abajo = max(12, R − alto/2); radio = R −
  margen; lo de dentro, radio − separación.
- `backdrop-filter` solo en capas flotantes (barras, hoja, aviso, botones
  redondos); las tarjetas son translúcidas sin desenfoque. Hay un `@supports`
  con fondos opacos. Las filas que se deslizan son opacas (`--card-solid`) para
  que no se transparente la acción de debajo.
- Componentes: listas agrupadas con separador que empieza en el texto
  (`.grupo`, `.fila`, helpers `fila()` y `bloque()` en `views.js`), filas de
  aviso en tres líneas (título y hora; cliente; estado, referencia y técnico),
  segmentados en cápsula con una pieza que se desliza, hoja con asa que se
  cierra arrastrando la cabecera más de 120 px, aviso flotante arriba en
  cápsula de cristal. Inputs de 16 px o más para que iOS no haga zoom.
- Movimiento: muelles con `linear()` (`--spring-smooth` sin rebote para hojas y
  títulos, `--spring` 4 %, `--spring-slide` 8 % para lente y segmentados,
  `--spring-bounce` 15 % al soltar). Pulsar es inmediato y soltar va con
  muelle. Luz al tocar, bloques que aparecen una vez al entrar en pantalla
  (atributo `data-reveal`, solo al cambiar de ruta: si se repinta la misma, no
  se anima) y cifras que cuentan. Todo se apaga con `prefers-reduced-motion`.
- Lo que una web **no** puede imitar, y no se promete: la refracción real del
  cristal, el radio exacto de la pantalla, la vibración antes de iOS 18 (se usa
  un `<input switch>` invisible) y volver deslizando desde el borde.

## Fallos ya resueltos (no volver a meterlos)

- Cada correo entraba dos veces: varios disparadores a la vez. `correo.js`
  serializa las pasadas (`enCurso` / `repetir`).
- La coma decimal: horas y duración son `type="text" inputmode="decimal"`, no
  `type="number"`.
- `[hidden]{display:none !important}` es global porque algunas clases con
  `display` lo anulaban.
- En el iPhone las descargas no llegan a ningún sitio con la app instalada:
  los archivos salen por `navigator.share({files})`.
- 2.1.0: página de una versión con `.js` de otra. El service worker guardaba lo
  que le daba la caché HTTP del navegador, y Vercel dejaba guardar `assets/`
  una hora: dos versiones seguidas se mezclaban. Ahora el service worker pide
  todo con `cache: 'reload'` y `vercel.json` pone `no-cache` en `assets/` (los
  dos hacen falta: lo prueba `tests/actualizar.test.js`). No subas esa caché.
- 2.1.2: barra de pestañas subida al abrir la app y que «se corregía sola».
  Es WebKit 301108 (iOS 26): con la app instalada, iOS a veces da a la web una
  ventana más corta que la pantalla; la franja de abajo queda fuera de la web
  y no se puede pintar. Lo dispara la barra de estado `black-translucent`, e
  iOS la lee solo al instalar: quien instaló antes de la 2.0 la conserva.
  `Ios.vigilarVentana()` lo detecta, quita y pone `viewport-fit=cover` para
  que WebKit vuelva a medir y, si sigue corta, pega la barra abajo
  (`.vp-corta`). Ajustes enseña la barra de estado y la ventana que ve el
  iPhone. Lo simula `tests/ventana.test.js` (márgenes seguros por CDP).
- El estado de los workflows que devuelve la API de GitHub puede ir con
  retraso. Para saber si una APK está bien, bájala y mira su `APP_VERSION`.
