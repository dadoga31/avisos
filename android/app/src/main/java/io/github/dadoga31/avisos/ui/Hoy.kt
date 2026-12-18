package io.github.dadoga31.avisos.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.EstadoActualizacion
import io.github.dadoga31.avisos.datos.Ajustes
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Tecnico
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.hypot

/** Lo que «Hoy» y «Avisos» pueden pedir hacer. */
class AccionesAgenda(
    val abrir: (String) -> Unit = {},
    val nuevo: () -> Unit = {},
    /** Cambio directo (empezar, en espera, deslizar): se puede deshacer. */
    val cambiarEstado: (Aviso, Estado) -> Unit = { _, _ -> },
    /** «Hecho» y «Terminar»: abre la hoja de cierre (horas y qué se ha hecho). */
    val hecho: (Aviso) -> Unit = {},
    /** «Me lo quedo»: el aviso que llegó por correo pasa a ser mío. */
    val quedar: (Aviso) -> Unit = {},
    val responder: (Aviso) -> Unit = {},
    val llamar: (String) -> Unit = {},
    val irA: (String) -> Unit = {},
    val ejemplo: () -> Unit = {},
    val ocultarPista: () -> Unit = {},
    val correo: () -> Unit = {},
    val actualizar: () -> Unit = {},
    /** Cancelar y borrar (con «Deshacer» mientras se ve el aviso de abajo). */
    val cancelar: (Aviso) -> Unit = {},
    /** De «Hoy» a «Avisos»: con el buscador o ya filtrado. */
    val verAvisos: (FiltroAvisos) -> Unit = {}
)

private val HHMM = DateTimeFormatter.ofPattern("HH:mm")
private val Salida = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun horaDe(iso: String): String? =
    runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalTime().format(HHMM) }.getOrNull()

/** Cliente y dirección; si el aviso es de otro técnico, su nombre delante. */
fun detalleCon(a: Aviso, tecnicos: Map<String, Tecnico>): String {
    val otro = tecnicos[a.asignadoA]?.takeIf { it.id != Tecnico.YO }?.nombre?.substringBefore(' ')
    return listOfNotNull(otro, a.cliente.nombre.ifBlank { null }, a.cliente.direccion.ifBlank { null }).joinToString(" · ").ifEmpty { a.sistemaE.nombre }
}

