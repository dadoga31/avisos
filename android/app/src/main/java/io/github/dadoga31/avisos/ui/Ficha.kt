package io.github.dadoga31.avisos.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import io.github.dadoga31.avisos.datos.Adjunto
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Prioridad
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Tecnico
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AccionesFicha(
    val volver: () -> Unit = {},
    val editar: () -> Unit = {},
    /** Cambio directo de estado (empezar, en espera, reabrir): se puede deshacer. */
    val estado: (Estado) -> Unit = {},
    /** «Hecho» y «Terminar»: abre la hoja de cierre. */
    val hecho: () -> Unit = {},
    /** «Me lo quedo»: el aviso que llegó por correo pasa a ser mío. */
    val quedar: () -> Unit = {},
    /** «Descartar»: cancelar y borrar, con Deshacer. */
    val descartar: () -> Unit = {},
    val horas: (Double) -> Unit = {},
    val nota: (String) -> Unit = {},
    val borrarNota: (String) -> Unit = {},
    val fecha: (String, String) -> Unit = { _, _ -> },
    val asignar: (String) -> Unit = {},
    val duplicar: () -> Unit = {},
    val borrar: () -> Unit = {},
    val llamar: (String) -> Unit = {},
    val whatsapp: (String) -> Unit = {},
    val irA: (String) -> Unit = {},
    val abrirAdjunto: (Adjunto) -> Unit = {},
    val borrarAdjunto: (Adjunto) -> Unit = {},
    val camara: () -> Unit = {},
    val galeria: () -> Unit = {},
    val responder: () -> Unit = {},
    val reenviar: () -> Unit = {}
)

private val HHMM = DateTimeFormatter.ofPattern("HH:mm")

private fun local(iso: String): LocalDateTime? = runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDateTime() }.getOrNull()

