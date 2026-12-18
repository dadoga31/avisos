package io.github.dadoga31.avisos.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Prioridad
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Sistema
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tipo

/** Espacio para que lo último de una lista no quede bajo la barra ni bajo la cápsula del trabajo en curso. */
val EspacioMenu = 172.dp

/** Margen de las pantallas. */
val Margen = 20.dp

fun iconoEstado(e: Estado): ImageVector = when (e) {
    Estado.PENDIENTE -> Icons.Rounded.RadioButtonUnchecked
    Estado.PROGRAMADO -> Icons.Rounded.Event
    Estado.EN_CURSO -> Icons.Rounded.Construction
    Estado.EN_ESPERA -> Icons.Rounded.PauseCircle
    Estado.RESUELTO -> Icons.Rounded.CheckCircle
    Estado.CANCELADO -> Icons.Rounded.Cancel
}

fun iconoTipo(t: Tipo): ImageVector = when (t) {
    Tipo.AVERIA -> Icons.Rounded.Build
    Tipo.INSTALACION -> Icons.Rounded.HomeRepairService
    Tipo.MANTENIMIENTO -> Icons.Rounded.Construction
    Tipo.REVISION -> Icons.Rounded.Visibility
    Tipo.PRESUPUESTO -> Icons.Rounded.Description
}

fun iconoSistema(s: Sistema): ImageVector = when (s) {
    Sistema.ALARMA -> Icons.Rounded.Security
    Sistema.CCTV -> Icons.Rounded.Videocam
    Sistema.ACCESOS -> Icons.Rounded.Key
    Sistema.INCENDIOS -> Icons.Rounded.LocalFireDepartment
    Sistema.INTERFONO -> Icons.Rounded.MeetingRoom
    Sistema.OTROS -> Icons.Rounded.Category
}

/** Forma de un elemento de lista agrupada: esquinas grandes por fuera, pequeñas por dentro. */
fun formaEnGrupo(indice: Int, total: Int): Shape {
    val g = 20.dp
    val p = 6.dp
    return when {
        total == 1 -> RoundedCornerShape(g)
        indice == 0 -> RoundedCornerShape(topStart = g, topEnd = g, bottomStart = p, bottomEnd = p)
        indice == total - 1 -> RoundedCornerShape(topStart = p, topEnd = p, bottomStart = g, bottomEnd = g)
        else -> RoundedCornerShape(p)
    }
}

/** Tarjeta de la app: fondo de elemento y línea fina (aquí no hay sombras). */
@Composable
fun Modifier.tarjeta(forma: Shape): Modifier {
    val s = LocalColores.current.superficies
    return this.clip(forma).background(s.item).border(1.dp, s.borde, forma)
}

/** Línea fina arriba, desde [desde]: separa filas que van sin tarjeta. */
fun Modifier.lineaArriba(color: Color, desde: Dp = 0.dp) = drawBehind {
    drawRect(color, Offset(desde.toPx(), 0f), Size(size.width - desde.toPx(), 1.dp.toPx()))
}

/** Lista agrupada a mano: para pocos elementos dentro de una columna con scroll. */
@Composable
fun Grupo(elementos: List<@Composable (Shape) -> Unit>, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        elementos.forEachIndexed { i, e -> Box(Modifier.entrada(i)) { e(formaEnGrupo(i, elementos.size)) } }
    }
}