/**
 * «Hoy» contesta a una pregunta: ¿qué hago ahora? Arriba, cuánto llevas del
 * día. Después, una tarjeta grande con lo que está en curso (o lo siguiente)
 * y sus botones al pulgar. Debajo, lo que ha llegado por correo, el resto del
 * día y lo que ya está hecho.
 *
 * [correo]: null si no hay buzón; true si escucha bien; false si falla.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HoyPantalla(
    avisos: List<Aviso>,
    tecnicos: List<Tecnico>,
    ajustes: Ajustes,
    ahora: LocalDateTime,
    acciones: AccionesAgenda,
    correo: Boolean? = null,
    actualizacion: EstadoActualizacion = EstadoActualizacion.Nada
) {
    val hoy = ahora.toLocalDate()
    val porId = remember(tecnicos) { tecnicos.associateBy { it.id } }
    val h = remember(avisos, hoy, ahora.hour, ahora.minute) { Reglas.hoy(avisos, hoy, ahora.toLocalTime()) }
    val s = LocalColores.current.superficies

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = EspacioMenu)) {
        item(key = "cabecera") {
            CabeceraPantalla("Hoy", Reglas.fechaLarga(hoy).replaceFirstChar { it.uppercase() }) {
                if (correo != null) BotonCorreo(correo, acciones.correo)
                BotonRedondo(Icons.Rounded.Search, "Buscar", { acciones.verAvisos(FiltroAvisos(buscar = true)) })
            }
        }
        if (actualizacion !is EstadoActualizacion.Nada) {
            item(key = "actualizar") {
                FranjaActualizacion(actualizacion, acciones.actualizar, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).entrada(0))
            }
        }
        if (h.progreso.total > 0) {
            item(key = "progreso") { BarraDia(h.progreso, h.enCurso.size, Modifier.padding(start = Margen, end = Margen, top = 10.dp).entrada(0)) }
        }
        if (h.vencidos.isNotEmpty() || correo == false) {
            item(key = "atencion") {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).entrada(1), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (h.vencidos.isNotEmpty()) FichaAtencion(
                        Icons.Rounded.Warning, if (h.vencidos.size == 1) "1 vencido" else "${h.vencidos.size} vencidos"
                    ) { if (h.vencidos.size == 1) acciones.abrir(h.vencidos.first().id) else acciones.verAvisos(FiltroAvisos(vencidos = true)) }
                    if (correo == false) FichaAtencion(Icons.Rounded.MailOutline, "El correo no conecta", acciones.correo)
                }
            }
        }

        /* La tarjeta grande: lo que está en curso o, si no hay nada en marcha, lo siguiente. */
        item(key = "foco") {
            val focos = h.enCurso.ifEmpty { listOfNotNull(h.siguiente?.aviso) }
            val arriba = Modifier.padding(top = 16.dp).entrada(1)
            when {
                focos.isEmpty() -> Calma(avisos, h, acciones, arriba.padding(horizontal = 16.dp))
                focos.size == 1 -> key(focos[0].id) {
                    TarjetaFoco(focos[0], h.siguiente, ahora, acciones, arriba.padding(horizontal = 16.dp))
                }
                else -> {
                    val estado = rememberPagerState { focos.size }
                    Column(arriba) {
                        HorizontalPager(
                            estado, contentPadding = PaddingValues(start = 16.dp, end = 40.dp), pageSpacing = 10.dp,
                            verticalAlignment = Alignment.Top, key = { focos[it].id }
                        ) { n -> TarjetaFoco(focos[n], null, ahora, acciones) }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
                            focos.indices.forEach { n ->
                                Box(
                                    Modifier.padding(horizontal = 3.dp).size(if (n == estado.currentPage) 18.dp else 6.dp, 6.dp).clip(CircleShape)
                                        .background(if (n == estado.currentPage) RedOrange else s.segmento)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (h.correo.isNotEmpty()) {
            item(key = "cab-correo") { CabeceraDato("Nuevos por correo", Modifier.entrada(2), extra = "${h.correo.size}") }
            itemsIndexed(h.correo.take(3), key = { _, a -> "c-" + a.id }) { i, a ->
                TarjetaCorreoNuevo(a, ahora, acciones, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp).animateItem().entrada(3 + i))
            }
            if (h.correo.size > 3) item(key = "mas-correo") {
                FilaEnlace("Ver los ${h.correo.size} que han llegado", Modifier.padding(horizontal = 16.dp)) { acciones.verAvisos(FiltroAvisos()) }
            }
        }

        if (h.despues.isNotEmpty()) {
            item(key = "cab-despues") { CabeceraDato(if (h.enCurso.isEmpty() && h.siguiente == null) "Hoy" else "Después", Modifier.entrada(4), extra = "${h.despues.size}") }
            if (ajustes.pistaGestos) item(key = "pista") { Pista(acciones.ocultarPista, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)) }
            itemsIndexed(h.despues, key = { _, a -> "d-" + a.id }) { i, a ->
                FilaDeslizable(a, acciones, Modifier.animateItem().entrada(5 + i)) {
                    FilaAviso(a, a.hora, detalle = detalleCon(a, porId), separador = i > 0) { acciones.abrir(a.id) }
                }
            }
        }
        if (h.sinFecha.isNotEmpty()) {
            item(key = "cab-sinfecha") { CabeceraDato("Sin fecha", extra = "${h.sinFecha.size}") }
            itemsIndexed(h.sinFecha, key = { _, a -> "s-" + a.id }) { i, a ->
                FilaDeslizable(a, acciones, Modifier.animateItem()) {
                    FilaAviso(a, "", detalle = detalleCon(a, porId), separador = i > 0, vacio = "Sin fecha") { acciones.abrir(a.id) }
                }
            }
        }
        if (h.hechos.isNotEmpty()) {
            item(key = "cab-hechos") {
                val horas = h.hechos.sumOf { it.horas }
                CabeceraDato("Hecho hoy", extra = if (horas > 0) Reglas.horas(horas) else "${h.hechos.size}")
            }
            itemsIndexed(h.hechos, key = { _, a -> "h-" + a.id }) { i, a ->
                FilaAviso(a, "", Modifier.animateItem(), detalle = listOfNotNull(a.cliente.nombre.ifBlank { null }, horaDe(a.cerrado)?.let { "a las $it" }).joinToString(" · "), separador = i > 0) {
                    acciones.abrir(a.id)
                }
            }
        }
        if (h.masAdelante > 0) {
            item(key = "adelante") {
                FilaEnlace(
                    if (h.masAdelante == 1) "1 aviso para más adelante" else "${h.masAdelante} avisos para más adelante",
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)
                ) { acciones.verAvisos(FiltroAvisos()) }
            }
        }
    }
}

/** Una fila que se desliza: a la izquierda, hecho (o cancelar); a la derecha, empezar. */
@Composable
fun FilaDeslizable(a: Aviso, acciones: AccionesAgenda, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Deslizable(
        a, modifier,
        alHecho = { acciones.cambiarEstado(a, Estado.RESUELTO) },
        alDerecha = { acciones.cambiarEstado(a, if (a.estadoE == Estado.EN_CURSO) Estado.EN_ESPERA else Estado.EN_CURSO) },
        alCancelar = { acciones.cancelar(a) },
        contenido = contenido
    )
}

/** El buzón de un vistazo: un sobre con un punto verde si escucha y naranja si falla. */
@Composable
private fun BotonCorreo(bien: Boolean, alPulsar: () -> Unit) {
    val s = LocalColores.current.superficies
    Box {
        BotonRedondo(Icons.Rounded.MailOutline, if (bien) "Correo: conectado" else "Correo: no conecta", alPulsar)
        PuntoVivo(if (bien) s.ok else RedOrange, Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp), vivo = bien, tam = 7.dp)
    }
}

