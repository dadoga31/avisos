package io.github.dadoga31.avisos.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import io.github.dadoga31.avisos.datos.Aviso
import java.time.Instant
import java.time.LocalDateTime

/** Las cuatro secciones de la barra de abajo. */
enum class Seccion(val ruta: String, val nombre: String, val icono: ImageVector, val iconoActivo: ImageVector) {
    HOY("hoy", "Hoy", Icons.Outlined.Today, Icons.Rounded.Today),
    AVISOS("avisos", "Avisos", Icons.Outlined.Inbox, Icons.Rounded.Inbox),
    RESUMEN("resumen", "Resumen", Icons.Outlined.BarChart, Icons.Rounded.BarChart),
    MAS("mas", "Más", Icons.Rounded.Menu, Icons.Rounded.Menu);

    companion object {
        fun de(ruta: String?) = entries.firstOrNull { it.ruta == ruta }

        /** Desde fuera (widget, notificaciones) aún llegan los nombres de antes. */
        fun deEnlace(ruta: String?) = de(ruta) ?: when (ruta) {
            "agenda" -> HOY
            "hechos" -> RESUMEN
            "equipo", "ajustes" -> MAS
            else -> null
        }
    }
}

private val AltoBarra = 70.dp
private val HuecoMas = 78.dp
private val TamMas = 60.dp
/** Lo que el + sobresale por encima de la barra. */
private val SubeMas = 14.dp
private val MargenBarra = 12.dp
private val FormaMas = RoundedCornerShape(21.dp)

/** Cristal: desenfoca lo que pasa por debajo (Android 12+); antes, fondo casi opaco. */
@Composable
fun estiloCristal(): HazeStyle {
    val s = LocalColores.current.superficies
    return HazeStyle(
        backgroundColor = s.pagina, tint = HazeTint(s.flotante), blurRadius = 28.dp, noiseFactor = 0.03f,
        fallbackTint = HazeTint(s.flotante.copy(alpha = 0.97f))
    )
}

/**
 * La barra de abajo: cada sección con su icono y su nombre, una pastilla que
 * se desliza detrás del icono de la sección en la que estás y, en el centro,
 * el + naranja que sobresale. Tocar el + crea un aviso; mantenerlo pulsado
 * abre el menú (nuevo correo o nuevo aviso).
 */