/** Fila de lista con su forma en el grupo; encoge al pulsar. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Elemento(
    forma: Shape,
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    alMantener: (() -> Unit)? = null,
    contenido: @Composable RowScope.() -> Unit
) {
    val i = remember { MutableInteractionSource() }
    val toca = alPulsar != null || alMantener != null
    Row(
        modifier
            .fillMaxWidth()
            .then(if (toca) Modifier.presionable(i) else Modifier)
            .tarjeta(forma)
            .then(
                when {
                    alMantener != null -> Modifier.combinedClickable(i, LocalIndication.current, onClick = alPulsar ?: {}, onLongClick = alMantener)
                    alPulsar != null -> Modifier.clickable(i, LocalIndication.current, onClick = alPulsar)
                    else -> Modifier
                }
            )
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = contenido
    )
}

/** Fila estándar: icono, título, subtítulo y algo al final. */
@Composable
fun FilaSimple(
    forma: Shape,
    icono: ImageVector?,
    titulo: String,
    subtitulo: String? = null,
    alPulsar: (() -> Unit)? = null,
    colorSubtitulo: Color = Color.Unspecified,
    alMantener: (() -> Unit)? = null,
    final: (@Composable () -> Unit)? = null
) {
    Elemento(forma, alPulsar = alPulsar, alMantener = alMantener) {
        if (icono != null) Icon(icono, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(titulo, style = letra(16, FontWeight.Medium, 22), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!subtitulo.isNullOrEmpty()) {
                Text(
                    subtitulo, Modifier.padding(top = 1.dp), style = MaterialTheme.typography.bodyMedium,
                    color = if (colorSubtitulo == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else colorSubtitulo
                )
            }
        }
        final?.invoke()
    }
}

/** Título de un bloque (el mismo de [CabeceraDato], con el orden de parámetros de antes). */
@Composable
fun CabeceraSeccion(titulo: String, modifier: Modifier = Modifier, alerta: Boolean = false, extra: String = "") =
    CabeceraDato(titulo, modifier, extra, alerta)

/** Recuadro del estado: fondo tenue y el icono en su color. Lo que está en curso va relleno de naranja. */
@Composable
fun CirculoEstado(e: Estado, tam: Int = 40) {
    val c = LocalColores.current.de(e)
    val fondo by animateColorAsState(c.fondo, Muelles.suave(), label = "fondo")
    val forma = RoundedCornerShape((tam * 0.32f).dp)
    Box(Modifier.size(tam.dp).clip(forma).background(fondo), contentAlignment = Alignment.Center) {
        Icon(iconoEstado(e), e.nombre, tint = c.sobreFondo, modifier = Modifier.size((tam * 0.52f).dp))
    }
}

@Composable
fun Avatar(tecnico: Tecnico?, tam: Int = 28) {
    val s = LocalColores.current.superficies
    if (tecnico == null) {
        Box(Modifier.size(tam.dp).clip(CircleShape).background(s.relieve), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Person, "Sin asignar", tint = s.tenue, modifier = Modifier.size((tam * 0.6f).dp))
        }
        return
    }
    val (fondo, tinta) = colorTecnico(tecnico.color, s.oscuro)
    Box(Modifier.size(tam.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Text(tecnico.iniciales, color = tinta, fontFamily = Geist, fontWeight = FontWeight.SemiBold, fontSize = (tam * 0.38f).sp, maxLines = 1)
    }
}

/** «Urgente» en naranja; «Alta» en gris. El resto no lleva marca. */
@Composable
fun EtiquetaPrioridad(p: Prioridad) {
    val s = LocalColores.current.superficies
    when (p) {
        Prioridad.URGENTE -> Etiqueta("Urgente", tinta = s.acentoTexto, fondo = s.tinte)
        Prioridad.ALTA -> Etiqueta("Prioridad alta")
        else -> Unit
    }
}

/** «Colegio San Pablo · Av. de la Paz 3»: lo que va bajo el título de un aviso. */
fun detalleDe(a: Aviso): String =
    listOf(a.cliente.nombre, a.cliente.direccion).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { a.sistemaE.nombre }

/**
 * Fila de aviso, sin tarjeta: a la izquierda la hora (y el día si no es hoy),
 * en medio el título y debajo el cliente. Una línea fina la separa de la
 * anterior. El fondo es opaco porque debajo van las acciones de deslizar.
 */
@Composable
fun FilaAviso(
    aviso: Aviso,
    hora: String,
    modifier: Modifier = Modifier,
    dia: String = "",
    detalle: String = detalleDe(aviso),
    alerta: Boolean = false,
    separador: Boolean = true,
    /** Lo que pone a la izquierda si no hay hora ni día. */
    vacio: String = "Sin hora",
    alPulsar: () -> Unit
) {
    val s = LocalColores.current.superficies
    val e = aviso.estadoE
    val i = remember { MutableInteractionSource() }
    val cerrado = !aviso.abierto
    Row(
        modifier
            .fillMaxWidth()
            .background(s.pagina)
            .clickable(i, LocalIndication.current, onClick = alPulsar)
            .then(if (separador) Modifier.lineaArriba(s.borde, Margen + 68.dp) else Modifier)
            .heightIn(min = 68.dp)
            .padding(start = Margen, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(68.dp)) {
            val tinta = if (alerta) s.acentoTexto else if (cerrado) s.tenue else MaterialTheme.colorScheme.onSurface
            when {
                cerrado -> Icon(
                    if (e == Estado.CANCELADO) Icons.Rounded.Cancel else Icons.Rounded.CheckCircle, e.nombre, Modifier.size(24.dp),
                    tint = if (e == Estado.CANCELADO) s.tenue else s.ok
                )
                hora.isNotEmpty() -> {
                    Text(hora, style = letra(17, FontWeight.SemiBold, 22, cifras = true), color = tinta, maxLines = 1)
                    if (dia.isNotEmpty()) Text(dia, style = letra(12.5, FontWeight.Medium, 16), color = if (alerta) s.acentoTexto else s.tenue, maxLines = 1)
                }
                dia.isNotEmpty() -> Text(dia, style = letra(14, FontWeight.SemiBold, 19), color = if (alerta) s.acentoTexto else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                else -> Text(vacio, style = letra(13, FontWeight.Medium, 17), color = s.tenue, maxLines = 1)
            }
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (e == Estado.EN_CURSO) PuntoVivo(RedOrange, Modifier.padding(end = 10.dp), vivo = true, tam = 7.dp)
                Text(
                    aviso.titulo.ifBlank { "(sin título)" }, style = letra(16, FontWeight.Medium, 21, -0.1), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (e == Estado.CANCELADO) TextDecoration.LineThrough else null,
                    color = if (cerrado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
            val marca = when {
                cerrado -> ""
                e == Estado.EN_CURSO -> "En curso"
                e == Estado.EN_ESPERA -> "En espera"
                aviso.prioridadE == Prioridad.URGENTE -> "Urgente"
                else -> ""
            }
            Text(
                buildAnnotatedString {
                    if (marca.isNotEmpty()) {
                        withStyle(SpanStyle(color = if (e == Estado.EN_ESPERA) LocalColores.current.de(e).texto else s.acentoTexto, fontWeight = FontWeight.SemiBold)) { append(marca) }
                        if (detalle.isNotEmpty()) append(" · ")
                    }
                    append(detalle)
                },
                Modifier.padding(top = 2.dp), style = letra(14, FontWeight.Normal, 19), maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (cerrado) s.tenue else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (cerrado && aviso.horas > 0) {
            Text(Reglas.horas(aviso.horas), Modifier.padding(start = 8.dp, end = 8.dp), style = EstiloMono, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Icon(Icons.Rounded.ChevronRight, null, Modifier.padding(start = 4.dp).size(22.dp), tint = s.tenue)
        }
    }
}

val RellenoLista = PaddingValues(bottom = EspacioMenu)

@Composable
fun Hueco(alto: Int) = Spacer(Modifier.height(alto.dp).width(1.dp))