/** El día en tramos: uno por aviso de hoy. Los hechos, en tinta; lo que está en curso, en naranja. */
@Composable
private fun BarraDia(p: Reglas.Progreso, enCurso: Int, modifier: Modifier) {
    val s = LocalColores.current.superficies
    val tinta = MaterialTheme.colorScheme.onSurface
    Row(modifier.fillMaxWidth().semantics { contentDescription = "${p.hechos} de ${p.total} hechos" }, verticalAlignment = Alignment.CenterVertically) {
        if (p.total <= 14) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(p.total) { n ->
                    Box(
                        Modifier.weight(1f).height(6.dp).clip(CircleShape).background(
                            when {
                                n < p.hechos -> tinta
                                n < p.hechos + enCurso -> RedOrange
                                else -> s.segmento
                            }
                        )
                    )
                }
            }
        } else {
            Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(s.segmento)) {
                Box(Modifier.fillMaxWidth(p.hechos.toFloat() / p.total).height(6.dp).clip(CircleShape).background(tinta))
            }
        }
        Text(
            if (p.hechos == p.total) "Todo hecho" else "${p.hechos} de ${p.total} hechos", Modifier.padding(start = 14.dp),
            style = letra(14, FontWeight.Medium, cifras = true), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
        )
    }
}

/** Lo que pide atención, en una ficha naranja suave que se toca. */
@Composable
private fun FichaAtencion(icono: ImageVector, texto: String, alPulsar: () -> Unit) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    Row(
        Modifier.height(44.dp).presionable(i, 0.95f).clip(RoundedCornerShape(14.dp)).background(s.tinte)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = alPulsar).padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, Modifier.size(18.dp), tint = s.acentoTexto)
        Text(texto, Modifier.padding(start = 8.dp), color = s.acentoTexto, style = letra(14.5, FontWeight.SemiBold), maxLines = 1)
        Icon(Icons.Rounded.ChevronRight, null, Modifier.padding(start = 2.dp).size(20.dp), tint = s.acentoTexto)
    }
}

