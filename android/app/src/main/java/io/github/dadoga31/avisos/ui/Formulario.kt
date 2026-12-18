package io.github.dadoga31.avisos.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Cliente
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Prioridad
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Sistema
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tipo
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Apuntar un aviso en cuatro cosas: qué pasa (se puede dictar), el cliente
 * (al elegir uno conocido se rellenan su dirección y su teléfono), cuándo y
 * para quién. Lo demás (prioridad, tipo, sistema, dirección, horas previstas)
 * va en «Más detalles», que al editar sale abierto. El botón de crear queda
 * abajo, al pulgar. [ref]: la referencia que tendrá el aviso nuevo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormularioPantalla(
    inicial: Aviso,
    esNuevo: Boolean,
    tecnicos: List<Tecnico>,
    clientes: List<Pair<Cliente, String>>,
    hoy: LocalDate,
    alGuardar: (Aviso) -> Unit,
    alCerrar: () -> Unit,
    detallesAbiertos: Boolean = !esNuevo,
    ref: String = ""
) {
    var a by remember { mutableStateOf(inicial) }
    var detalles by remember { mutableStateOf(detallesAbiertos) }
    var deAviso by remember { mutableStateOf("") }
    var escribiendoCliente by remember { mutableStateOf(false) }
    var pedirFecha by remember { mutableStateOf(false) }
    var pedirHora by remember { mutableStateOf(false) }
    val contexto = LocalContext.current
    val s = LocalColores.current.superficies

    val dictado = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { dicho ->
            a = a.copy(titulo = (a.titulo.trim() + " " + dicho.replaceFirstChar { it.uppercase() }).trim())
        }
    }

    fun guardar() {
        var final = a.copy(titulo = a.titulo.trim())
        /* Un aviso nuevo con fecha y técnico ya está programado. */
        if (esNuevo && final.estadoE == Estado.PENDIENTE && final.fecha.isNotEmpty() && final.asignadoA.isNotEmpty()) {
            final = final.copy(estado = Estado.PROGRAMADO.id)
        }
        alGuardar(final)
    }

    Column(Modifier.fillMaxSize().fondoPagina().navigationBarsPadding().imePadding()) {
        BarraPantalla(
            if (esNuevo) "Nuevo aviso" + (if (ref.isNotEmpty()) " · $ref" else "") else "Editar ${a.ref}".trim(), alCerrar,
            iconoVolver = Icons.Rounded.Close, descripcionVolver = "Cerrar sin guardar"
        )

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Bloque("¿Qué pasa?", primero = true) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(s.relieve).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    /* Dos líneas: en una, lo que se dicta se cortaba. */
                    CampoTexto(
                        a.titulo, { a = a.copy(titulo = it) }, "Describe la avería o el trabajo",
                        letra(20, FontWeight.SemiBold, 27, -0.2), Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp).heightIn(min = 54.dp), lineas = 3, linea = false,
                        teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    )
                    BotonRedondo(
                        Icons.Rounded.Mic, "Dictar", {
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                                .putExtra(RecognizerIntent.EXTRA_PROMPT, "¿Qué pasa?")
                            try { dictado.launch(i) } catch (_: ActivityNotFoundException) {
                                Toast.makeText(contexto, "Este móvil no tiene dictado por voz", Toast.LENGTH_SHORT).show()
                            }
                        },
                        Modifier.padding(start = 8.dp, top = 4.dp), tam = 48.dp, relleno = s.item
                    )
                }
            }

            Bloque("Cliente") {
                Caja {
                    CampoTexto(
                        a.cliente.nombre,
                        { a = a.copy(cliente = a.cliente.copy(nombre = it)); deAviso = ""; escribiendoCliente = true },
                        "Nombre del cliente", letra(17, FontWeight.Medium, 23), linea = false,
                        teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                    )
                }
                val q = Reglas.normalizar(a.cliente.nombre)
                val sugerencias = if (!escribiendoCliente || q.length < 2) emptyList() else clientes.filter {
                    Reglas.normalizar(it.first.nombre).contains(q) && Reglas.normalizar(it.first.nombre) != q
                }.take(4)
                AnimatedVisibility(sugerencias.isNotEmpty()) {
                    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        sugerencias.forEachIndexed { n, (cl, r) ->
                            Row(
                                Modifier.fillMaxWidth().tarjeta(formaEnGrupo(n, sugerencias.size))
                                    .clickable { a = a.copy(cliente = cl); deAviso = r; escribiendoCliente = false }
                                    .heightIn(min = 56.dp).padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(cl.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Dato(listOf(cl.direccion, cl.telefono).filter { it.isNotBlank() }.joinToString(" · "), tam = 13.5f, peso = FontWeight.Normal)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(22.dp), tint = s.tenue)
                            }
                        }
                    }
                }
                val datos = listOf(a.cliente.direccion, a.cliente.telefono).filter { it.isNotBlank() }
                if (datos.isNotEmpty() && !detalles && sugerencias.isEmpty()) {
                    Row(Modifier.padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (deAviso.isNotEmpty()) Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(end = 6.dp).size(15.dp), tint = s.acentoTexto)
                        Dato(datos.joinToString(" · ") + if (deAviso.isNotEmpty()) " (del $deAviso)" else "", tam = 13.5f, peso = FontWeight.Normal)
                    }
                }
            }

            Bloque("Cuándo") {
                val d = runCatching { LocalDate.parse(a.fecha) }.getOrNull()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pastilla("Hoy", d == hoy) { a = a.copy(fecha = hoy.toString()) }
                    Pastilla("Mañana", d == hoy.plusDays(1)) { a = a.copy(fecha = hoy.plusDays(1).toString()) }
                    val otro = d != null && d != hoy && d != hoy.plusDays(1)
                    Pastilla(if (otro) Reglas.dia(a.fecha, hoy) else "Otro día", otro, icono = Icons.Rounded.CalendarMonth) { pedirFecha = true }
                    Pastilla("Sin fecha", d == null) { a = a.copy(fecha = "", hora = "") }
                    if (d != null) Pastilla(a.hora.ifEmpty { "Poner hora" }, a.hora.isNotEmpty(), icono = Icons.Rounded.Schedule, mono = true) { pedirHora = true }
                }
            }

            Bloque("Para quién") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tecnicos.forEach { t ->
                        Pastilla(if (t.id == Tecnico.YO) "Para mí" else t.nombre.substringBefore(' '), a.asignadoA == t.id) { a = a.copy(asignadoA = t.id) }
                    }
                    Pastilla("Sin asignar", a.asignadoA.isEmpty()) { a = a.copy(asignadoA = "") }
                }
            }

            /* Lo que no hace falta para apuntar el aviso. */
            val giro by animateFloatAsState(if (detalles) 180f else 0f, Muelles.suave(), label = "giro")
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) { detalles = !detalles }.heightIn(min = 56.dp).padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Más detalles", style = MaterialTheme.typography.titleSmall)
                    if (!detalles) Dato(
                        listOf(a.prioridadE.nombre, a.tipoE.nombre, a.sistemaE.nombre).joinToString(" · "), tam = 13.5f, peso = FontWeight.Normal,
                        color = if (a.prioridadE == Prioridad.URGENTE) s.acentoTexto else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.ExpandMore, if (detalles) "Ocultar" else "Mostrar", Modifier.rotate(giro), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(detalles) {
                Column {
                    Bloque("Prioridad", primero = true) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Prioridad.entries.forEach { p -> Pastilla(p.nombre, a.prioridad == p.id) { a = a.copy(prioridad = p.id) } }
                        }
                    }
                    Bloque("Tipo") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tipo.entries.forEach { t -> Pastilla(t.nombre, a.tipo == t.id) { a = a.copy(tipo = t.id) } }
                        }
                    }
                    Bloque("Sistema") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Sistema.entries.forEach { st -> Pastilla(st.nombre, a.sistema == st.id) { a = a.copy(sistema = st.id) } }
                        }
                    }
                    Bloque("Descripción") {
                        Caja {
                            CampoTexto(a.descripcion, { a = a.copy(descripcion = it) }, "Qué hay que hacer", MaterialTheme.typography.bodyLarge,
                                Modifier.heightIn(min = 68.dp), lineas = 6, linea = false, teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                        }
                    }
                    Bloque("Dirección") {
                        Caja {
                            CampoTexto(a.cliente.direccion, { a = a.copy(cliente = a.cliente.copy(direccion = it)) }, "Calle, número, población",
                                MaterialTheme.typography.bodyLarge, linea = false, teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                        }
                    }
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Rotulo("Teléfono")
                            Caja {
                                CampoTexto(a.cliente.telefono, { a = a.copy(cliente = a.cliente.copy(telefono = it)) }, "600 00 00 00",
                                    EstiloMono.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize), linea = false, teclado = KeyboardOptions(keyboardType = KeyboardType.Phone))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Rotulo("Contacto")
                            Caja {
                                CampoTexto(a.cliente.contacto, { a = a.copy(cliente = a.cliente.copy(contacto = it)) }, "Quién atiende",
                                    MaterialTheme.typography.bodyLarge, linea = false, teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                            }
                        }
                    }
                    /* Coma decimal: texto con teclado decimal, no número. */
                    Bloque("Horas previstas") {
                        Caja {
                            CampoTexto(a.duracion, { a = a.copy(duracion = it.filter { c -> c.isDigit() || c == ',' || c == '.' }) }, "1,5",
                                EstiloMono.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize), linea = false, teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        val listo = a.titulo.isNotBlank()
        BotonPildora(
            if (esNuevo) "Crear aviso" else "Guardar cambios", Icons.Rounded.Check, { guardar() },
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 8.dp).fillMaxWidth(), alto = 58.dp, habilitado = listo
        )
    }

    if (pedirFecha) {
        DialogoFecha(runCatching { LocalDate.parse(a.fecha) }.getOrNull() ?: hoy, alElegir = { a = a.copy(fecha = it.toString()) }, alCerrar = { pedirFecha = false })
    }
    if (pedirHora) {
        DialogoHora(
            runCatching { LocalTime.parse(a.hora) }.getOrNull(),
            alElegir = { a = a.copy(hora = it?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "") },
            alCerrar = { pedirHora = false }
        )
    }
}

