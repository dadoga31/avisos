package io.github.dadoga31.avisos.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Tecnico
import java.time.LocalDate
import java.time.LocalDateTime

enum class VistaAvisos(val nombre: String) { TODOS("Todos"), PENDIENTES("Pendientes"), HECHOS("Hechos") }

/** Cómo se abre «Avisos»: con el teclado listo para buscar, o ya filtrado. */
data class FiltroAvisos(
    val buscar: Boolean = false,
    val vencidos: Boolean = false,
    val vista: VistaAvisos = VistaAvisos.TODOS,
    val texto: String = "",
    /** Dos peticiones iguales seguidas (la lupa de «Hoy» dos veces) tienen que contar como distintas. */
    val peticion: Int = 0
)

/** Hora y día para la columna de la izquierda de una fila. */
private fun cuando(a: Aviso, hoy: LocalDate): Pair<String, String> = when {
    a.fecha.isEmpty() -> "" to ""
    a.fecha == hoy.toString() -> a.hora to (if (a.hora.isEmpty()) "Hoy" else "")
    else -> a.hora to Reglas.dia(a.fecha, hoy)
}

/**
 * Todos los avisos en un sitio: el buscador siempre arriba, tres vistas
 * (todos, pendientes, hechos) y, dentro, grupos por urgencia y por día. Todo
 * aviso abierto sale en algún grupo. Al escribir o filtrar, los grupos dejan
 * paso a la lista de resultados (abiertos y cerrados).
 */