/**
 * La ficha sube desde abajo, como una hoja, y se lee de arriba abajo en el
 * orden en que hace falta: qué es, el correo (si vino por correo, con
 * Responder y Reenviar), el cliente con sus tres botones, los detalles, las
 * fotos y lo que ha ido pasando. Abajo, siempre a mano, lo que toca hacer:
 * Hecho y Empezar, o el cronómetro y Terminar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FichaPantalla(
    aviso: Aviso,
    tecnicos: List<Tecnico>,
    ahora: LocalDateTime,
    acciones: AccionesFicha,
    hojaEstadoAbierta: Boolean = false
) {
    val hoy = ahora.toLocalDate()
    val tecnico = tecnicos.firstOrNull { it.id == aviso.asignadoA }
    var hojaEstado by remember { mutableStateOf(hojaEstadoAbierta) }
    var menu by remember { mutableStateOf(false) }
    var pedirFecha by remember { mutableStateOf(false) }
    var pedirHora by remember { mutableStateOf<LocalDate?>(null) }
    var pedirTecnico by remember { mutableStateOf(false) }
    var confirmarBorrar by remember { mutableStateOf(false) }
    var borrarAdj by remember { mutableStateOf<Adjunto?>(null) }
    var borrarNotaId by remember { mutableStateOf<String?>(null) }
    val colores = LocalColores.current
    val s = colores.superficies
    val cristal = remember { HazeState() }
    val e = aviso.estadoE
    val deCorreo = Plantillas.deCorreo(aviso)
    val vencido = Reglas.vencido(aviso, hoy)

    Box(Modifier.fillMaxSize().fondoPagina()) {
        Column(Modifier.fillMaxSize().haze(cristal).verticalScroll(rememberScrollState()).imePadding()) {
            BarraPantalla(
                listOf(aviso.ref, e.nombre).filter { it.isNotBlank() }.joinToString(" · "), acciones.volver,
                iconoVolver = Icons.Rounded.KeyboardArrowDown
            ) {
                Box {
                    BotonRedondo(Icons.Rounded.MoreHoriz, "Más opciones", { menu = true })
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Editar") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { menu = false; acciones.editar() }
                        )
                        DropdownMenuItem(
                            text = { Text("Cambiar estado") }, leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null) },
                            onClick = { menu = false; hojaEstado = true }
                        )
                        if (!deCorreo) DropdownMenuItem(
                            text = { Text("Enviar por correo") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Forward, null) },
                            onClick = { menu = false; acciones.reenviar() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar") }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = { menu = false; acciones.duplicar() }
                        )
                        DropdownMenuItem(
                            text = { Text("Borrar") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = { menu = false; confirmarBorrar = true }
                        )
                    }
                }
            }

            Text(
                aviso.titulo.ifBlank { "(sin título)" }, Modifier.padding(start = Margen, end = Margen, top = 6.dp).semantics { heading() }.entrada(0),
                style = MaterialTheme.typography.headlineLarge
            )
            FlowRow(
                Modifier.padding(start = Margen, end = Margen, top = 14.dp).entrada(0),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ce = colores.de(e)
                FichaToque(
                    e.nombre, iconoEstado(e), if (e == Estado.EN_CURSO) TintaNaranja else ce.texto,
                    if (e == Estado.EN_CURSO) RedOrange else ce.fondo, "Cambiar estado"
                ) { hojaEstado = true }
                FichaToque(
                    when {
                        aviso.fecha.isEmpty() -> "Sin fecha"
                        else -> Reglas.dia(aviso.fecha, hoy) + if (aviso.hora.isNotEmpty()) " · ${aviso.hora}" else ""
                    },
                    Icons.Rounded.Event, if (vencido) s.acentoTexto else MaterialTheme.colorScheme.onSurface, if (vencido) s.tinte else s.relieve, "Cambiar fecha"
                ) { pedirFecha = true }
                if (aviso.prioridadE == Prioridad.URGENTE || aviso.prioridadE == Prioridad.ALTA) {
                    Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) { EtiquetaPrioridad(aviso.prioridadE) }
                }
            }

            if (deCorreo) BloqueCorreo(aviso, acciones, Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).entrada(1))
            BloqueCliente(aviso, acciones, Modifier.padding(start = 16.dp, end = 16.dp, top = if (deCorreo) 10.dp else 18.dp).entrada(2))

            if (!deCorreo && aviso.descripcion.isNotBlank()) {
                CabeceraDato("Descripción")
                Text(aviso.descripcion, Modifier.padding(horizontal = Margen), style = MaterialTheme.typography.bodyLarge)
            }

            CabeceraDato("Detalles")
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().tarjeta(RoundedCornerShape(24.dp))) {
                FilaDetalle("Cuándo", primera = true, alPulsar = { pedirFecha = true }) {
                    Valor(if (aviso.fecha.isEmpty()) "Sin fecha" else Reglas.dia(aviso.fecha, hoy) + if (aviso.hora.isNotEmpty()) " · ${aviso.hora}" else "", vencido)
                }
                FilaDetalle("Técnico", alPulsar = { pedirTecnico = true }) {
                    Avatar(tecnico, 26)
                    Valor(tecnico?.nombre ?: "Sin asignar", modifier = Modifier.padding(start = 8.dp))
                }
                FilaDetalle("Tipo", alPulsar = acciones.editar) { Valor(aviso.tipoE.nombre + " · " + aviso.sistemaE.nombre) }
                FilaDetalle("Prioridad", alPulsar = acciones.editar) { Valor(aviso.prioridadE.nombre, aviso.prioridadE == Prioridad.URGENTE) }
                if (aviso.duracion.isNotBlank()) FilaDetalle("Previsto", alPulsar = acciones.editar) { Valor(Reglas.horas(Reglas.duracionMin(aviso) / 60.0)) }
                FilaDetalle("Horas trabajadas") {
                    BotonRedondo(Icons.Rounded.Remove, "Quitar media hora", { acciones.horas(-0.5) }, tamIcono = 18.dp, habilitado = aviso.horas > 0, relleno = s.relieve)
                    Text(Reglas.horas(aviso.horas), Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center, style = letra(16, FontWeight.SemiBold, cifras = true))
                    BotonRedondo(Icons.Rounded.Add, "Añadir media hora", { acciones.horas(0.5) }, tamIcono = 18.dp, relleno = s.relieve)
                }
            }

            CabeceraDato("Fotos y adjuntos", extra = if (aviso.adjuntos.isEmpty()) "" else "${aviso.adjuntos.size}")
            val fotos = aviso.adjuntos.filter { it.esImagen }
            val otros = aviso.adjuntos.filterNot { it.esImagen }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fotos.size, key = { fotos[it].id }) { i ->
                    val adj = fotos[i]
                    Miniatura(adj, alPulsar = { acciones.abrirAdjunto(adj) }, alMantener = { borrarAdj = adj })
                }
                item(key = "camara") { Anadir(Icons.Rounded.PhotoCamera, "Cámara", acciones.camara) }
                item(key = "galeria") { Anadir(Icons.Rounded.PhotoLibrary, "Galería", acciones.galeria) }
            }
            if (otros.isNotEmpty()) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    otros.forEachIndexed { n, adj ->
                        FilaSimple(
                            formaEnGrupo(n, otros.size), if (adj.esPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.AttachFile,
                            adj.nombre, tamano(adj.tam), alPulsar = { acciones.abrirAdjunto(adj) }, alMantener = { borrarAdj = adj }
                        ) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Abrir", Modifier.size(20.dp), tint = s.tenue) }
                    }
                }
            }

            val registro = registro(aviso)
            CabeceraDato("Actividad", extra = "${registro.size}")
            Column(Modifier.padding(horizontal = Margen)) {
                registro.forEachIndexed { n, r -> LineaRegistro(r, hoy, n == 0, n == registro.lastIndex) { borrarNotaId = r.notaId } }
            }
            CampoNota(acciones.nota, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            Spacer(Modifier.height(132.dp))
        }

        BarraFicha(aviso, ahora, cristal, acciones, Modifier.align(Alignment.BottomCenter))
    }

    if (hojaEstado) {
        ModalBottomSheet(onDismissRequest = { hojaEstado = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            /* Dar por hecho pasa siempre por la hoja de cierre (horas y qué se ha hecho). */
            HojaEstado(aviso) { nuevo -> hojaEstado = false; if (nuevo == Estado.RESUELTO && aviso.abierto) acciones.hecho() else acciones.estado(nuevo) }
        }
    }
    if (pedirFecha) {
        DialogoFecha(
            runCatching { LocalDate.parse(aviso.fecha) }.getOrNull(),
            alElegir = { pedirHora = it }, alCerrar = { pedirFecha = false }
        )
    }
    pedirHora?.let { d ->
        DialogoHora(
            runCatching { LocalTime.parse(aviso.hora) }.getOrNull(),
            alElegir = { h -> acciones.fecha(d.toString(), h?.format(HHMM) ?: "") },
            alCerrar = { pedirHora = null }
        )
    }
    if (pedirTecnico) {
        AlertDialog(
            onDismissRequest = { pedirTecnico = false },
            title = { Text("Asignar a") },
            text = {
                Column {
                    (tecnicos.map { it.id to it.nombre } + ("" to "Sin asignar")).forEach { (id, nombre) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { acciones.asignar(id); pedirTecnico = false }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = aviso.asignadoA == id, onClick = { acciones.asignar(id); pedirTecnico = false })
                            Text(nombre, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pedirTecnico = false }) { Text("Cerrar") } }
        )
    }
    borrarNotaId?.let { id ->
        DialogoConfirmar("¿Borrar la nota?", "Se quita de la actividad. No se puede deshacer.", "Borrar",
            alAceptar = { acciones.borrarNota(id) }, alCerrar = { borrarNotaId = null })
    }
    borrarAdj?.let { adj ->
        DialogoConfirmar(
            "¿Borrar ${adj.nombre}?", "Se borra de este móvil. No se puede deshacer.", "Borrar",
            alAceptar = { acciones.borrarAdjunto(adj) }, alCerrar = { borrarAdj = null }
        )
    }
    if (confirmarBorrar) {
        DialogoConfirmar("¿Borrar ${aviso.ref}?", "Se borra el aviso con sus notas. No se puede deshacer.", "Borrar",
            alAceptar = acciones.borrar, alCerrar = { confirmarBorrar = false })
    }
}