@Composable
private fun Rotulo(titulo: String, arriba: androidx.compose.ui.unit.Dp = 22.dp) = Text(
    titulo, Modifier.padding(start = 4.dp, top = arriba, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
)

/** Un apartado del formulario: su nombre en una línea y debajo lo que se rellena. */
@Composable
private fun Bloque(titulo: String, primero: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Rotulo(titulo, if (primero) 6.dp else 22.dp)
        contenido()
    }
}

/** La caja gris en la que se escribe. */
@Composable
private fun Caja(contenido: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(16.dp)).background(LocalColores.current.superficies.relieve)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) { contenido() }
}

/**
 * Campo de texto sin adornos propios. Con [linea], una línea fina debajo que
 * se vuelve naranja al escribir (así va en la pantalla de redactar); sin ella,
 * lo normal es meterlo en una [Caja].
 */
@Composable
internal fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    ayuda: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
    lineas: Int = 1,
    linea: Boolean = true,
    teclado: KeyboardOptions = KeyboardOptions.Default
) {
    val s = LocalColores.current.superficies
    var foco by remember { mutableStateOf(false) }
    val color by animateColorAsState(if (foco) RedOrange else s.borde, Muelles.suave(), label = "linea")
    BasicTextField(
        valor, alCambiar, modifier.fillMaxWidth().onFocusChanged { foco = it.isFocused },
        textStyle = estilo.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(RedOrange),
        keyboardOptions = teclado,
        singleLine = lineas == 1,
        minLines = if (lineas > 1 && linea) lineas else 1,
        maxLines = if (lineas == 1) 1 else maxOf(lineas, 8),
        decorationBox = { campo ->
            Column {
                Box {
                    if (valor.isEmpty()) Text(ayuda, style = estilo, color = s.tenue, maxLines = if (lineas == 1) 1 else 2, overflow = TextOverflow.Ellipsis)
                    campo()
                }
                if (linea) Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(if (foco) 2.dp else 1.dp).background(color))
            }
        }
    )
}