// ---------------------------------------------------------------- la tarjeta grande

/**
 * La tarjeta del foco. Sin empezar es Matte Black: cuándo toca, la hora en
 * grande, qué es y dónde, y abajo Llamar, Ir, Hecho y Empezar. Al empezar,
 * el naranja la inunda desde la esquina de abajo, la hora pasa a ser el
 * cronómetro y el botón, «Terminar».
 */
@Composable
fun TarjetaFoco(a: Aviso, siguiente: Reglas.Siguiente?, ahora: LocalDateTime, acciones: AccionesAgenda, modifier: Modifier = Modifier) {
    val s = LocalColores.current.superficies
    val enCurso = a.estadoE == Estado.EN_CURSO
    val mov = LocalMovimiento.current
    val p = remember { Animatable(if (enCurso) 1f else 0f) }
    LaunchedEffect(enCurso) {
        val objetivo = if (enCurso) 1f else 0f
        if (mov) p.animateTo(objetivo, tween(850, easing = Salida)) else p.snapTo(objetivo)
    }
    val tinta = lerp(s.sobreHeroe, TintaNaranja, p.value)
    val suave = lerp(s.sobreHeroeSuave, TintaNaranjaSuave, p.value)
    val boton = lerp(s.sobreHeroe.copy(alpha = 0.10f), TintaNaranja.copy(alpha = 0.14f), p.value)
    val forma = RoundedCornerShape(30.dp)
    val i = remember { MutableInteractionSource() }
    var menu by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxWidth()
            .presionable(i, 0.985f)
            .clip(forma)
            .background(s.heroe)
            .drawBehind {
                if (p.value > 0f) drawCircle(RedOrange, radius = hypot(size.width, size.height) * p.value, center = Offset(size.width, size.height))
            }
            .clickable(i, LocalIndication.current, onClickLabel = "Abrir el aviso") { acciones.abrir(a.id) }
            .padding(start = 22.dp, end = 18.dp, top = 20.dp, bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val (rotulo, alerta) = when {
                enCurso -> ("En curso" + (horaDe(a.empezado)?.let { " · desde las $it" } ?: "")) to false
                a.estadoE == Estado.EN_ESPERA -> "En espera" to false
                siguiente?.momento == Reglas.Momento.PROXIMO -> ("Siguiente · en " + Reglas.minutos(siguiente.minutos)) to false
                siguiente?.momento == Reglas.Momento.PASADO -> ("Tocaba hace " + Reglas.minutos(siguiente.minutos)) to true
                else -> "Siguiente" to false
            }
            if (enCurso) PuntoVivo(TintaNaranja, Modifier.padding(end = 10.dp), vivo = true, tam = 7.dp)
            Text(
                rotulo, Modifier.weight(1f), color = if (alerta && !enCurso) Color(0xFFFF8A5C) else suave,
                style = letra(15, FontWeight.Medium, cifras = true), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (a.ref.isNotBlank()) Text(a.ref, color = suave, style = EstiloMono, maxLines = 1)
        }
        val grande = MaterialTheme.typography.displayLarge
        when {
            enCurso -> Cronometro(runCatching { Instant.parse(a.empezado) }.getOrNull(), ahora, grande, tinta, modifier = Modifier.padding(top = 4.dp), corto = true)
            a.hora.isNotEmpty() -> Text(a.hora, Modifier.padding(top = 4.dp), color = tinta, style = grande, maxLines = 1)
        }
        Text(
            a.titulo.ifBlank { "(sin título)" }, Modifier.padding(top = if (enCurso || a.hora.isNotEmpty()) 8.dp else 12.dp), color = tinta,
            maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.headlineSmall
        )
        /* Cliente y dirección en dos líneas: juntas, la dirección se partía por cualquier sitio. */
        if (a.cliente.nombre.isNotBlank()) Text(a.cliente.nombre, Modifier.padding(top = 6.dp), color = suave, style = letra(15.5, FontWeight.Medium, 21), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (a.cliente.direccion.isNotBlank()) Text(a.cliente.direccion, Modifier.padding(top = 1.dp), color = suave, style = letra(15.5, FontWeight.Normal, 21), maxLines = 1, overflow = TextOverflow.Ellipsis)

        Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonFoco(Icons.Rounded.Call, "Llamar", boton, tinta, a.cliente.telefono.isNotBlank()) { acciones.llamar(a.cliente.telefono) }
            BotonFoco(Icons.Rounded.NearMe, "Ir", boton, tinta, a.cliente.direccion.isNotBlank()) { acciones.irA(a.cliente.direccion) }
            if (enCurso) {
                Box {
                    BotonFoco(Icons.Rounded.MoreHoriz, "Más acciones", boton, tinta) { menu = true }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Poner en espera") }, leadingIcon = { Icon(Icons.Rounded.PauseCircle, null) },
                            onClick = { menu = false; acciones.cambiarEstado(a, Estado.EN_ESPERA) }
                        )
                        DropdownMenuItem(
                            text = { Text("Cancelar y borrar") }, leadingIcon = { Icon(Icons.Rounded.Cancel, null) },
                            onClick = { menu = false; acciones.cancelar(a) }
                        )
                    }
                }
                BotonFocoTexto("Terminar", Icons.Rounded.Check, TintaNaranja, OffWhite, Modifier.weight(1f)) { acciones.hecho(a) }
            } else {
                BotonFocoTexto("Hecho", null, boton, tinta, Modifier.weight(1f)) { acciones.hecho(a) }
                BotonFocoTexto(if (a.estadoE == Estado.EN_ESPERA) "Seguir" else "Empezar", null, RedOrange, TintaNaranja, Modifier.weight(1.25f)) {
                    acciones.cambiarEstado(a, Estado.EN_CURSO)
                }
            }
        }
    }
}

