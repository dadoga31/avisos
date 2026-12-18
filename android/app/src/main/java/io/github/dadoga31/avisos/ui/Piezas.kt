package io.github.dadoga31.avisos.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime

/*
 * Piezas del diseño «Foco» (4.0.0): fondo liso, títulos grandes, texto en
 * frases normales (nada de etiquetas en mayúsculas), botones de 44 dp o más
 * y un solo acento. Lo que se toca encoge y vuelve con muelle.
 */

/** Fondo de página. */
@Composable
fun Modifier.fondoPagina(): Modifier = this.background(LocalColores.current.superficies.pagina)

/** Cabecera de una sección: el título en grande, una línea debajo y sus botones. */
@Composable
fun CabeceraPantalla(titulo: String, detalle: String = "", modifier: Modifier = Modifier, acciones: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.statusBarsPadding().fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.displaySmall, maxLines = 1)
            if (detalle.isNotEmpty()) {
                Text(detalle, Modifier.padding(top = 2.dp), style = letra(15, FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = acciones)
    }
}

/** Barra de una pantalla que se abre encima de otra: volver, título y acciones. */
@Composable
fun BarraPantalla(
    titulo: String,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
    iconoVolver: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    descripcionVolver: String = "Volver",
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Box(modifier.statusBarsPadding().fillMaxWidth().height(60.dp).padding(horizontal = 12.dp)) {
        BotonRedondo(iconoVolver, descripcionVolver, alVolver, Modifier.align(Alignment.CenterStart))
        Text(
            titulo, Modifier.align(Alignment.Center).padding(horizontal = 104.dp), style = MaterialTheme.typography.titleSmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp), content = acciones)
    }
}

/** Botón redondo de 44 dp: volver, buscar, llamar… */
@Composable
fun BotonRedondo(
    icono: ImageVector,
    descripcion: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    tam: Dp = 44.dp,
    tamIcono: Dp = 22.dp,
    habilitado: Boolean = true,
    relleno: Color? = null,
    tinta: Color? = null
) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(tam)
            .presionable(i, 0.9f)
            .clip(CircleShape)
            .background(relleno ?: s.item)
            .then(if (relleno == null) Modifier.border(1.dp, s.borde, CircleShape) else Modifier)
            .clickable(i, LocalIndication.current, enabled = habilitado, role = Role.Button, onClickLabel = descripcion, onClick = alPulsar),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icono, descripcion, Modifier.size(tamIcono),
            tint = when {
                !habilitado -> (tinta ?: s.tenue).copy(alpha = 0.4f)
                tinta != null -> tinta
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

/** Una línea de apoyo: lo que acompaña a un título o a un dato. */
@Composable
fun Dato(texto: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, tam: Float = 14f, peso: FontWeight = FontWeight.Medium) {
    Text(
        texto, modifier, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = letra(tam, peso),
        color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color
    )
}

/** Título de un bloque de la pantalla («Después», «Hecho hoy») y, a la derecha, su cuenta. */
@Composable
fun CabeceraDato(titulo: String, modifier: Modifier = Modifier, extra: String = "", alerta: Boolean = false) {
    val s = LocalColores.current.superficies
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            titulo, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall,
            color = if (alerta) s.acentoTexto else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
        )
        if (extra.isNotEmpty()) Text(extra, style = EstiloMono, color = s.tenue, maxLines = 1)
    }
}

/** Punto de estado con su halo; si está vivo, el halo respira. */
@Composable
fun PuntoVivo(color: Color, modifier: Modifier = Modifier, vivo: Boolean = false, tam: Dp = 8.dp) {
    val mov = LocalMovimiento.current && vivo
    val f = if (mov) {
        val t = rememberInfiniteTransition(label = "punto")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "f").value
    } else 0f
    Box(
        modifier.size(tam).drawBehind {
            val r = size.minDimension / 2
            drawCircle(color.copy(alpha = 0.22f), radius = r + 3.5.dp.toPx())
            if (mov) drawCircle(color.copy(alpha = 0.35f * (1f - f)), radius = r + (3.5f + 6f * f).dp.toPx())
            drawCircle(color, radius = r)
        }
    )
}

/** Interruptor: pista naranja y bola oscura cuando está encendido. */
@Composable
fun Interruptor(activo: Boolean, alCambiar: (Boolean) -> Unit, habilitado: Boolean = true, descripcion: String = "") {
    val s = LocalColores.current.superficies
    val x by animateDpAsState(if (activo) 23.dp else 3.dp, Muelles.deslizar(), label = "bola")
    val pista by animateColorAsState(if (activo) RedOrange else s.segmento, Muelles.suave(), label = "pista")
    val bola by animateColorAsState(if (activo) TintaNaranja else if (s.oscuro) Color(0xFFC2C2C8) else Color.White, Muelles.suave(), label = "bolaColor")
    Box(
        Modifier
            .size(50.dp, 30.dp)
            .alpha(if (habilitado) 1f else 0.4f)
            .clip(CircleShape)
            .background(pista)
            .toggleable(activo, enabled = habilitado, role = Role.Switch, onValueChange = alCambiar)
            .then(if (descripcion.isNotEmpty()) Modifier.semantics { contentDescription = descripcion } else Modifier)
    ) {
        Box(Modifier.offset(x = x, y = 3.dp).size(24.dp).clip(CircleShape).background(bola))
    }
}

