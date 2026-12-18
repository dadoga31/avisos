package io.github.dadoga31.avisos.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Reglas
import kotlinx.coroutines.delay
import java.time.Instant

/** «0,25 h», «1,5 h», «2 h»: las horas de la hoja van de cuarto en cuarto y hay que verlas enteras. */
fun horasCuartos(h: Double): String {
    val cent = Math.round(h * 100)
    val texto = when {
        cent % 100 == 0L -> "${cent / 100}"
        cent % 10 == 0L -> "${cent / 100},${(cent % 100) / 10}"
        else -> "${cent / 100},${(cent % 100).toString().padStart(2, '0')}"
    }
    return "$texto h"
}

/**
 * La hoja de cierre: las horas (ya puestas, del cronómetro) con − y +, qué se
 * ha hecho (opcional; se puede dictar), una foto si hace falta y el botón de
 * cerrar. Todo al alcance del pulgar: dar por hecho un aviso es un toque para
 * abrirla y otro para confirmar.
 */
@Composable
fun HojaCierre(
    aviso: Aviso,
    ahora: Instant,
    alCerrar: (horas: Double, nota: String) -> Unit,
    alFoto: () -> Unit,
    modifier: Modifier = Modifier,
    notaInicial: String = ""
) {
    val s = LocalColores.current.superficies
    val contexto = LocalContext.current
    val crono = remember(aviso.id) { Reglas.horasCronometro(aviso, ahora) }
    var horas by rememberSaveable(aviso.id) { mutableStateOf(Reglas.horasTrabajadas(aviso, ahora)) }
    var nota by rememberSaveable(aviso.id) { mutableStateOf(notaInicial) }
    val dictado = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { dicho ->
            nota = (nota.trim() + " " + dicho.replaceFirstChar { it.uppercase() }).trim()
        }
    }
    Column(modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = Margen, end = Margen, bottom = 16.dp)) {
        Text("Cerrar aviso", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Text(
            listOf(aviso.ref, aviso.titulo).filter { it.isNotBlank() }.joinToString(" · "), Modifier.padding(top = 2.dp),
            style = letra(15, FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
        )

        Row(Modifier.fillMaxWidth().padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            BotonRedondo(Icons.Rounded.Remove, "Quitar un cuarto de hora", { horas = maxOf(0.0, horas - 0.25) }, tam = 56.dp, tamIcono = 24.dp, habilitado = horas > 0, relleno = s.relieve)
            Column(Modifier.widthIn(min = 168.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    horasCuartos(horas), Modifier.semantics { contentDescription = "Horas: " + horasCuartos(horas) },
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"), textAlign = TextAlign.Center, maxLines = 1
                )
                Text(
                    when {
                        crono > 0 && aviso.horas > 0 -> horasCuartos(aviso.horas) + " apuntadas + " + horasCuartos(crono) + " ahora"
                        crono > 0 -> "Según el cronómetro"
                        else -> "Horas trabajadas"
                    },
                    style = letra(13.5, FontWeight.Medium, 18), color = s.tenue, maxLines = 1
                )
            }
            BotonRedondo(Icons.Rounded.Add, "Añadir un cuarto de hora", { horas += 0.25 }, tam = 56.dp, tamIcono = 24.dp, relleno = s.relieve)
        }

        Text("Qué has hecho", Modifier.padding(top = 24.dp, bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(RoundedCornerShape(18.dp)).background(s.relieve).padding(16.dp)) {
            if (nota.isEmpty()) Text("Opcional: lo que has cambiado, lo que queda pendiente…", style = MaterialTheme.typography.bodyLarge, color = s.tenue)
            BasicTextField(
                nota, { nota = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Qué has hecho" },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(RedOrange), maxLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fotos = aviso.adjuntos.count { it.esImagen }
            BotonLinea(
                when (fotos) { 0 -> "Añadir foto"; 1 -> "1 foto · otra"; else -> "$fotos fotos · otra" },
                Icons.Rounded.PhotoCamera, alFoto, Modifier.weight(1f)
            )
            BotonLinea(
                "Dictar", Icons.Rounded.Mic, {
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "¿Qué has hecho?")
                    try { dictado.launch(i) } catch (_: ActivityNotFoundException) {
                        Toast.makeText(contexto, "Este móvil no tiene dictado por voz", Toast.LENGTH_SHORT).show()
                    }
                },
                Modifier.weight(1f)
            )
        }
        BotonPildora("Cerrar aviso", Icons.Rounded.Check, { alCerrar(horas, nota.trim()) }, Modifier.fillMaxWidth().padding(top = 16.dp), alto = 58.dp)
    }
}

/**
 * El momento de cerrar: el círculo naranja salta, la marca se dibuja y la
 * pantalla dice «Hecho». Dura lo justo (menos de dos segundos) y se quita
 * tocando. Sin animaciones no sale: se pasa directamente a lo siguiente.
 */
@Composable
fun Celebracion(detalle: String, alTerminar: () -> Unit) {
    val terminar by rememberUpdatedState(alTerminar)
    if (!LocalMovimiento.current) {
        LaunchedEffect(Unit) { terminar() }
        return
    }
    val s = LocalColores.current.superficies
    val fondo = remember { Animatable(0f) }
    val circulo = remember { Animatable(0f) }
    val marca = remember { Animatable(0f) }
    val texto = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fondo.animateTo(1f, tween(160))
        circulo.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 300f))
    }
    LaunchedEffect(Unit) {
        delay(220)
        marca.animateTo(1f, tween(380))
    }
    LaunchedEffect(Unit) {
        delay(300)
        texto.animateTo(1f, tween(360))
        delay(1050)
        fondo.animateTo(0f, tween(220))
        terminar()
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = fondo.value }.background(s.pagina)
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Seguir") { terminar() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(132.dp).graphicsLayer { scaleX = circulo.value; scaleY = circulo.value }.drawBehind {
                    drawCircle(RedOrange.copy(alpha = 0.18f), radius = size.minDimension / 2 + 14.dp.toPx())
                    drawCircle(RedOrange)
                    val trazo = Path().apply {
                        moveTo(size.width * 0.30f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.66f)
                        lineTo(size.width * 0.71f, size.height * 0.37f)
                    }
                    val medida = PathMeasure().apply { setPath(trazo, false) }
                    val parte = Path()
                    medida.getSegment(0f, medida.length * marca.value, parte, true)
                    drawPath(parte, TintaNaranja, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            )
            Text(
                "Hecho", Modifier.padding(top = 28.dp).graphicsLayer { alpha = texto.value; translationY = (1f - texto.value) * 16.dp.toPx() },
                style = MaterialTheme.typography.displaySmall
            )
            if (detalle.isNotEmpty()) Text(
                detalle, Modifier.padding(top = 6.dp, start = 32.dp, end = 32.dp).graphicsLayer { alpha = texto.value },
                style = letra(16, FontWeight.Medium, cifras = true), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
