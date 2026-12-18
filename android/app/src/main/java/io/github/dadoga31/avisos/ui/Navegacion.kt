package io.github.dadoga31.avisos.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Reglas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant

/** Lo que se acaba de cerrar: el texto de la celebración y cómo estaba el aviso, para deshacer. */
private class Cerrado(val detalle: String, val antes: Aviso)

/**
 * Rutas: hoy, avisos, resumen y mas (con la barra de abajo); equipo y correo
 * (desde «Más»); aviso/{id}, nuevo y editar/{id} (suben desde abajo);
 * redactar/{id}/{modo} y escribir (correo).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppAvisos(vm: AvisosVM, rutaPedida: String?, alConsumirRuta: () -> Unit) {
    val avisos by vm.avisos.collectAsStateWithLifecycle()
    val tecnicos by vm.tecnicos.collectAsStateWithLifecycle()
    val ajustes by vm.ajustes.collectAsStateWithLifecycle()
    val ahora by vm.ahora.collectAsStateWithLifecycle()
    val cargado by vm.cargado.collectAsStateWithLifecycle()
    val actualizacion by vm.actualizacion.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val contexto = LocalContext.current
    val entrada by nav.currentBackStackEntryAsState()
    val seccion = Seccion.de(entrada?.destination?.route)
    val hoy = ahora.toLocalDate()

    /* Con qué se abre «Avisos»: desde «Hoy» puede llegar con el buscador o ya filtrada. */
    var filtroAvisos by remember { mutableStateOf(FiltroAvisos()) }
    var peticiones by remember { mutableIntStateOf(0) }
    /* El aviso que se está cerrando (hoja de cierre) y el que se acaba de cerrar (celebración). */
    var cerrando by rememberSaveable { mutableStateOf<String?>(null) }
    var cerrado by remember { mutableStateOf<Cerrado?>(null) }

    fun irASeccion(s: Seccion) = nav.navigate(s.ruta) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    LaunchedEffect(rutaPedida) {
        when (rutaPedida) {
            null -> return@LaunchedEffect
            "nuevo" -> nav.navigate("nuevo")
            else -> if (rutaPedida.startsWith("aviso/")) nav.navigate(rutaPedida)
            else Seccion.deEnlace(rutaPedida)?.let { irASeccion(it) }
        }
        alConsumirRuta()
    }

    LaunchedEffect(Unit) { vm.mensajes.collect { snackbar.showSnackbar(it) } }

    /** El aviso de abajo con «Deshacer»: si no se toca, [siNo] (borrar del todo, al cancelar). */
    fun deshacible(texto: String, antes: Aviso, siNo: () -> Unit = {}) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(texto, "Deshacer", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.restaurar(antes) else siNo()
        }
    }

    /* Cambiar de estado siempre se puede deshacer. Deslizar del todo es «hecho»
       sin pasar por la hoja: se apuntan las horas del cronómetro. */
    fun cambiar(a: Aviso, e: Estado) {
        if (e == Estado.RESUELTO && a.abierto) {
            val horas = Reglas.horasTrabajadas(a, Instant.now())
            vm.cerrar(a.id, horas, "") { antes ->
                deshacible(listOfNotNull("${antes.ref} · Hecho", horasCuartos(horas).takeIf { horas > 0 }).joinToString(" · "), antes)
            }
        } else vm.cambiarEstado(a.id, e) { antes -> deshacible("${antes.ref} · ${e.nombre}", antes) }
    }

    /* Cancelar: se cancela ya (desaparece de la lista) y se borra cuando se va
       el aviso de abajo, salvo que se toque «Deshacer». */
    fun cancelarYBorrar(a: Aviso) {
        vm.cambiarEstado(a.id, Estado.CANCELADO) { antes -> deshacible("${antes.ref} cancelado y borrado", antes) { vm.borrar(antes.id) } }
    }

    /* «Me lo quedo»: el aviso que llegó por correo pasa a ser mío. */
    fun quedar(a: Aviso) = vm.quedar(a.id) { antes -> deshacible("${antes.ref} · Es tuyo", antes) }

    /* Cómo va el buzón, para el punto de «Hoy»: se mira al minuto. */
    val correo by produceState<Boolean?>(null, ahora) {
        value = withContext(Dispatchers.IO) {
            runCatching { leerEstado(contexto) }.getOrNull()?.takeIf { it.configurada }?.let { it.error.isEmpty() }
        }
    }

    /* Fotos: la cámara y la galería se piden desde la ficha y desde la hoja de
       cierre, así que viven aquí arriba y recuerdan para qué aviso son. */
    var fotoPara by rememberSaveable { mutableStateOf<String?>(null) }
    var temporal by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = temporal
        val id = fotoPara
        if (ok && u != null && id != null) vm.anadirFoto(id, u, deCamara = true)
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        val id = fotoPara
        if (u != null && id != null) vm.anadirFoto(id, u, deCamara = false)
    }

    fun hacerFoto(id: String) {
        val f = File(contexto.cacheDir, "camara/foto-${System.currentTimeMillis()}.jpg")
        f.parentFile?.mkdirs()
        val u = FileProvider.getUriForFile(contexto, contexto.packageName + ".archivos", f)
        fotoPara = id
        temporal = u
        try { camara.launch(u) } catch (_: ActivityNotFoundException) {
            Toast.makeText(contexto, "No hay app de cámara", Toast.LENGTH_SHORT).show()
        }
    }

    fun elegirFoto(id: String) {
        fotoPara = id
        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val acciones = AccionesAgenda(
        abrir = { nav.navigate("aviso/$it") },
        nuevo = { nav.navigate("nuevo") },
        cambiarEstado = ::cambiar,
        hecho = { cerrando = it.id },
        quedar = ::quedar,
        responder = { nav.navigate("redactar/${it.id}/responder") },
        llamar = { llamar(contexto, it) },
        irA = { mapa(contexto, it) },
        ejemplo = { vm.datosDeEjemplo() },
        ocultarPista = { vm.cambiarAjustes { it.copy(pistaGestos = false) } },
        correo = { nav.navigate("correo") },
        actualizar = { vm.actualizar() },
        cancelar = ::cancelarYBorrar,
        verAvisos = { f ->
            peticiones++
            filtroAvisos = f.copy(peticion = peticiones)
            irASeccion(Seccion.AVISOS)
        }
    )

    /** Responder, reenviar o escribir un correo nuevo ([a] null). */
    @Composable
    fun Escribir(a: Aviso?, reenvio: Boolean) {
        var cuenta by remember { mutableStateOf<io.github.dadoga31.avisos.correo.Cuenta?>(null) }
        var leida by remember { mutableStateOf(false) }
        var firma by remember { mutableStateOf<String?>(null) }
        var enviando by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var extras by remember { mutableStateOf(listOf<io.github.dadoga31.avisos.correo.AdjuntoEnvio>()) }
        val adjuntar = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            scope.launch {
                val nuevos = withContext(Dispatchers.IO) { uris.mapNotNull { copiarParaEnviar(contexto, it) } }
                extras = extras + nuevos
            }
        }
        /* Se vuelve a leer al volver de Más → Correo. */
        androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
            val trabajo = scope.launch {
                val (c, f) = withContext(Dispatchers.IO) {
                    runCatching { io.github.dadoga31.avisos.correo.Cuenta.cargar(contexto) }.getOrNull() to
                        io.github.dadoga31.avisos.correo.Firma.leer(contexto)
                }
                cuenta = c; firma = f; leida = true
            }
            onPauseOrDispose { trabajo.cancel() }
        }
        if (!leida) return
        val contactos = remember(avisos) {
            avisos.filter { it.cliente.contacto.contains('@') }.sortedByDescending { it.creado }
                .map { it.cliente.nombre to it.cliente.contacto }.distinctBy { it.second.lowercase() }
        }
        RedactarPantalla(
            a, reenvio, hoy, firma, cuenta?.envioValido() == true,
            /* Con IMAP lo enviado ya queda en «Enviados»: la copia oculta sobraría. */
            copiaInicial = cuenta?.let { it.copiaParaMi && !it.esImap() } ?: false,
            fichero = { File(contexto.filesDir, it.ruta) },
            enviando = enviando, error = error,
            alEnviar = { envio, nota ->
                enviando = true; error = null
                vm.enviarCorreo(a?.id, envio, nota) { fallo ->
                    enviando = false
                    if (fallo == null) {
                        extras.forEach { it.fichero.delete() }
                        nav.popBackStack()
                        scope.launch {
                            snackbar.showSnackbar(
                                when {
                                    a == null -> "Correo enviado a ${envio.para.joinToString()}"
                                    reenvio -> "Reenviado a ${envio.para.joinToString()}"
                                    else -> "Respuesta enviada"
                                }
                            )
                        }
                    } else error = fallo
                }
            },
            alCerrar = { extras.forEach { it.fichero.delete() }; nav.popBackStack() },
            alConfigurar = { nav.navigate("correo") },
            extras = extras,
            alAdjuntar = { adjuntar.launch(arrayOf("*/*")) },
            alQuitarExtra = { x -> x.fichero.delete(); extras = extras - x },
            contactos = contactos
        )
    }

    Box(Modifier.fillMaxSize()) {
        MarcoSeccion(
            actual = seccion ?: Seccion.HOY,
            alIr = {
                if (it == Seccion.AVISOS) filtroAvisos = FiltroAvisos()
                irASeccion(it)
            },
            alNuevo = { nav.navigate("nuevo") },
            snackbar = snackbar,
            mostrarMenu = seccion != null,
            alNuevoCorreo = { nav.navigate("escribir") },
            enCurso = remember(avisos) { Reglas.enCurso(avisos).firstOrNull() },
            ahora = ahora,
            alAbrirEnCurso = { nav.navigate("aviso/$it") }
        ) {
            NavHost(
                nav, startDestination = Seccion.HOY.ruta,
                /* Entre secciones: fundido con un zoom mínimo. */
                enterTransition = { fadeIn(tween(240)) + scaleIn(tween(320), initialScale = 0.985f) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(240)) + scaleIn(tween(320), initialScale = 0.985f) },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                destino(Seccion.HOY.ruta) { HoyPantalla(avisos, tecnicos, ajustes, ahora, acciones, correo = correo, actualizacion = actualizacion) }
                destino(Seccion.AVISOS.ruta) { AvisosPantalla(avisos, tecnicos, ahora, acciones, inicial = filtroAvisos) }
                destino(Seccion.RESUMEN.ruta) { ResumenPantalla(avisos, ahora) { nav.navigate("aviso/$it") } }
                destino(Seccion.MAS.ruta) {
                    val buzon by produceState<EstadoBuzon?>(null, ahora) {
                        value = withContext(Dispatchers.IO) { runCatching { leerEstado(contexto) }.getOrNull() }
                    }
                    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                        uri?.let { vm.exportar(it) }
                    }
                    val recuperar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        uri?.let { vm.importar(it) }
                    }
                    MasPantalla(
                        ajustes, avisos, tecnicos, buzon,
                        AccionesAjustes(
                            cambiar = { vm.cambiarAjustes(it) },
                            abrirCorreo = { nav.navigate("correo") },
                            abrirEquipo = { nav.navigate("equipo") },
                            guardarCopia = { guardar.launch("avisos-$hoy.json") },
                            recuperarCopia = { recuperar.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                            ejemplo = { vm.datosDeEjemplo(); irASeccion(Seccion.HOY) },
                            borrarTodo = { vm.borrarTodos() },
                            buscarActualizacion = { vm.buscarActualizacion(forzar = true, avisarSiNo = true) },
                            actualizar = { vm.actualizar() }
                        ),
                        actualizacion = actualizacion
                    )
                }
                destino("equipo", entrar = entrarLado, salir = salirLado) {
                    EquipoPantalla(
                        avisos, tecnicos, ahora,
                        alAbrir = { nav.navigate("aviso/$it") },
                        alLlamar = { llamar(contexto, it) },
                        alGuardar = { n, t, id -> vm.guardarTecnico(n, t, id) },
                        alBorrar = { vm.borrarTecnico(it) },
                        alVolver = { nav.popBackStack() }
                    )
                }
                /* La ficha sube desde abajo mientras la pantalla de detrás se aleja. */
                destino("aviso/{id}", entrar = entrarAbajo, salir = salirAbajo) { e ->
                    val id = e.arguments?.getString("id")
                    val actual = avisos.firstOrNull { it.id == id }
                    /* Mientras la ficha sale (al borrar), se sigue pintando con el último
                       aviso que tuvo, en vez de quedarse en blanco. */
                    val ultimo = remember { arrayOfNulls<Aviso>(1) }
                    if (actual != null) ultimo[0] = actual
                    val a = actual ?: ultimo[0]
                    /* Si el aviso ya no existe, se vuelve atrás solo si la ficha es la
                       pantalla de delante: si ya está saliendo, volver otra vez se
                       llevaba la pantalla de detrás y la app se quedaba en blanco
                       (fallo de la 3.6.0). */
                    if (actual == null && cargado) LaunchedEffect(Unit) {
                        if (nav.currentBackStackEntry?.id == e.id) nav.popBackStack()
                    }
                    if (a != null) {
                        FichaPantalla(
                            a, tecnicos, ahora,
                            AccionesFicha(
                                volver = { nav.popBackStack() },
                                editar = { nav.navigate("editar/${a.id}") },
                                estado = { cambiar(a, it) },
                                hecho = { cerrando = a.id },
                                quedar = { quedar(a) },
                                descartar = { cancelarYBorrar(a) },
                                horas = { vm.sumarHoras(a.id, it) },
                                nota = { vm.anadirNota(a.id, it) },
                                borrarNota = { vm.borrarNota(a.id, it) },
                                fecha = { f, h -> vm.guardar(a.copy(fecha = f, hora = h)) },
                                asignar = { vm.guardar(a.copy(asignadoA = it)) },
                                duplicar = { vm.duplicar(a.id) { c -> nav.navigate("editar/${c.id}") } },
                                borrar = { vm.borrar(a.id); nav.popBackStack() },
                                llamar = { llamar(contexto, it) },
                                whatsapp = { whatsapp(contexto, it) },
                                irA = { mapa(contexto, it) },
                                abrirAdjunto = { abrirAdjunto(contexto, it) },
                                borrarAdjunto = { vm.borrarAdjunto(a.id, it.id) },
                                camara = { hacerFoto(a.id) },
                                galeria = { elegirFoto(a.id) },
                                responder = { nav.navigate("redactar/${a.id}/responder") },
                                reenviar = { nav.navigate("redactar/${a.id}/reenviar") }
                            )
                        )
                    }
                }
                destino("redactar/{id}/{modo}", entrar = entrarLado, salir = salirLado) { e ->
                    val id = e.arguments?.getString("id")
                    val a = avisos.firstOrNull { it.id == id }
                    if (a != null) Escribir(a, e.arguments?.getString("modo") == "reenviar")
                }
                destino("escribir", entrar = entrarAbajo, salir = salirAbajo) { Escribir(null, false) }
                destino("correo", entrar = entrarLado, salir = salirLado) { CorreoRuta(vm, ajustes.correoIgnorados) { nav.popBackStack() } }
                destino("nuevo", entrar = entrarAbajo, salir = salirAbajo) {
                    val inicial = remember { vm.nuevo() }
                    FormularioPantalla(
                        inicial, esNuevo = true, tecnicos = tecnicos, clientes = Reglas.clientesConocidos(avisos), hoy = hoy,
                        ref = remember { Reglas.siguienteRef(ajustes.prefijoRef, ajustes.contadorRef, avisos).first },
                        alGuardar = { a ->
                            vm.guardar(a) { g ->
                                nav.popBackStack()
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    val r = snackbar.showSnackbar("Aviso creado · ${g.ref}", "Ver", duration = SnackbarDuration.Short)
                                    if (r == SnackbarResult.ActionPerformed) nav.navigate("aviso/${g.id}")
                                }
                            }
                        },
                        alCerrar = { nav.popBackStack() }
                    )
                }
                destino("editar/{id}", entrar = entrarAbajo, salir = salirAbajo) { e ->
                    val id = e.arguments?.getString("id")
                    val inicial = remember(id, cargado) { avisos.firstOrNull { it.id == id } }
                    if (inicial != null) {
                        FormularioPantalla(
                            inicial, esNuevo = false, tecnicos = tecnicos, clientes = Reglas.clientesConocidos(avisos), hoy = hoy,
                            alGuardar = { a -> vm.guardar(a) { nav.popBackStack() } },
                            alCerrar = { nav.popBackStack() }
                        )
                    }
                }
            }
        }

        /* La hoja de cierre: horas, qué se ha hecho, foto y cerrar. */
        val paraCerrar = cerrando?.let { id -> avisos.firstOrNull { it.id == id } }
        if (cerrando != null && paraCerrar == null && cargado) LaunchedEffect(cerrando) { cerrando = null }
        if (paraCerrar != null) {
            val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { cerrando = null }, sheetState = hoja,
                containerColor = LocalColores.current.superficies.item
            ) {
                HojaCierre(
                    paraCerrar, remember(paraCerrar.id) { Instant.now() },
                    alCerrar = { horas, nota ->
                        vm.cerrar(paraCerrar.id, horas, nota) { antes ->
                            cerrado = Cerrado(listOfNotNull(antes.ref, horasCuartos(horas).takeIf { horas > 0 }).joinToString(" · "), antes)
                        }
                        /* La hoja baja mientras entra la celebración. */
                        scope.launch { try { hoja.hide() } finally { cerrando = null } }
                    },
                    alFoto = { hacerFoto(paraCerrar.id) }
                )
            }
        }

        /* Y el momento de cerrar. Al acabar, el aviso de abajo deja deshacerlo. */
        cerrado?.let { c ->
            Celebracion(c.detalle) {
                cerrado = null
                /* Si se cerró desde su ficha, ya no hay nada que hacer en ella. */
                if (nav.currentBackStackEntry?.destination?.route == "aviso/{id}" &&
                    nav.currentBackStackEntry?.arguments?.getString("id") == c.antes.id
                ) nav.popBackStack()
                deshacible("${c.antes.ref} · Hecho", c.antes)
            }
        }
    }
}