@Composable
private fun BotonFoco(icono: ImageVector, descripcion: String, fondo: Color, tinta: Color, habilitado: Boolean = true, alPulsar: () -> Unit) {
    val i = remember { MutableInteractionSource() }
    Box(
        Modifier.size(52.dp).presionable(i, 0.9f).clip(RoundedCornerShape(18.dp)).background(fondo)
            .clickable(i, LocalIndication.current, enabled = habilitado, role = Role.Button, onClickLabel = descripcion, onClick = alPulsar),
        contentAlignment = Alignment.Center
    ) { Icon(icono, descripcion, Modifier.size(23.dp), tint = if (habilitado) tinta else tinta.copy(alpha = 0.35f)) }
}

@Composable
private fun RowScope.BotonFocoTexto(texto: String, icono: ImageVector?, fondo: Color, tinta: Color, modifier: Modifier, alPulsar: () -> Unit) {
    val i = remember { MutableInteractionSource() }
    Row(
        modifier.height(52.dp).presionable(i, 0.96f).clip(RoundedCornerShape(18.dp)).background(fondo)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = alPulsar).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        Text(texto, color = tinta, style = letra(15.5, FontWeight.SemiBold), maxLines = 1, softWrap = false)
        if (icono != null) Icon(icono, null, Modifier.padding(start = 6.dp).size(20.dp), tint = tinta)
    }
}

