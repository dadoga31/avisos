package io.github.dadoga31.avisos.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.BuildConfig
import io.github.dadoga31.avisos.EstadoActualizacion
import io.github.dadoga31.avisos.datos.Ajustes
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tema
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// ---------------------------------------------------------------- Resumen

/**
 * Lo que se ha cerrado: las horas del periodo en grande y cómo van frente al
 * periodo anterior, una barra por día (o por mes) con la de hoy en naranja, y
 * la lista de lo cerrado por días.
 */
@Composable
fun ResumenPantalla(
    avisos: List<Aviso>,
    ahora: LocalDateTime,
    alAbrir: (String) -> Unit
) {
    val hoy = ahora.toLocalDate()
    val zona = ZoneId.systemDefault()
    val s = LocalColores.current.superficies
    var periodo by remember { mutableStateOf(Reglas.Periodo.SEMANA) }
    val panel = remember(avisos, periodo, hoy) { Reglas.panel(avisos, periodo, hoy, zona) }
    val porDia = panel.cerrados.groupBy { Reglas.diaDe(it.cerrado, zona) }
    val (nombre, anterior) = when (periodo) {
        Reglas.Periodo.SEMANA -> "en los últimos 7 días" to "los 7 días anteriores"
        Reglas.Periodo.MES -> "en los últimos 30 días" to "los 30 días anteriores"
        Reglas.Periodo.ANO -> "en los últimos 12 meses" to "el año anterior"
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = EspacioMenu)) {
        item(key = "cabecera") { CabeceraPantalla("Resumen", "Lo que has cerrado") }
        item(key = "periodo") {
            Segmentado(
                listOf("7 días", "30 días", "Año"), periodo.ordinal, { periodo = Reglas.Periodo.entries[it] },
                Modifier.padding(start = 16.dp, top = 10.dp), ancho = 92.dp
            )
        }
        item(key = "cifra") {
            Column(Modifier.padding(start = Margen, end = Margen, top = 22.dp).entrada(0)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        Reglas.horas(panel.horas).removeSuffix(" h"),
                        style = letra(68, FontWeight.Bold, 70, -2.5, cifras = true), maxLines = 1
                    )
                    Text("h", Modifier.padding(start = 8.dp, bottom = 10.dp), style = letra(26, FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    (when (panel.resueltos) { 0 -> "Ningún aviso cerrado"; 1 -> "1 aviso cerrado"; else -> "${panel.resueltos} avisos cerrados" }) + " $nombre",
                    Modifier.padding(top = 2.dp), style = letra(16, FontWeight.Medium, 22), color = MaterialTheme.colorScheme.onSurface
                )
                val dif = panel.horas - panel.horasAntes
                Text(
                    when {
                        dif > 0.05 -> Reglas.horas(dif) + " más que $anterior"
                        dif < -0.05 -> Reglas.horas(-dif) + " menos que $anterior"
                        else -> "Igual que $anterior"
                    },
                    Modifier.padding(top = 2.dp), style = letra(14.5, FontWeight.Normal, 20, cifras = true),
                    color = if (dif > 0.05) s.ok else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "barras-$periodo") { Barras(panel.barras, Modifier.padding(top = 18.dp).entrada(1)) }
        if (panel.resueltos > 0) {
            item(key = "media") {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).entrada(2), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatoGrande(Reglas.horas(panel.porAviso), "de media por aviso", Modifier.weight(1f))
                    DatoGrande("${panel.cancelados}", if (panel.cancelados == 1) "cancelado" else "cancelados", Modifier.weight(1f))
                }
            }
        }
        if (panel.cerrados.isEmpty()) {
            item(key = "vacio") {
                Text(
                    if (avisos.none { !it.abierto }) "Aquí irán los avisos que des por hechos." else "Nada cerrado en este periodo.",
                    Modifier.fillMaxWidth().padding(start = Margen, end = Margen, top = 28.dp),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        porDia.forEach { (dia, avs) ->
            item(key = "dia-$dia") {
                CabeceraDato(
                    when (dia) {
                        null -> "Sin fecha"
                        hoy -> "Cerrados hoy"
                        else -> Reglas.dia(dia.toString(), hoy).ifEmpty { dia.toString() }
                    },
                    extra = if (avs.any { it.horas > 0 }) Reglas.horas(avs.sumOf { it.horas }) else ""
                )
            }
            itemsIndexed(avs, key = { _, a -> a.id }) { i, a ->
                FilaAviso(a, "", detalle = listOf(a.cliente.nombre, a.ref).filter { it.isNotBlank() }.joinToString(" · "), separador = i > 0) { alAbrir(a.id) }
            }
        }
    }
}

@Composable
private fun DatoGrande(valor: String, nombre: String, modifier: Modifier) {
    Column(modifier.tarjeta(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(valor, style = letra(24, FontWeight.SemiBold, 28, -0.4, cifras = true), maxLines = 1)
        Text(nombre, style = letra(14, FontWeight.Normal, 19), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Barras que crecen desde abajo una tras otra; la de hoy (o este mes), en naranja. */
@Composable
private fun Barras(barras: List<Reglas.Barra>, modifier: Modifier) {
    val s = LocalColores.current.superficies
    val max = maxOf(barras.maxOf { it.horas }, 1.0)
    val finas = barras.size > 12
    val mov = LocalMovimiento.current
    Row(
        modifier.fillMaxWidth().height(176.dp).padding(horizontal = Margen),
        horizontalArrangement = Arrangement.spacedBy(if (finas) 3.dp else 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        barras.forEachIndexed { n, b ->
            val p = remember(barras) { Animatable(if (mov) 0f else 1f) }
            LaunchedEffect(barras) { if (mov) p.animateTo(1f, tween(600, delayMillis = 80 + n * (if (finas) 12 else 50), easing = FastOutSlowInEasing)) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                if (!finas && b.horas > 0) {
                    Text(
                        Reglas.horas(b.horas).removeSuffix(" h"), style = letra(12.5, FontWeight.Medium, 16, cifras = true), maxLines = 1,
                        color = if (b.actual) s.acentoTexto else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val alto = maxOf(6f, (116 * b.horas / max).toFloat())
                Box(
                    Modifier.padding(top = 6.dp).widthIn(max = 34.dp).fillMaxWidth().height(alto.dp)
                        .graphicsLayer { scaleY = p.value; transformOrigin = TransformOrigin(0.5f, 1f) }
                        .clip(RoundedCornerShape(if (finas) 3.dp else 10.dp))
                        .background(
                            when {
                                b.actual -> RedOrange
                                b.horas > 0 -> MaterialTheme.colorScheme.onSurface
                                else -> s.segmento
                            }
                        )
                )
                Text(
                    if (!finas || n % 5 == 4 || b.actual) b.etiqueta else "", Modifier.padding(top = 8.dp), maxLines = 1,
                    style = letra(if (finas) 11 else 13, if (b.actual) FontWeight.SemiBold else FontWeight.Medium, 16, cifras = true),
                    color = if (b.actual) MaterialTheme.colorScheme.onSurface else s.tenue
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Equipo

/** Cada técnico con lo que tiene pendiente (lo vencido, en naranja) y lo siguiente que le toca. */
@Composable
fun EquipoPantalla(
    avisos: List<Aviso>,
    tecnicos: List<Tecnico>,
    ahora: LocalDateTime,
    alAbrir: (String) -> Unit,
    alLlamar: (String) -> Unit,
    alGuardar: (String, String, String?) -> Unit,
    alBorrar: (String) -> Unit,
    nuevoAbierto: Boolean = false,
    alCerrarNuevo: () -> Unit = {},
    alVolver: () -> Unit = {}
) {
    val hoy = ahora.toLocalDate()
    var editando by remember { mutableStateOf<Tecnico?>(null) }
    var nuevo by remember { mutableStateOf(nuevoAbierto) }
    val abiertos = avisos.filter { it.abierto }
    val sinAsignar = abiertos.filter { it.asignadoA.isEmpty() }.sortedWith(Reglas.porFecha)

    LazyColumn(Modifier.fillMaxSize().fondoPagina(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "barra") { BarraPantalla("Equipo", alVolver) { BotonRedondo(Icons.Rounded.PersonAdd, "Añadir técnico", { nuevo = true }) } }
        item(key = "cifra") {
            Column(Modifier.padding(start = Margen, end = Margen, top = 6.dp, bottom = 16.dp).entrada(0)) {
                Text(if (tecnicos.size == 1) "1 técnico" else "${tecnicos.size} técnicos", style = MaterialTheme.typography.headlineLarge)
                Text(
                    when (abiertos.size) { 0 -> "Ningún aviso pendiente"; 1 -> "1 aviso pendiente"; else -> "${abiertos.size} avisos pendientes" },
                    Modifier.padding(top = 2.dp), style = letra(15, FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        itemsIndexed(tecnicos, key = { _, t -> t.id }) { i, t ->
            val suyos = abiertos.filter { it.asignadoA == t.id }.sortedWith(Reglas.porFecha)
            TarjetaTecnico(
                t, suyos, hoy, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp).entrada(1 + i),
                alEditar = { editando = t }, alLlamar = alLlamar, alAbrir = alAbrir
            )
        }
        if (sinAsignar.isNotEmpty()) {
            item(key = "cab-sin") { CabeceraDato(if (sinAsignar.size == 1) "1 aviso sin técnico" else "${sinAsignar.size} avisos sin técnico") }
            itemsIndexed(sinAsignar, key = { _, a -> "s-" + a.id }) { i, a ->
                FilaAviso(a, a.hora, dia = if (a.fecha == hoy.toString()) "" else Reglas.dia(a.fecha, hoy), separador = i > 0, alerta = Reglas.vencido(a, hoy), vacio = "Sin fecha") { alAbrir(a.id) }
            }
        }
    }

    editando?.let { t ->
        DialogoTecnico(
            "Técnico", t.nombre, t.telefono, puedeBorrar = t.id != Tecnico.YO,
            alGuardar = { n, tel -> alGuardar(n, tel, t.id) }, alBorrar = { alBorrar(t.id) }, alCerrar = { editando = null }
        )
    }
    if (nuevo) {
        DialogoTecnico(
            "Nuevo técnico", "", "", puedeBorrar = false,
            alGuardar = { n, tel -> alGuardar(n, tel, null) }, alBorrar = {}, alCerrar = { nuevo = false; alCerrarNuevo() }
        )
    }
}

@Composable
private fun TarjetaTecnico(
    t: Tecnico, suyos: List<Aviso>, hoy: LocalDate, modifier: Modifier,
    alEditar: () -> Unit, alLlamar: (String) -> Unit, alAbrir: (String) -> Unit
) {
    val s = LocalColores.current.superficies
    val vencidos = suyos.count { Reglas.vencido(it, hoy) }
    val siguiente = suyos.firstOrNull()
    val i = remember { MutableInteractionSource() }
    Column(
        modifier.fillMaxWidth().presionable(i, 0.985f).tarjeta(RoundedCornerShape(24.dp))
            .clickable(i, LocalIndication.current, onClickLabel = "Editar técnico", onClick = alEditar).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(t, 48)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(t.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (t.id == Tecnico.YO) "Este móvil" else t.telefono.ifBlank { "Sin teléfono" },
                    style = letra(14, FontWeight.Normal, 19, cifras = true), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
            if (t.telefono.isNotBlank()) BotonRedondo(Icons.Rounded.Call, "Llamar a ${t.nombre}", { alLlamar(t.telefono) }, relleno = s.relieve)
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Etiqueta(when (suyos.size) { 0 -> "Nada pendiente"; 1 -> "1 pendiente"; else -> "${suyos.size} pendientes" })
            if (vencidos > 0) Etiqueta(if (vencidos == 1) "1 vencido" else "$vencidos vencidos", tinta = s.acentoTexto, fondo = s.tinte)
        }
        if (siguiente != null) {
            Row(
                Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(s.relieve)
                    .clickable(role = Role.Button, onClickLabel = "Abrir el aviso") { alAbrir(siguiente.id) }.heightIn(min = 52.dp).padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        "Siguiente · " + Reglas.cuando(siguiente, hoy).ifBlank { "sin fecha" }, style = letra(13, FontWeight.Medium, 17, cifras = true),
                        color = if (Reglas.vencido(siguiente, hoy)) s.acentoTexto else s.tenue, maxLines = 1
                    )
                    Text(siguiente.titulo, style = letra(15, FontWeight.Medium, 20), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = s.tenue)
            }
        }
    }
}

// ---------------------------------------------------------------- Más

class AccionesAjustes(
    val cambiar: ((Ajustes) -> Ajustes) -> Unit = {},
    val abrirCorreo: () -> Unit = {},
    val abrirEquipo: () -> Unit = {},
    val guardarCopia: () -> Unit = {},
    val recuperarCopia: () -> Unit = {},
    val ejemplo: () -> Unit = {},
    val borrarTodo: () -> Unit = {},
    val buscarActualizacion: () -> Unit = {},
    val actualizar: () -> Unit = {}
)

/** Todo lo que no es trabajo del día: apariencia, equipo, correo, recordatorios, copia y versión. */
@Composable
fun MasPantalla(
    ajustes: Ajustes, avisos: List<Aviso>, tecnicos: List<Tecnico>, correo: EstadoBuzon?, acciones: AccionesAjustes, ahora: Instant = Instant.now(),
    actualizacion: EstadoActualizacion = EstadoActualizacion.Nada
) {
    var prefijo by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }
    var antelacion by remember { mutableStateOf(false) }
    val (siguiente, _) = Reglas.siguienteRef(ajustes.prefijoRef, ajustes.contadorRef, avisos)
    val s = LocalColores.current.superficies

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CabeceraPantalla("Más", "Avisos " + BuildConfig.VERSION_NAME)
        if (actualizacion !is EstadoActualizacion.Nada) {
            FranjaActualizacion(actualizacion, acciones.actualizar, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp))
        }

        CabeceraDato("Apariencia")
        Bloque {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tema", Modifier.weight(1f), style = letra(16, FontWeight.Medium))
                Segmentado(Tema.entries.map { if (it == Tema.AUTO) "Auto" else it.nombre }, ajustes.tema.ordinal, { n -> acciones.cambiar { it.copy(tema = Tema.entries[n]) } }, ancho = 72.dp)
            }
        }

        CabeceraDato("Trabajo")
        Bloque {
            FilaMas(Icons.Rounded.Groups, "Equipo", if (tecnicos.size == 1) "1 técnico" else "${tecnicos.size} técnicos", primera = true, alPulsar = acciones.abrirEquipo)
            FilaMas(Icons.Rounded.MailOutline, "Correo", textoCorreo(correo, ahora), alerta = correo?.let { it.configurada && it.error.isNotEmpty() } == true, alPulsar = acciones.abrirCorreo)
            FilaMas(
                Icons.Rounded.NotificationsNone, "Recordatorios",
                if (ajustes.recordatorio <= 0) "Sin recordatorio" else if (ajustes.recordatorio == 60) "1 hora antes de cada cita" else "${ajustes.recordatorio} min antes de cada cita",
                alPulsar = { antelacion = true }
            )
            FilaMas(Icons.Rounded.Tag, "Numeración", "El próximo será $siguiente", alPulsar = { prefijo = true })
            FilaMas(Icons.Rounded.Swipe, "Pista de deslizar", "Recordatorio en «Hoy»") {
                Interruptor(ajustes.pistaGestos, { v -> acciones.cambiar { it.copy(pistaGestos = v) } }, descripcion = "Pista de deslizar")
            }
        }

        CabeceraDato("Datos")
        Bloque {
            FilaMas(Icons.Rounded.Backup, "Guardar copia de seguridad", "Avisos, técnicos, notas y fotos", primera = true, alPulsar = acciones.guardarCopia)
            FilaMas(Icons.Rounded.Restore, "Recuperar una copia", "También las de la app anterior", alPulsar = acciones.recuperarCopia)
            FilaMas(Icons.Rounded.Science, "Cargar avisos de ejemplo", "Siete avisos y dos técnicos", alPulsar = acciones.ejemplo)
            FilaMas(Icons.Rounded.DeleteOutline, "Borrar todos los avisos", if (avisos.size == 1) "1 guardado en este móvil" else "${avisos.size} guardados en este móvil", peligro = true, alPulsar = { borrar = true })
        }

        CabeceraDato("Versión")
        Bloque {
            FilaMas(
                Icons.Rounded.SystemUpdate, "Avisos ${BuildConfig.VERSION_NAME}",
                if (actualizacion is EstadoActualizacion.Nada) "Toca para buscar actualizaciones" else "Hay una versión nueva arriba",
                primera = true, alPulsar = if (actualizacion is EstadoActualizacion.Nada) acciones.buscarActualizacion else acciones.actualizar
            )
        }
        Spacer(Modifier.height(EspacioMenu).navigationBarsPadding())
    }

    if (antelacion) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { antelacion = false },
            title = { Text("Recordatorio") },
            text = {
                Column {
                    listOf(0, 10, 20, 30, 60).forEach { m ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { acciones.cambiar { it.copy(recordatorio = m) }; antelacion = false }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = ajustes.recordatorio == m,
                                onClick = { acciones.cambiar { it.copy(recordatorio = m) }; antelacion = false }
                            )
                            Text(if (m == 0) "Sin recordatorio" else if (m == 60) "1 hora antes" else "$m minutos antes")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { antelacion = false }) { Text("Cerrar") } }
        )
    }
    if (prefijo) {
        DialogoTexto(
            "Numeración", "Prefijo de la referencia", ajustes.prefijoRef,
            alAceptar = { p -> acciones.cambiar { it.copy(prefijoRef = p.trim().uppercase().take(6)) } }, alCerrar = { prefijo = false }
        )
    }
    if (borrar) {
        DialogoConfirmar(
            "¿Borrar todos los avisos?", "Se borran los ${avisos.size} avisos de este móvil. Los técnicos se quedan. No se puede deshacer.",
            "Borrar todo", alAceptar = acciones.borrarTodo, alCerrar = { borrar = false }
        )
    }
}

/** Cómo va el buzón, en una línea. */
private fun textoCorreo(e: EstadoBuzon?, ahora: Instant): String {
    if (e == null || !e.configurada) return "Sin conectar: cada correo puede ser un aviso"
    if (e.error.isNotEmpty()) return "No conecta: " + e.error
    val hace = runCatching { Duration.between(Instant.parse(e.ultima), ahora).toMinutes() }.getOrNull()
    return listOfNotNull(
        e.usuario,
        when {
            !e.activo -> "conectando"
            hace == null -> if (e.imap) "escuchando" else "cada 2 min"
            hace < 1 -> "comprobado ahora"
            else -> "comprobado hace " + Reglas.minutos(hace)
        }
    ).joinToString(" · ")
}

@Composable
private fun Bloque(contenido: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().tarjeta(RoundedCornerShape(24.dp)), content = contenido)

@Composable
private fun FilaMas(
    icono: ImageVector,
    titulo: String,
    detalle: String = "",
    primera: Boolean = false,
    peligro: Boolean = false,
    alerta: Boolean = false,
    alPulsar: (() -> Unit)? = null,
    final: (@Composable () -> Unit)? = null
) {
    val s = LocalColores.current.superficies
    Row(
        Modifier.fillMaxWidth()
            .then(if (alPulsar != null) Modifier.clickable(role = Role.Button, onClick = alPulsar) else Modifier)
            .then(if (primera) Modifier else Modifier.lineaArriba(s.borde, 66.dp))
            .heightIn(min = 64.dp).padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(if (peligro || alerta) s.tinte else s.relieve), contentAlignment = Alignment.Center) {
            Icon(icono, null, Modifier.size(20.dp), tint = if (peligro || alerta) s.acentoTexto else MaterialTheme.colorScheme.onSurface)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(titulo, style = letra(16, FontWeight.Medium, 21), color = if (peligro) s.acentoTexto else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detalle.isNotEmpty()) Text(
                detalle, style = letra(14, FontWeight.Normal, 19, cifras = true), maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (alerta) s.acentoTexto else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        when {
            final != null -> final()
            alPulsar != null -> Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = s.tenue)
        }
    }
}