@Composable
fun Dock(actual: Seccion, alIr: (Seccion) -> Unit, alNuevo: () -> Unit, cristal: HazeState?, modifier: Modifier = Modifier, alMantener: () -> Unit = {}) {
    val s = LocalColores.current.superficies
    val forma = RoundedCornerShape(28.dp)
    Box(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = MargenBarra, end = MargenBarra, bottom = 10.dp).height(AltoBarra + SubeMas)
    ) {
        BoxWithConstraints(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(AltoBarra)
                .shadow(20.dp, forma, ambientColor = Color.Transparent, spotColor = Color.Black.copy(alpha = if (s.oscuro) 0.55f else 0.16f))
                .clip(forma)
                .then(if (cristal != null) Modifier.hazeChild(cristal, estiloCristal()) else Modifier.background(s.flotante.copy(alpha = 0.97f)))
                .border(1.dp, s.borde, forma)
        ) {
            val anchoPestana = (maxWidth - HuecoMas) / 4
            val n = actual.ordinal
            val centro = anchoPestana * n + anchoPestana / 2 + if (n >= 2) HuecoMas else 0.dp
            val x by animateDpAsState(centro - 30.dp, Muelles.deslizar(), label = "pastilla")
            Box(Modifier.offset(x = x, y = 10.dp).size(60.dp, 32.dp).clip(CircleShape).background(s.relieve))
            Row(Modifier.fillMaxSize()) {
                Pestana(Seccion.HOY, actual, alIr, Modifier.weight(1f))
                Pestana(Seccion.AVISOS, actual, alIr, Modifier.weight(1f))
                Spacer(Modifier.width(HuecoMas))
                Pestana(Seccion.RESUMEN, actual, alIr, Modifier.weight(1f))
                Pestana(Seccion.MAS, actual, alIr, Modifier.weight(1f))
            }
        }
        BotonMas(alNuevo, alMantener, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun Pestana(s: Seccion, actual: Seccion, alIr: (Seccion) -> Unit, modifier: Modifier) {
    val activo = s == actual
    val sup = LocalColores.current.superficies
    val color by animateColorAsState(if (activo) MaterialTheme.colorScheme.onSurface else sup.tenue, Muelles.suave(), label = "color")
    val i = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .presionable(i, 0.9f)
            .clickable(i, null, role = Role.Tab) { alIr(s) }
            .semantics { contentDescription = s.nombre; selected = activo },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.padding(top = 10.dp).size(60.dp, 32.dp), contentAlignment = Alignment.Center) {
            Icon(if (activo) s.iconoActivo else s.icono, null, Modifier.size(23.dp), tint = color)
        }
        Text(
            s.nombre, Modifier.padding(top = 3.dp).clearAndSetSemantics { }, color = color, maxLines = 1,
            style = letra(11.5, if (activo) FontWeight.SemiBold else FontWeight.Medium, 14)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun BotonMas(alPulsar: () -> Unit, alMantener: () -> Unit, modifier: Modifier) {
    val i = remember { MutableInteractionSource() }
    val vibrar = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        modifier
            .size(TamMas)
            .presionable(i, 0.9f)
            .shadow(16.dp, FormaMas, ambientColor = RedOrange, spotColor = RedOrange)
            .clip(FormaMas)
            .background(RedOrange)
            .combinedClickable(
                i, LocalIndication.current, role = Role.Button, onClickLabel = "Nuevo aviso", onClick = alPulsar,
                onLongClickLabel = "Más opciones",
                onLongClick = { vibrar.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); alMantener() }
            )
            .semantics { contentDescription = "Nuevo aviso" },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Add, null, Modifier.size(30.dp), tint = TintaNaranja)
    }
}

/**
 * El trabajo en curso, siempre a mano: una cápsula naranja sobre la barra con
 * el cronómetro y el título. Sale en las secciones que no son «Hoy» (allí ya
 * está la tarjeta grande). Tocarla abre el aviso.
 */
@Composable
private fun CapsulaEnCurso(a: Aviso, ahora: LocalDateTime, alAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val i = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = MargenBarra, end = MargenBarra, bottom = 10.dp + AltoBarra + SubeMas + 8.dp)
            .height(52.dp)
            .presionable(i, 0.97f)
            .shadow(14.dp, CircleShape, ambientColor = RedOrange, spotColor = RedOrange)
            .clip(CircleShape)
            .background(RedOrange)
            .clickable(i, LocalIndication.current, role = Role.Button, onClickLabel = "Abrir el trabajo en curso", onClick = alAbrir)
            .padding(start = 20.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PuntoVivo(TintaNaranja, vivo = true, tam = 7.dp)
        Cronometro(
            runCatching { Instant.parse(a.empezado) }.getOrNull(), ahora, letra(16, FontWeight.SemiBold, 20, cifras = true), TintaNaranja,
            modifier = Modifier.padding(start = 12.dp), corto = true
        )
        Text(
            a.titulo.ifBlank { "En curso" }, Modifier.weight(1f).padding(start = 12.dp), color = TintaNaranja, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = letra(15, FontWeight.Medium, 20)
        )
        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = TintaNaranja)
    }
}