/** Sin nada en marcha ni por delante: la tarjeta lo dice y ofrece lo que tiene sentido hacer. */
@Composable
private fun Calma(avisos: List<Aviso>, h: Reglas.Hoy, acciones: AccionesAgenda, modifier: Modifier) {
    val s = LocalColores.current.superficies
    val vacia = avisos.isEmpty()
    val (titulo, detalle) = when {
        vacia -> "Sin avisos todavía" to "Crea el primero con el + o carga unos de ejemplo para ver cómo funciona."
        h.hechos.isNotEmpty() -> "Todo hecho por hoy" to
            (if (h.hechos.size == 1) "Has cerrado 1 aviso" else "Has cerrado ${h.hechos.size} avisos") +
            (h.hechos.sumOf { it.horas }.takeIf { it > 0 }?.let { " · " + Reglas.horas(it) } ?: "") + "."
        else -> "Nada para hoy" to if (h.masAdelante > 0) "Lo siguiente está en «Avisos»." else "No queda ningún aviso con fecha de hoy."
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(s.heroe).padding(22.dp)) {
        if (!vacia && h.hechos.isNotEmpty()) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(RedOrange), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, Modifier.size(26.dp), tint = TintaNaranja)
            }
            Spacer(Modifier.height(14.dp))
        }
        Text(titulo, color = s.sobreHeroe, style = MaterialTheme.typography.headlineSmall)
        Text(detalle, Modifier.padding(top = 6.dp), color = s.sobreHeroeSuave, style = letra(15.5, FontWeight.Normal, 22))
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonFocoTexto("Nuevo aviso", null, RedOrange, TintaNaranja, Modifier.weight(1f), acciones.nuevo)
            if (vacia) BotonFocoTexto("Ver un ejemplo", null, s.sobreHeroe.copy(alpha = 0.10f), s.sobreHeroe, Modifier.weight(1f), acciones.ejemplo)
        }
    }
}

// ---------------------------------------------------------------- correo

/** Un aviso recién llegado por correo: quién, qué pide y dos botones, sin abrir nada. */
@Composable
private fun TarjetaCorreoNuevo(a: Aviso, ahora: LocalDateTime, acciones: AccionesAgenda, modifier: Modifier) {
    val s = LocalColores.current.superficies
    val forma = RoundedCornerShape(24.dp)
    val i = remember { MutableInteractionSource() }
    val hace = runCatching { Duration.between(Instant.parse(a.creado), ahora.atZone(ZoneId.systemDefault()).toInstant()).toMinutes() }.getOrNull()
    Column(
        modifier.fillMaxWidth().presionable(i, 0.985f).tarjeta(forma)
            .clickable(i, LocalIndication.current, onClickLabel = "Abrir el aviso") { acciones.abrir(a.id) }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(s.tinte), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MailOutline, null, Modifier.size(20.dp), tint = s.acentoTexto)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(a.cliente.nombre.ifBlank { a.cliente.contacto }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(
                        hace?.let { when { it < 1 -> "Ahora mismo"; it < 24 * 60 -> "Hace " + Reglas.minutos(it); else -> Reglas.dia(a.fecha, ahora.toLocalDate()) } },
                        a.ref.ifBlank { null }
                    ).joinToString(" · "),
                    style = letra(13, FontWeight.Medium, 17, cifras = true), color = s.tenue, maxLines = 1
                )
            }
            EtiquetaPrioridad(a.prioridadE)
        }
        Text(a.titulo.ifBlank { "(sin asunto)" }, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (a.descripcion.isNotBlank()) {
            Text(
                a.descripcion.replace(Regex("\\s+"), " ").trim(), Modifier.padding(top = 4.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonPildora("Responder", Icons.AutoMirrored.Rounded.Reply, { acciones.responder(a) }, Modifier.weight(1f), principal = false, alto = 46.dp)
            BotonPildora("Me lo quedo", null, { acciones.quedar(a) }, Modifier.weight(1f), alto = 46.dp)
        }
    }
}

/** Una fila que lleva a otra parte. */
@Composable
fun FilaEnlace(texto: String, modifier: Modifier = Modifier, alPulsar: () -> Unit) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().height(52.dp).presionable(i, 0.98f).clip(RoundedCornerShape(16.dp)).background(s.relieve)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = alPulsar).padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, Modifier.weight(1f), style = letra(15, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = s.tenue)
    }
}

/** Cómo se desliza una fila, hasta que se cierra con la ×. */
@Composable
private fun Pista(alCerrar: () -> Unit, modifier: Modifier) {
    val s = LocalColores.current.superficies
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(s.relieve).padding(start = 14.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.SwipeLeft, null, Modifier.size(20.dp), tint = s.acentoTexto)
        Text(
            "Desliza un aviso: a la izquierda, hecho; a la derecha, empezar.", Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp),
            style = letra(14, FontWeight.Normal, 19), color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Entendido", onClick = alCerrar), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, "Entendido", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
