package io.github.dadoga31.avisos.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Deslizar una fila. A la izquierda descubre «Cancelar» y «Hecho»; si se
 * desliza del todo, es hecho sin más (cerrar, un gesto). A la derecha, en
 * curso (o en espera si ya lo está). Al pasar cada umbral el móvil da un
 * toque. Con TalkBack, las tres cosas son acciones de la fila.
 */
@Composable
fun Deslizable(
    aviso: Aviso,
    modifier: Modifier = Modifier,
    forma: Shape = RectangleShape,
    alHecho: () -> Unit,
    alDerecha: () -> Unit,
    alCancelar: () -> Unit,
    contenido: @Composable () -> Unit
) {
    val hecho by rememberUpdatedState(alHecho)
    val derecha by rememberUpdatedState(alDerecha)
    val cancelar by rememberUpdatedState(alCancelar)
    val colores = LocalColores.current
    val s = colores.superficies
    val habilitado = aviso.abierto
    val enCurso = aviso.estadoE == Estado.EN_CURSO
    val x = remember(aviso.id) { Animatable(0f) }
    var ancho by remember { mutableIntStateOf(0) }
    var arrastrando by remember { mutableStateOf(false) }
    val densidad = LocalDensity.current
    val botones = with(densidad) { 180.dp.toPx() }
    val lleno = maxOf(botones + with(densidad) { 40.dp.toPx() }, ancho * 0.62f)
    val umbralDerecha = ancho * 0.3f
    val vibrar = LocalHapticFeedback.current
    val ambito = rememberCoroutineScope()
    fun cerrar() { ambito.launch { x.animateTo(0f, Muelles.soltar()) } }

    LaunchedEffect(ancho) {
        if (ancho == 0) return@LaunchedEffect
        snapshotFlow { x.value <= -lleno || x.value >= umbralDerecha }.collect { if (it) vibrar.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    Box(
        modifier
            .clip(forma)
            .onSizeChanged { ancho = it.width }
            .then(
                if (habilitado) Modifier.semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("Hecho") { hecho(); true },
                        CustomAccessibilityAction(if (enCurso) "En espera" else "Empezar") { derecha(); true },
                        CustomAccessibilityAction("Cancelar y borrar") { cancelar(); true }
                    )
                } else Modifier
            )
    ) {
        val v = x.value
        if (v > 0f) {
            val e = if (enCurso) Estado.EN_ESPERA else Estado.EN_CURSO
            val listo = v >= umbralDerecha
            Row(
                Modifier.matchParentSize().background(colores.de(e).color.copy(alpha = if (listo) 1f else 0.6f)).padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(if (enCurso) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = TintaNaranja)
                Text(if (enCurso) "En espera" else "Empezar", color = TintaNaranja, style = EstiloEtiqueta)
            }
        } else if (v < 0f) {
            val abierto = -v
            /* Hasta los botones, mitad y mitad; más allá, Hecho se come a Cancelar. */
            val anchoCancelar = if (abierto <= botones) abierto / 2 else (botones / 2) * (1f - ((abierto - botones) / (lleno - botones)).coerceIn(0f, 1f))
            val anchoHecho = abierto - anchoCancelar
            Row(Modifier.matchParentSize(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier.fillMaxHeight().width(with(densidad) { anchoCancelar.toDp() })
                        .background(if (s.oscuro) Color(0xFF4A4A50) else Color(0xFF66666E))
                        .clickable(role = Role.Button, onClickLabel = "Cancelar y borrar") { cancelar(); cerrar() }
                        .semantics { contentDescription = "Cancelar aviso" },
                    contentAlignment = Alignment.Center
                ) {
                    if (anchoCancelar > with(densidad) { 56.dp.toPx() }) BotonFondo(Icons.Rounded.Close, "Cancelar", Color.White)
                }
                Box(
                    Modifier.fillMaxHeight().width(with(densidad) { anchoHecho.toDp() }).background(s.ok)
                        .clickable(role = Role.Button, onClickLabel = "Dar por hecho") { hecho(); cerrar() }
                        .semantics { contentDescription = "Dar por hecho" },
                    contentAlignment = if (abierto > botones) Alignment.CenterEnd else Alignment.Center
                ) {
                    if (anchoHecho > with(densidad) { 56.dp.toPx() }) Box(Modifier.padding(end = if (abierto > botones) 26.dp else 0.dp)) {
                        BotonFondo(Icons.Rounded.Check, "Hecho", if (s.oscuro) TintaNaranja else Color.White)
                    }
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(x.value.roundToInt(), 0) }
                .draggable(
                    rememberDraggableState { d ->
                        ambito.launch { x.snapTo((x.value + d).coerceIn(-ancho.toFloat(), ancho.toFloat())) }
                    },
                    Orientation.Horizontal,
                    enabled = habilitado,
                    onDragStarted = { arrastrando = true },
                    onDragStopped = {
                        arrastrando = false
                        val fin = x.value
                        when {
                            fin >= umbralDerecha -> { derecha(); x.animateTo(0f, Muelles.soltar()) }
                            fin > 0f -> x.animateTo(0f, Muelles.soltar())
                            fin <= -lleno -> { hecho(); x.animateTo(0f, Muelles.suave()) }
                            fin <= -botones / 2 -> x.animateTo(-botones, Muelles.soltar())
                            else -> x.animateTo(0f, Muelles.soltar())
                        }
                    }
                )
        ) {
            contenido()
            /* Abierta, tocar la fila la cierra (en vez de abrir el aviso). */
            if (x.value < -1f && !arrastrando) {
                Box(Modifier.matchParentSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { cerrar() })
            }
        }
    }
}

@Composable
private fun BotonFondo(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String, tinta: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icono, null, tint = tinta, modifier = Modifier.size(23.dp))
        Text(texto, color = tinta, style = EstiloEtiqueta)
    }
}