/** Avisos de abajo («Hecho · Deshacer»), por encima de la barra. */
@Composable
fun AvisosAbajo(estado: SnackbarHostState, conMenu: Boolean, modifier: Modifier = Modifier, conCapsula: Boolean = false) {
    val oscuro = LocalColores.current.superficies.oscuro
    val abajo = when {
        conMenu && conCapsula -> 162.dp
        conMenu -> 100.dp
        else -> 100.dp
    }
    SnackbarHost(estado, modifier.navigationBarsPadding().padding(bottom = abajo)) { datos ->
        Snackbar(
            datos, shape = RoundedCornerShape(18.dp), modifier = Modifier.padding(horizontal = 12.dp),
            containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = if (oscuro) Color(0xFFC43300) else Color(0xFFFF6B38)
        )
    }
}

/**
 * Pantalla de primer nivel: fondo, barra de cristal, la cápsula del trabajo
 * en curso y el menú del +. Lo usan la app y las capturas.
 */
@Composable
fun MarcoSeccion(
    actual: Seccion,
    alIr: (Seccion) -> Unit,
    alNuevo: () -> Unit,
    snackbar: SnackbarHostState,
    mostrarMenu: Boolean = true,
    alNuevoCorreo: () -> Unit = {},
    menuMasInicial: Boolean = false,
    enCurso: Aviso? = null,
    ahora: LocalDateTime = LocalDateTime.now(),
    alAbrirEnCurso: (String) -> Unit = {},
    contenido: @Composable () -> Unit
) {
    val cristal = remember { HazeState() }
    var menuMas by remember { mutableStateOf(menuMasInicial) }
    val capsula = mostrarMenu && enCurso != null && actual != Seccion.HOY
    Box(Modifier.fillMaxSize().fondoPagina()) {
        Box(Modifier.fillMaxSize().haze(cristal)) { contenido() }
        AvisosAbajo(snackbar, conMenu = mostrarMenu, modifier = Modifier.align(Alignment.BottomCenter), conCapsula = capsula)
        AnimatedVisibility(
            capsula, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(Muelles.deslizar()) { it / 2 } + fadeIn() + scaleIn(Muelles.deslizar(), initialScale = 0.92f),
            exit = slideOutVertically(Muelles.suave()) { it / 2 } + fadeOut()
        ) {
            /* Mientras sale, el aviso ya puede no estar: se pinta el último. */
            val ultimo = remember { arrayOfNulls<Aviso>(1) }
            if (enCurso != null) ultimo[0] = enCurso
            ultimo[0]?.let { a -> CapsulaEnCurso(a, ahora, { alAbrirEnCurso(a.id) }) }
        }
        AnimatedVisibility(
            mostrarMenu, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(Muelles.suave()) { it } + fadeIn(), exit = slideOutVertically(Muelles.suave()) { it } + fadeOut()
        ) {
            Dock(actual, alIr, alNuevo, cristal, alMantener = { menuMas = true })
        }
        MenuMas(
            menuMas && mostrarMenu, cristal, { menuMas = false },
            listOf(
                OpcionMas(Icons.Rounded.MailOutline, "Nuevo correo", "A cualquier dirección, con tu firma") { menuMas = false; alNuevoCorreo() },
                OpcionMas(Icons.Rounded.Add, "Nuevo aviso", "Apuntar un trabajo") { menuMas = false; alNuevo() }
            )
        )
    }
}

class OpcionMas(val icono: ImageVector, val titulo: String, val detalle: String, val alPulsar: () -> Unit)

/**
 * Lo que sale al mantener pulsado el +: el fondo se desenfoca y oscurece,
 * una onda naranja sale del botón, las opciones suben una tras otra con
 * muelle y el + gira hasta ser una ×. Tocar fuera, la × o Atrás lo cierra.
 */