/** Elegir una de pocas cosas: la pieza elegida se desliza con muelle. */
@Composable
fun Segmentado(opciones: List<String>, elegida: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier, ancho: Dp = 76.dp) {
    val s = LocalColores.current.superficies
    val forma = RoundedCornerShape(14.dp)
    val x by animateDpAsState(ancho * elegida, Muelles.deslizar(), label = "segmento")
    Box(modifier.height(44.dp).clip(forma).background(s.relieve)) {
        Box(
            Modifier.offset(x = x).width(ancho).fillMaxHeight().padding(3.dp).clip(RoundedCornerShape(11.dp))
                .background(if (s.oscuro) Color(0xFF4A4A50) else Color.White)
        )
        Row(Modifier.fillMaxHeight()) {
            opciones.forEachIndexed { n, t ->
                val sel = n == elegida
                val color by animateColorAsState(
                    if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, Muelles.suave(), label = "c"
                )
                Box(
                    Modifier.width(ancho).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null, role = Role.Tab) { alElegir(n) },
                    contentAlignment = Alignment.Center
                ) { Text(t, color = color, style = letra(14, if (sel) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1) }
            }
        }
    }
}

/** Ficha de elección: gris suave, y en tinta (clara en oscuro) al elegirla. */
@Composable
fun Pastilla(
    texto: String,
    elegida: Boolean,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    mono: Boolean = false,
    alPulsar: () -> Unit
) {
    val s = LocalColores.current.superficies
    val fondo by animateColorAsState(if (elegida) MaterialTheme.colorScheme.secondaryContainer else s.relieve, Muelles.suave(), label = "f")
    val tinta by animateColorAsState(
        if (elegida) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface, Muelles.suave(), label = "t"
    )
    val i = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(42.dp)
            .presionable(i, 0.94f)
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .clickable(i, LocalIndication.current, role = Role.RadioButton, onClick = alPulsar)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (icono != null) Icon(icono, null, Modifier.size(17.dp), tint = tinta)
        Text(texto, color = tinta, maxLines = 1, style = letra(14.5, FontWeight.Medium, cifras = mono))
    }
}

/** Marca pequeña que no se toca: «Urgente», «Por correo», «3 fotos». */
@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier, icono: ImageVector? = null, tinta: Color = Color.Unspecified, fondo: Color = Color.Unspecified) {
    val s = LocalColores.current.superficies
    val t = if (tinta == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else tinta
    Row(
        modifier.height(30.dp).clip(RoundedCornerShape(10.dp)).background(if (fondo == Color.Unspecified) s.relieve else fondo).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icono != null) Icon(icono, null, Modifier.size(15.dp), tint = t)
        Text(texto, color = t, style = EstiloEtiqueta, maxLines = 1)
    }
}

/** El botón de la acción principal: naranja con letra casi negra. Si no es el principal, gris suave. */
@Composable
fun BotonPildora(
    texto: String,
    icono: ImageVector?,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    principal: Boolean = true,
    alto: Dp = 52.dp,
    habilitado: Boolean = true
) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    val forma = RoundedCornerShape(if (alto >= 52.dp) 18.dp else 16.dp)
    val tinta = if (principal) TintaNaranja else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .height(alto)
            .alpha(if (habilitado) 1f else 0.4f)
            .presionable(i, 0.96f)
            .clip(forma)
            .background(if (principal) RedOrange else s.relieve)
            .clickable(i, LocalIndication.current, enabled = habilitado, role = Role.Button, onClick = alPulsar)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icono != null) Icon(icono, null, Modifier.padding(end = 8.dp).size(19.dp), tint = tinta)
        Text(texto, color = tinta, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Botón secundario de 48 dp. */
@Composable
fun BotonLinea(texto: String, icono: ImageVector?, alPulsar: () -> Unit, modifier: Modifier = Modifier) =
    BotonPildora(texto, icono, alPulsar, modifier, principal = false, alto = 48.dp)

/** Campo de búsqueda. */
@Composable
fun Buscador(texto: String, alCambiar: (String) -> Unit, modifier: Modifier = Modifier, ayuda: String = "Cliente, dirección, referencia…", foco: FocusRequester? = null) {
    val s = LocalColores.current.superficies
    Row(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(s.relieve).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = s.tenue, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (texto.isEmpty()) Text(ayuda, color = s.tenue, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                texto, alCambiar, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(RedOrange),
                modifier = Modifier.fillMaxWidth().then(if (foco != null) Modifier.focusRequester(foco) else Modifier)
            )
        }
        if (texto.isNotEmpty()) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Borrar búsqueda") { alCambiar("") },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Close, "Borrar búsqueda", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// ---------------------------------------------------------------- relojes

/** false en las capturas: los relojes se quedan en la hora que se les da. */
val LocalRelojVivo = staticCompositionLocalOf { true }

/** La hora al segundo (en la app) o la que llega (en las capturas). */
@Composable
fun ahoraVivo(base: LocalDateTime): LocalDateTime {
    if (!LocalRelojVivo.current) return base
    val t by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000L - value.nano / 1_000_000L)
        }
    }
    return t
}