/** Ficha que se toca: el estado y la fecha, que son lo que más se cambia. */
@Composable
private fun FichaToque(texto: String, icono: ImageVector, tinta: Color, fondo: Color, descripcion: String, alPulsar: () -> Unit) {
    val i = remember { MutableInteractionSource() }
    Row(
        Modifier.height(36.dp).presionable(i, 0.94f).clip(RoundedCornerShape(12.dp)).background(fondo)
            .clickable(i, LocalIndication.current, role = Role.Button, onClickLabel = descripcion, onClick = alPulsar).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icono, null, Modifier.size(16.dp), tint = tinta)
        Text(texto, color = tinta, style = letra(14, FontWeight.SemiBold, cifras = true), maxLines = 1)
    }
}

// ---------------------------------------------------------------- correo

/** El correo del que salió el aviso: quién, cuándo, lo que dice y, a un toque, responder o reenviar. */
@Composable
private fun BloqueCorreo(a: Aviso, acciones: AccionesFicha, modifier: Modifier) {
    val s = LocalColores.current.superficies
    var entero by remember { mutableStateOf(false) }
    val largo = a.descripcion.length > 320 || a.descripcion.count { it == '\n' } > 7
    Column(modifier.fillMaxWidth().tarjeta(RoundedCornerShape(24.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(s.tinte), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MailOutline, null, Modifier.size(21.dp), tint = s.acentoTexto)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(a.cliente.nombre.ifBlank { a.cliente.contacto }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(a.cliente.contacto, Plantillas.fechaCorreo(a)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = letra(13, FontWeight.Normal, 17, cifras = true), color = s.tenue, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (a.descripcion.isNotBlank()) {
            Text(
                a.descripcion.trim(), Modifier.padding(top = 12.dp), style = letra(15.5, FontWeight.Normal, 22),
                maxLines = if (entero || !largo) Int.MAX_VALUE else 7, overflow = TextOverflow.Ellipsis
            )
            if (largo) Text(
                if (entero) "Ver menos" else "Ver el correo entero",
                Modifier.padding(top = 2.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { entero = !entero }.padding(vertical = 10.dp),
                style = letra(14.5, FontWeight.SemiBold), color = s.acentoTexto
            )
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonTinta("Responder", Icons.AutoMirrored.Rounded.Reply, Modifier.weight(1.2f), acciones.responder)
            BotonPildora("Reenviar", Icons.AutoMirrored.Rounded.Forward, acciones.reenviar, Modifier.weight(1f), principal = false, alto = 48.dp)
        }
    }
}

/** Botón en tinta: el segundo en importancia de la pantalla (el naranja es para el trabajo). */
@Composable
private fun BotonTinta(texto: String, icono: ImageVector, modifier: Modifier, alPulsar: () -> Unit) {
    val i = remember { MutableInteractionSource() }
    val fondo = MaterialTheme.colorScheme.secondaryContainer
    val tinta = MaterialTheme.colorScheme.onSecondaryContainer
    Row(
        modifier.height(48.dp).presionable(i, 0.96f).clip(RoundedCornerShape(16.dp)).background(fondo)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = alPulsar).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        Icon(icono, null, Modifier.padding(end = 8.dp).size(19.dp), tint = tinta)
        Text(texto, color = tinta, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

// ---------------------------------------------------------------- cliente

@Composable
private fun BloqueCliente(a: Aviso, acciones: AccionesFicha, modifier: Modifier) {
    val c = a.cliente
    val s = LocalColores.current.superficies
    if (c.nombre.isBlank() && c.direccion.isBlank() && c.telefono.isBlank()) return
    Column(modifier.fillMaxWidth().tarjeta(RoundedCornerShape(24.dp)).padding(16.dp)) {
        if (c.nombre.isNotBlank()) Text(c.nombre, style = MaterialTheme.typography.titleMedium)
        if (c.direccion.isNotBlank()) Text(c.direccion, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val contacto = listOf(c.contacto.takeUnless { it.contains('@') }.orEmpty(), c.telefono).filter { it.isNotBlank() }.joinToString(" · ")
        if (contacto.isNotEmpty()) Text(contacto, Modifier.padding(top = 2.dp), style = letra(14.5, FontWeight.Normal, 20, cifras = true), color = s.tenue)
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccionCliente(Icons.Rounded.Call, "Llamar", c.telefono.isNotBlank()) { acciones.llamar(c.telefono) }
            AccionCliente(Icons.AutoMirrored.Rounded.Chat, "WhatsApp", c.telefono.isNotBlank()) { acciones.whatsapp(c.telefono) }
            AccionCliente(Icons.Rounded.NearMe, "Cómo llegar", c.direccion.isNotBlank()) { acciones.irA(c.direccion) }
        }
    }
}

@Composable
private fun RowScope.AccionCliente(icono: ImageVector, nombre: String, habilitado: Boolean, alPulsar: () -> Unit) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    val tinta = if (habilitado) MaterialTheme.colorScheme.onSurface else s.tenue.copy(alpha = 0.5f)
    Column(
        Modifier.weight(1f).height(64.dp).presionable(i, 0.95f).clip(RoundedCornerShape(16.dp)).background(s.relieve)
            .clickable(i, LocalIndication.current, enabled = habilitado, role = Role.Button, onClick = alPulsar),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, null, Modifier.size(21.dp), tint = tinta)
        Text(nombre, Modifier.padding(top = 4.dp), color = tinta, style = letra(13, FontWeight.Medium, 16), maxLines = 1)
    }
}

// ---------------------------------------------------------------- detalles

@Composable
private fun FilaDetalle(nombre: String, primera: Boolean = false, alPulsar: (() -> Unit)? = null, valor: @Composable RowScope.() -> Unit) {
    val s = LocalColores.current.superficies
    Row(
        Modifier.fillMaxWidth()
            .then(if (alPulsar != null) Modifier.clickable(role = Role.Button, onClick = alPulsar) else Modifier)
            .then(if (primera) Modifier else Modifier.lineaArriba(s.borde, 16.dp))
            .heightIn(min = 56.dp).padding(start = 16.dp, end = if (alPulsar != null) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(nombre, Modifier.weight(1f), style = letra(15.5, FontWeight.Normal), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically, content = valor)
        if (alPulsar != null) Icon(Icons.Rounded.ChevronRight, null, Modifier.padding(start = 2.dp).size(22.dp), tint = s.tenue)
    }
}

@Composable
private fun Valor(t: String, alerta: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        t, modifier.widthIn(max = 210.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = letra(15.5, FontWeight.Medium, cifras = true),
        color = if (alerta) LocalColores.current.superficies.acentoTexto else MaterialTheme.colorScheme.onSurface
    )
}

// ---------------------------------------------------------------- actividad

private data class Registro(val momento: LocalDateTime?, val texto: String, val notaId: String? = null)

/** Lo que ha pasado con el aviso, del principio al final: alta, inicio, notas y cierre. */
private fun registro(a: Aviso): List<Registro> {
    val r = mutableListOf<Registro>()
    local(a.creado)?.let { r += Registro(it, if (a.origen == "correo") "Llegó por correo" else "Creado") }
    local(a.empezado)?.let { r += Registro(it, "Empezado") }
    a.notas.forEach { n -> r += Registro(local(n.ts), n.texto, n.id) }
    if (!a.abierto) local(a.cerrado)?.let {
        r += Registro(it, if (a.estadoE == Estado.CANCELADO) "Cancelado" else "Hecho" + if (a.horas > 0) " · " + Reglas.horas(a.horas) else "")
    }
    return r.sortedBy { it.momento ?: LocalDateTime.MIN }
}

/** Un paso de la actividad: su punto en la línea, lo que pasó y cuándo. Las notas se borran manteniendo pulsado. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LineaRegistro(r: Registro, hoy: LocalDate, primero: Boolean, ultimo: Boolean, alBorrar: () -> Unit) {
    val s = LocalColores.current.superficies
    val nota = r.notaId != null
    val cuando = r.momento?.let {
        (if (it.toLocalDate() == hoy) "" else Reglas.dia(it.toLocalDate().toString(), hoy) + " · ") + it.toLocalTime().format(HHMM)
    } ?: ""
    val punto = if (nota) MaterialTheme.colorScheme.onSurface else s.tenue
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .then(if (nota) Modifier.combinedClickable(onClick = {}, onLongClick = alBorrar, onLongClickLabel = "Borrar nota") else Modifier)
            .drawBehind {
                val x = 5.dp.toPx()
                val y = 15.dp.toPx()
                if (!primero) drawLine(s.segmento, Offset(x, 0f), Offset(x, y), 2.dp.toPx())
                if (!ultimo) drawLine(s.segmento, Offset(x, y), Offset(x, size.height), 2.dp.toPx())
                drawCircle(s.pagina, radius = 7.dp.toPx(), center = Offset(x, y))
                drawCircle(punto, radius = (if (nota) 4.5f else 3.5f).dp.toPx(), center = Offset(x, y))
            }
            .padding(start = 26.dp, top = 5.dp, bottom = 11.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                r.texto, style = letra(15.5, if (nota) FontWeight.Normal else FontWeight.Medium, 21),
                color = if (nota) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (cuando.isNotEmpty()) Text(cuando, Modifier.padding(top = 1.dp), style = letra(13, FontWeight.Normal, 17, cifras = true), color = s.tenue)
        }
    }
}

/** Añadir una nota sin salir de la ficha: se escribe y se manda. */
@Composable
private fun CampoNota(alEnviar: (String) -> Unit, modifier: Modifier) {
    val s = LocalColores.current.superficies
    var texto by remember { mutableStateOf("") }
    val listo = texto.isNotBlank()
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(18.dp)).background(s.relieve).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
            if (texto.isEmpty()) Text("Añadir una nota…", style = MaterialTheme.typography.bodyLarge, color = s.tenue)
            BasicTextField(
                texto, { texto = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Añadir una nota" },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(RedOrange), maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
        BotonRedondo(
            Icons.Rounded.ArrowUpward, "Guardar la nota", { alEnviar(texto.trim()); texto = "" }, habilitado = listo,
            relleno = if (listo) RedOrange else Color.Transparent, tinta = if (listo) TintaNaranja else s.tenue
        )
    }
}

// ---------------------------------------------------------------- barra de abajo

/**
 * Lo que toca hacer, siempre a mano. Recién llegado por correo: Descartar o
 * Me lo quedo. Sin empezar: Hecho y Empezar (quien cierra cuando ya lo ha
 * hecho no tiene que pasar por «Empezar»). En curso: el cronómetro y
 * Terminar. Cerrado: Reabrir.
 */
@Composable
private fun BarraFicha(a: Aviso, ahora: LocalDateTime, cristal: HazeState, acciones: AccionesFicha, modifier: Modifier) {
    val s = LocalColores.current.superficies
    val e = a.estadoE
    val forma = RoundedCornerShape(26.dp)
    Row(
        modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp).fillMaxWidth()
            .shadow(20.dp, forma, ambientColor = Color.Transparent, spotColor = Color.Black.copy(alpha = if (s.oscuro) 0.55f else 0.16f))
            .clip(forma).hazeChild(cristal, estiloCristal()).border(1.dp, s.borde, forma).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            !a.abierto -> {
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        if (e == Estado.CANCELADO) "Cancelado" else "Hecho" + if (a.horas > 0) " · " + Reglas.horas(a.horas) else "",
                        style = MaterialTheme.typography.titleMedium, maxLines = 1
                    )
                    local(a.cerrado)?.let {
                        Text(
                            Reglas.dia(it.toLocalDate().toString(), ahora.toLocalDate()) + " a las " + it.toLocalTime().format(HHMM),
                            style = letra(13, FontWeight.Normal, 17, cifras = true), color = s.tenue, maxLines = 1
                        )
                    }
                }
                BotonPildora("Reabrir", Icons.Rounded.Replay, { acciones.estado(Estado.PENDIENTE) }, principal = false, alto = 54.dp)
            }
            Reglas.nuevoPorCorreo(a) -> {
                BotonPildora("Descartar", null, acciones.descartar, Modifier.weight(1f), principal = false, alto = 54.dp)
                BotonPildora("Me lo quedo", Icons.Rounded.Check, acciones.quedar, Modifier.weight(1.4f), alto = 54.dp)
            }
            e == Estado.EN_CURSO -> {
                Column(Modifier.padding(start = 12.dp, end = 4.dp).widthIn(min = 92.dp)) {
                    Cronometro(
                        runCatching { Instant.parse(a.empezado) }.getOrNull(), ahora, letra(22, FontWeight.Bold, 26, -0.4, cifras = true),
                        MaterialTheme.colorScheme.onSurface, corto = true
                    )
                    Text("En curso", style = letra(13, FontWeight.Medium, 17), color = s.acentoTexto, maxLines = 1)
                }
                BotonPildora("Terminar", Icons.Rounded.Check, acciones.hecho, Modifier.weight(1f), alto = 54.dp)
            }
            else -> {
                BotonPildora("Hecho", Icons.Rounded.Check, acciones.hecho, Modifier.weight(1f), principal = false, alto = 54.dp)
                BotonPildora(
                    if (e == Estado.EN_ESPERA) "Seguir" else "Empezar trabajo", null, { acciones.estado(Estado.EN_CURSO) }, Modifier.weight(1.5f), alto = 54.dp
                )
            }
        }
    }
}

// ---------------------------------------------------------------- fotos

/** En las capturas las miniaturas se cargan al momento; en la app, en segundo plano. */
val LocalMiniaturasAlMomento = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Las ya cargadas, para no volver a leerlas del disco al volver a la ficha. */
private val cacheMiniaturas = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(32)

/** Miniatura de una foto: tocar la abre, mantener pulsado pregunta si borrarla. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Miniatura(adj: Adjunto, alPulsar: () -> Unit, alMantener: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun cargar() = cacheMiniaturas.get(adj.ruta)
        ?: io.github.dadoga31.avisos.Fotos.miniatura(java.io.File(ctx.filesDir, adj.ruta), 320)?.asImageBitmap()
            ?.also { cacheMiniaturas.put(adj.ruta, it) }
    val alMomento = LocalMiniaturasAlMomento.current
    val img by androidx.compose.runtime.produceState(
        if (alMomento) cargar() else cacheMiniaturas.get(adj.ruta), adj.ruta
    ) {
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { cargar() }
    }
    val s = LocalColores.current.superficies
    Box(
        Modifier.size(100.dp).clip(RoundedCornerShape(20.dp)).background(s.relieve)
            .combinedClickable(onClick = alPulsar, onLongClick = alMantener),
        contentAlignment = Alignment.Center
    ) {
        val b = img
        if (b != null) {
            Image(b, adj.nombre, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        } else Icon(Icons.Rounded.Image, adj.nombre, tint = s.tenue)
    }
}

/** Añadir una foto. */
@Composable
private fun Anadir(icono: ImageVector, nombre: String, alPulsar: () -> Unit) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    Column(
        Modifier.size(100.dp).presionable(i, 0.94f).clip(RoundedCornerShape(20.dp)).background(s.relieve)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = alPulsar),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
        Text(nombre, Modifier.padding(top = 6.dp), style = letra(13.5, FontWeight.Medium, 17), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun tamano(b: Long): String = when {
    b >= 1_048_576 -> String.format(java.util.Locale("es", "ES"), "%.1f MB", b / 1_048_576.0)
    b >= 1024 -> "${b / 1024} KB"
    else -> "$b bytes"
}

// ---------------------------------------------------------------- hoja de estados

@Composable
fun HojaEstado(aviso: Aviso, alElegir: (Estado) -> Unit) {
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Estado del aviso", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.headlineSmall)
        Dato(
            listOf(aviso.ref, aviso.cliente.nombre).filter { it.isNotBlank() }.joinToString(" · "),
            Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 14.dp), tam = 15f
        )
        Estado.entries.forEach { e ->
            val sel = e == aviso.estadoE
            Row(
                Modifier
                    .padding(horizontal = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .then(if (sel) Modifier.background(LocalColores.current.superficies.relieve) else Modifier)
                    .clickable { alElegir(e) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CirculoEstado(e, 44)
                Column(Modifier.weight(1f)) {
                    Text(e.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(e.explicacion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (sel) Icon(Icons.Rounded.Check, "Estado actual", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