@Composable
private fun MenuMas(visible: Boolean, cristal: HazeState, alCerrar: () -> Unit, opciones: List<OpcionMas>) {
    val s = LocalColores.current.superficies
    val mov = LocalMovimiento.current
    androidx.activity.compose.BackHandler(visible, onBack = alCerrar)
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(180))) {
        Box(
            Modifier.fillMaxSize()
                .hazeChild(
                    cristal,
                    HazeStyle(
                        backgroundColor = s.pagina, tint = HazeTint(Color.Black.copy(alpha = if (s.oscuro) 0.5f else 0.34f)), blurRadius = 20.dp,
                        noiseFactor = 0.03f, fallbackTint = HazeTint(Color.Black.copy(alpha = 0.6f))
                    )
                )
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Cerrar", onClick = alCerrar)
        )
    }
    Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        /* Del borde de abajo al centro del +. */
        val centroMas = 10.dp + AltoBarra + SubeMas - TamMas / 2
        /* La onda que sale del + al abrir. */
        val onda = remember { Animatable(1f) }
        LaunchedEffect(visible) {
            if (visible && mov) { onda.snapTo(0f); onda.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        }
        if (visible && onda.value < 1f) {
            Box(
                Modifier.offset(y = 170.dp - centroMas).size(340.dp).drawBehind {
                    val r = (30.dp.toPx() + (size.minDimension / 2 - 30.dp.toPx()) * onda.value)
                    drawCircle(RedOrange.copy(alpha = 0.55f * (1f - onda.value)), radius = r, style = Stroke((3f * (1f - onda.value) + 1f).dp.toPx()))
                    drawCircle(RedOrange.copy(alpha = 0.18f * (1f - onda.value)), radius = r * 0.8f)
                }
            )
        }
        Column(
            Modifier.padding(bottom = centroMas + TamMas / 2 + 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            opciones.forEachIndexed { n, o ->
                /* La de abajo (la más cerca del +) sale primero. */
                val retraso = (opciones.size - 1 - n) * 70
                AnimatedVisibility(
                    visible,
                    enter = fadeIn(tween(180, delayMillis = retraso)) +
                        scaleIn(spring(dampingRatio = 0.62f, stiffness = 420f), initialScale = 0.55f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                        slideInVertically(spring(dampingRatio = 0.7f, stiffness = 380f)) { it },
                    exit = fadeOut(tween(120)) + scaleOut(tween(150), targetScale = 0.8f, transformOrigin = TransformOrigin(0.5f, 1f))
                ) { BotonOpcion(o) }
            }
        }
        val giro by animateFloatAsState(if (visible) 45f else 0f, Muelles.soltar(), label = "giro")
        if (visible || giro > 0.5f) {
            Box(
                Modifier.padding(bottom = centroMas - TamMas / 2).size(TamMas)
                    .shadow(16.dp, FormaMas, ambientColor = RedOrange, spotColor = RedOrange)
                    .clip(FormaMas).background(RedOrange)
                    .clickable(role = Role.Button, onClickLabel = "Cerrar", onClick = alCerrar)
                    .semantics { contentDescription = "Cerrar opciones" },
                contentAlignment = Alignment.Center
            ) {
                /* Gira el icono, no el botón: girado, el botón parecería un rombo. */
                Icon(Icons.Rounded.Add, null, Modifier.size(30.dp).graphicsLayer { rotationZ = giro }, tint = TintaNaranja)
            }
        }
    }
}

@Composable
private fun BotonOpcion(o: OpcionMas) {
    val s = LocalColores.current.superficies
    val i = remember { MutableInteractionSource() }
    val forma = RoundedCornerShape(24.dp)
    Row(
        Modifier.width(300.dp).height(72.dp).presionable(i, 0.95f)
            .shadow(22.dp, forma, ambientColor = Color.Black, spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(forma).background(s.heroe).border(1.dp, s.sobreHeroe.copy(alpha = 0.12f), forma)
            .clickable(i, LocalIndication.current, role = Role.Button, onClick = o.alPulsar)
            .padding(start = 12.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(RedOrange), contentAlignment = Alignment.Center) {
            Icon(o.icono, null, Modifier.size(24.dp), tint = TintaNaranja)
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(o.titulo, color = s.sobreHeroe, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(o.detalle, color = s.sobreHeroeSuave, style = letra(14, FontWeight.Normal, 19), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