private typealias Entrar = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?
private typealias Salir = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?

private val entrarLado: Entrar = { slideInHorizontally(Muelles.suave()) { it / 3 } + fadeIn(tween(220)) }
private val salirLado: Salir = { slideOutHorizontally(Muelles.suave()) { it / 3 } + fadeOut(tween(180)) }

/* La ficha y el formulario suben enteros desde abajo, como una hoja. */
private val entrarAbajo: Entrar = { slideInVertically(Muelles.suave()) { it } + fadeIn(tween(140)) }
private val salirAbajo: Salir = { slideOutVertically(tween(280)) { it } + fadeOut(tween(240)) }

/* Las pantallas que suben desde abajo: la de detrás se aleja un poco mientras tanto. */
private val HOJAS = setOf("aviso/{id}", "nuevo", "editar/{id}", "escribir")
private val alFondo: Salir = {
    if (targetState.destination.route in HOJAS) scaleOut(tween(380), targetScale = 0.94f) + fadeOut(tween(380), targetAlpha = 0.35f) else null
}
private val delFondo: Entrar = {
    if (initialState.destination.route in HOJAS) scaleIn(tween(320), initialScale = 0.94f) + fadeIn(tween(320), initialAlpha = 0.35f) else null
}

/**
 * Un destino de la navegación que apunta el momento en que se abrió (para la
 * entrada escalonada). [salir] es la salida al volver atrás.
 */