@Composable
fun AvisosPantalla(
    avisos: List<Aviso>,
    tecnicos: List<Tecnico>,
    ahora: LocalDateTime,
    acciones: AccionesAgenda,
    inicial: FiltroAvisos = FiltroAvisos()
) {
    val hoy = ahora.toLocalDate()
    val porId = remember(tecnicos) { tecnicos.associateBy { it.id } }
    /* Se guardan: al volver de una ficha, la búsqueda sigue como estaba. */
    var texto by rememberSaveable(inicial) { mutableStateOf(inicial.texto) }
    var vista by rememberSaveable(inicial) { mutableStateOf(inicial.vista) }
    var vencidos by rememberSaveable(inicial) { mutableStateOf(inicial.vencidos) }
    var urgentes by rememberSaveable(inicial) { mutableStateOf(false) }
    var sinAsignar by rememberSaveable(inicial) { mutableStateOf(false) }
    var enfocado by rememberSaveable(inicial) { mutableStateOf(false) }
    val resumen = remember(avisos, hoy) { Reglas.resumen(avisos, hoy) }
    val filtrando = texto.isNotBlank() || vencidos || urgentes || sinAsignar
    val foco = remember { FocusRequester() }

    /* El teclado sale una vez, al llegar desde la lupa: no cada vez que se vuelve de una ficha. */
    LaunchedEffect(inicial) {
        if (inicial.buscar && !enfocado) {
            enfocado = true
            runCatching { foco.requestFocus() }
        }
    }
    BackHandler(filtrando) { texto = ""; vencidos = false; urgentes = false; sinAsignar = false }

    @Composable
    fun Fila(
        a: Aviso, separador: Boolean, modifier: Modifier = Modifier, alerta: Boolean = Reglas.vencido(a, hoy), etiqueta: String? = null,
        /** false cuando la cabecera del grupo ya dice el día («Hoy», «Mañana»). */
        conDia: Boolean = true
    ) {
        val (hora, dia) = cuando(a, hoy)
        FilaDeslizable(a, acciones, modifier) {
            FilaAviso(
                a, if (etiqueta != null) "" else hora, dia = etiqueta ?: if (conDia || hora.isEmpty()) dia else "", detalle = detalleCon(a, porId),
                alerta = alerta && a.estadoE != Estado.EN_CURSO, separador = separador, vacio = "Sin fecha"
            ) { acciones.abrir(a.id) }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = EspacioMenu)) {
        item(key = "cabecera") {
            Column {
                CabeceraPantalla(
                    "Avisos",
                    when (resumen.abiertos) { 0 -> "Ninguno pendiente"; 1 -> "1 pendiente"; else -> "${resumen.abiertos} pendientes" }
                )
                Buscador(texto, { texto = it }, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp), foco = foco)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VistaAvisos.entries.forEach { v -> Pastilla(v.nombre, vista == v) { vista = v } }
                    if (resumen.vencidos > 0 || vencidos) Pastilla("Vencidos  ${resumen.vencidos}", vencidos, mono = true) { vencidos = !vencidos }
                    if (resumen.urgentes > 0 || urgentes) Pastilla("Urgentes  ${resumen.urgentes}", urgentes, mono = true) { urgentes = !urgentes }
                    if (resumen.sinAsignar > 0 || sinAsignar) Pastilla("Sin asignar  ${resumen.sinAsignar}", sinAsignar, mono = true) { sinAsignar = !sinAsignar }
                }
            }
        }

        if (filtrando) {
            val res = Reglas.filtrar(avisos, tecnicos, Reglas.Filtro(texto, vencidos, urgentes, sinAsignar), hoy).filter {
                when (vista) { VistaAvisos.TODOS -> true; VistaAvisos.PENDIENTES -> it.abierto; VistaAvisos.HECHOS -> !it.abierto }
            }
            item(key = "cab-res") {
                CabeceraDato(when (res.size) { 0 -> "Nada coincide"; 1 -> "1 resultado"; else -> "${res.size} resultados" })
            }
            itemsIndexed(res, key = { _, a -> "r-" + a.id }) { i, a -> Fila(a, i > 0, Modifier.animateItem()) }
            return@LazyColumn
        }

        if (vista != VistaAvisos.HECHOS) {
            val correo = Reglas.nuevosPorCorreo(avisos)
            val enCurso = Reglas.enCurso(avisos)
            val aparte = (correo + enCurso).map { it.id }.toSet()
            val grupos = Reglas.grupos(avisos.filter { it.id !in aparte }, hoy)
            val atencion = grupos.firstOrNull { it.clave == "vencidos" }?.avisos.orEmpty()

            if (atencion.isNotEmpty() || correo.isNotEmpty()) {
                item(key = "cab-atencion") { CabeceraDato("Requieren atención", alerta = true, extra = "${atencion.size + correo.size}") }
                itemsIndexed(atencion, key = { _, a -> "v-" + a.id }) { i, a -> Fila(a, i > 0, Modifier.animateItem(), alerta = true) }
                itemsIndexed(correo, key = { _, a -> "c-" + a.id }) { i, a ->
                    Fila(a, i > 0 || atencion.isNotEmpty(), Modifier.animateItem(), alerta = false, etiqueta = "Correo")
                }
            }
            if (enCurso.isNotEmpty()) {
                item(key = "cab-encurso") { CabeceraDato("En curso", extra = "${enCurso.size}") }
                itemsIndexed(enCurso, key = { _, a -> "e-" + a.id }) { i, a -> Fila(a, i > 0, Modifier.animateItem()) }
            }
            grupos.filter { it.clave != "vencidos" && it.avisos.isNotEmpty() }.forEach { g ->
                item(key = "cab-" + g.clave) { CabeceraDato(g.titulo, extra = "${g.avisos.size}") }
                itemsIndexed(g.avisos, key = { _, a -> g.clave + "-" + a.id }) { i, a ->
                    Fila(a, i > 0, Modifier.animateItem(), conDia = g.clave != "hoy" && g.clave != "manana")
                }
            }
            if (avisos.none { it.abierto }) {
                item(key = "aldia") {
                    Column(Modifier.fillMaxWidth().padding(start = Margen, end = Margen, top = 28.dp)) {
                        Text(if (avisos.isEmpty()) "Sin avisos" else "Todo al día", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (avisos.isEmpty()) "Crea el primero con el +." else "No queda ningún aviso pendiente.",
                            Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (vista != VistaAvisos.PENDIENTES) {
            val cerrados = avisos.filter { !it.abierto }.sortedByDescending { it.cerrado }
            val visibles = if (vista == VistaAvisos.TODOS) cerrados.take(8) else cerrados
            if (cerrados.isNotEmpty()) {
                item(key = "cab-hechos") { CabeceraDato("Hechos", extra = "${cerrados.size}") }
                itemsIndexed(visibles, key = { _, a -> "h-" + a.id }) { i, a ->
                    FilaAviso(
                        a, "", Modifier.animateItem(), separador = i > 0,
                        detalle = listOfNotNull(a.cliente.nombre.ifBlank { null }, Reglas.diaDe(a.cerrado)?.let { Reglas.dia(it.toString(), hoy) }).joinToString(" · ")
                    ) { acciones.abrir(a.id) }
                }
                if (visibles.size < cerrados.size) item(key = "mas-hechos") {
                    FilaEnlace("Ver los ${cerrados.size} hechos", Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) { vista = VistaAvisos.HECHOS }
                }
            } else if (vista == VistaAvisos.HECHOS) {
                item(key = "sin-hechos") {
                    Text(
                        "Aquí irán los avisos que des por hechos.", Modifier.fillMaxWidth().padding(start = Margen, end = Margen, top = 28.dp),
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