/** «00:41:27» a partir de una duración (no negativa). */
fun hhmmss(d: Duration): String {
    val s = maxOf(0L, d.seconds)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

/** «41:27», y con horas «1:41:27»: lo que se lee de un vistazo. */
fun crono(d: Duration): String {
    val s = maxOf(0L, d.seconds)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

/**
 * Texto en trozos de colores cuyos dígitos ruedan al cambiar (el segundero de
 * un cronómetro). Sin movimiento, texto normal.
 */
@Composable
fun TextoRodante(partes: List<Pair<String, Color>>, estilo: TextStyle, modifier: Modifier = Modifier) {
    if (!LocalMovimiento.current) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                partes.forEach { (t, c) -> pushStyle(androidx.compose.ui.text.SpanStyle(color = c)); append(t); pop() }
            },
            modifier, style = estilo, maxLines = 1
        )
        return
    }
    Row(modifier) {
        partes.forEachIndexed { np, (t, c) ->
            t.forEachIndexed { n, ch ->
                if (!ch.isDigit()) Text(ch.toString(), style = estilo, color = c)
                else AnimatedContent(
                    ch, label = "d$np-$n",
                    transitionSpec = {
                        (slideInVertically(tween(260)) { -it / 2 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically(tween(260)) { it / 2 } + fadeOut(tween(160)))
                    }
                ) { d -> Text(d.toString(), style = estilo, color = c) }
            }
        }
    }
}

/** Tiempo desde [desde], que corre al segundo. [corto]: «41:27» en vez de «00:41:27». */
@Composable
fun Cronometro(
    desde: java.time.Instant?, base: LocalDateTime, estilo: TextStyle, color: Color, colorSegundos: Color = color,
    modifier: Modifier = Modifier, corto: Boolean = false
) {
    val t = ahoraVivo(base)
    val d = if (desde == null) Duration.ZERO else Duration.between(desde, t.atZone(java.time.ZoneId.systemDefault()).toInstant())
    val texto = if (corto) crono(d) else hhmmss(d)
    TextoRodante(listOf(texto.dropLast(3) to color, texto.takeLast(3) to colorSegundos), estilo, modifier)
}

/**
 * Franja de versión nueva: oscura, con el punto naranja vivo. Un botón que
 * descarga, el avance mientras baja y «Instalar» cuando está lista.
 */
@Composable
fun FranjaActualizacion(estado: io.github.dadoga31.avisos.EstadoActualizacion, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    val e = estado
    val v = when (e) {
        is io.github.dadoga31.avisos.EstadoActualizacion.Disponible -> e.version
        is io.github.dadoga31.avisos.EstadoActualizacion.Descargando -> e.version
        is io.github.dadoga31.avisos.EstadoActualizacion.Lista -> e.version
        is io.github.dadoga31.avisos.EstadoActualizacion.Fallo -> e.version
        else -> return
    }
    val s = LocalColores.current.superficies
    val forma = RoundedCornerShape(20.dp)
    val descargando = e as? io.github.dadoga31.avisos.EstadoActualizacion.Descargando
    Column(modifier.fillMaxWidth().clip(forma).background(s.heroe)) {
        Row(Modifier.padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PuntoVivo(RedOrange, vivo = true)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Versión ${v.nombre} disponible", color = s.sobreHeroe, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (e) {
                        is io.github.dadoga31.avisos.EstadoActualizacion.Descargando -> "Descargando…"
                        is io.github.dadoga31.avisos.EstadoActualizacion.Lista -> "Lista para instalar"
                        is io.github.dadoga31.avisos.EstadoActualizacion.Fallo -> e.mensaje
                        else -> "Se descarga e instala desde aquí"
                    },
                    Modifier.padding(top = 2.dp), color = s.sobreHeroeSuave, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (descargando != null) {
                Text("${(descargando.progreso * 100).toInt()} %", Modifier.padding(horizontal = 10.dp), style = letra(16, FontWeight.SemiBold, cifras = true), color = s.sobreHeroe)
            } else {
                BotonPildora(
                    when (e) {
                        is io.github.dadoga31.avisos.EstadoActualizacion.Lista -> "Instalar"
                        is io.github.dadoga31.avisos.EstadoActualizacion.Fallo -> "Reintentar"
                        else -> "Actualizar"
                    },
                    null, alPulsar, alto = 44.dp
                )
            }
        }
        if (descargando != null) {
            Box(Modifier.fillMaxWidth().height(3.dp).background(s.sobreHeroe.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(descargando.progreso.coerceIn(0f, 1f)).background(RedOrange))
            }
        }
    }
}

/** Separación vertical. */
@Composable
fun Alto(dp: Int) = Spacer(Modifier.height(dp.dp))