private fun NavGraphBuilder.destino(
    ruta: String,
    entrar: Entrar? = null,
    salir: Salir? = null,
    contenido: @Composable (NavBackStackEntry) -> Unit
) = composable(ruta, enterTransition = entrar, exitTransition = alFondo, popEnterTransition = delFondo, popExitTransition = salir) { e ->
    val inicio = remember { System.currentTimeMillis() }
    CompositionLocalProvider(LocalInicioPantalla provides inicio) { contenido(e) }
}

/** Abre un adjunto con la app que el usuario tenga para ese tipo (visor de PDF, galería…). */
fun abrirAdjunto(contexto: Context, adj: io.github.dadoga31.avisos.datos.Adjunto) {
    val f = java.io.File(contexto.filesDir, adj.ruta)
    if (!f.exists()) {
        Toast.makeText(contexto, "El archivo ya no está en el móvil", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = androidx.core.content.FileProvider.getUriForFile(contexto, contexto.packageName + ".archivos", f)
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, adj.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    abrir(contexto, Intent.createChooser(i, adj.nombre).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "No hay ninguna app para abrir este archivo")
}

private fun abrir(contexto: Context, intent: Intent, error: String) {
    try {
        contexto.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(contexto, error, Toast.LENGTH_SHORT).show()
    }
}

fun llamar(contexto: Context, tel: String) {
    if (tel.isBlank()) return
    abrir(contexto, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + tel.filter { it.isDigit() || it == '+' })), "No hay app de teléfono")
}

fun whatsapp(contexto: Context, tel: String) {
    if (tel.isBlank()) return
    abrir(contexto, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + Reglas.telefonoWhatsApp(tel))), "No se pudo abrir WhatsApp")
}

fun mapa(contexto: Context, direccion: String) {
    if (direccion.isBlank()) return
    abrir(contexto, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(direccion))), "No hay app de mapas")
}
