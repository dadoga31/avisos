package io.github.dadoga31.avisos

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import io.github.dadoga31.avisos.datos.Ajustes
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Cliente
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tema
import io.github.dadoga31.avisos.ui.AccionesAgenda
import io.github.dadoga31.avisos.ui.AccionesFicha
import io.github.dadoga31.avisos.ui.AvisosPantalla
import io.github.dadoga31.avisos.ui.AvisosTema
import io.github.dadoga31.avisos.ui.FichaPantalla
import io.github.dadoga31.avisos.ui.FiltroAvisos
import io.github.dadoga31.avisos.ui.HojaCierre
import io.github.dadoga31.avisos.ui.HoyPantalla
import io.github.dadoga31.avisos.ui.LocalMovimiento
import io.github.dadoga31.avisos.ui.LocalRelojVivo
import io.github.dadoga31.avisos.ui.MarcoSeccion
import io.github.dadoga31.avisos.ui.Seccion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Lo que se toca y se desliza en la UI «Foco» (4.0.0): la tarjeta grande de
 * «Hoy» con «Hecho» y «Empezar» a la vez, lo que llega por correo, las filas
 * que se deslizan, la hoja de cierre, la ficha y la barra de abajo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi", application = android.app.Application::class)
class GestosTest {
    @get:Rule val regla = createComposeRule()

    private val ahora = LocalDateTime.of(2026, 11, 12, 9, 41, 27)
    private val instante = ahora.atZone(ZoneId.systemDefault()).toInstant()
    private val yo = Tecnico(Tecnico.YO, "Yo")
    private val enCurso = Aviso(
        id = "a1", ref = "AV-0003", titulo = "Mantenimiento anual", fecha = "2026-11-12", hora = "09:00", duracion = "2",
        estado = Estado.EN_CURSO.id, asignadoA = Tecnico.YO, cliente = Cliente("Colegio San Pablo", "Av. de la Paz 3", "913334455"),
        empezado = ahora.minusMinutes(41).atZone(ZoneId.systemDefault()).toInstant().toString()
    )
    private val manana = Aviso(id = "a2", ref = "AV-0004", titulo = "Lector de tarjetas", fecha = "2026-11-13", hora = "08:00", estado = Estado.PROGRAMADO.id)
    private val luego = Aviso(
        id = "a3", ref = "AV-0005", titulo = "Sustitucion de camaras", fecha = "2026-11-12", hora = "11:30", duracion = "1,5",
        estado = Estado.PROGRAMADO.id, asignadoA = Tecnico.YO, cliente = Cliente("Naves Logisticas Sur")
    )
    private val tarde = Aviso(
        id = "a4", ref = "AV-0006", titulo = "Revision de sirena", fecha = "2026-11-12", hora = "16:00",
        estado = Estado.PROGRAMADO.id, asignadoA = Tecnico.YO, cliente = Cliente("Farmacia Centro")
    )
    private val deCorreo = Aviso(
        id = "a5", ref = "AV-0007", titulo = "Alarma sin cobertura en nave 3", fecha = "2026-11-12", estado = Estado.PENDIENTE.id,
        origen = "correo", descripcion = "La central no comunica desde anoche.", creado = instante.minusSeconds(600).toString(),
        cliente = Cliente("Naves Logisticas Sur", contacto = "pedro@naves.es")
    )

    private fun pantalla(contenido: @Composable () -> Unit) = regla.setContent {
        AvisosTema(Tema.CLARO) {
            CompositionLocalProvider(LocalMovimiento provides false, LocalRelojVivo provides false) { contenido() }
        }
    }

    private fun hoy(avisos: List<Aviso>, acciones: AccionesAgenda) =
        pantalla { HoyPantalla(avisos, listOf(yo), Ajustes(pistaGestos = false), ahora, acciones) }

    // ---------------------------------------------------------------- la tarjeta grande de «Hoy»

    @Test
    fun `lo que esta en curso va arriba y terminar abre el cierre`() {
        val abiertos = mutableListOf<String>()
        val cierres = mutableListOf<String>()
        val cambios = mutableListOf<Pair<String, Estado>>()
        hoy(listOf(enCurso, manana, luego), AccionesAgenda(abrir = { abiertos += it }, hecho = { cierres += it.id }, cambiarEstado = { a, e -> cambios += a.id to e }))
        regla.onNodeWithText("Mantenimiento anual").assertIsDisplayed().performClick()
        assertEquals(listOf("a1"), abiertos)
        regla.onNodeWithText("Terminar").performClick()
        assertEquals(listOf("a1"), cierres)
        /* Terminar no cierra a ciegas: pasa por la hoja (horas y qué se ha hecho). */
        assertEquals(emptyList<Pair<String, Estado>>(), cambios)
    }

    /* Pedido por el usuario: cierra el aviso en el momento en que lo hace, sin haberlo empezado antes. */
    @Test
    fun `sin empezar, hecho y empezar estan los dos a la vista`() {
        val cierres = mutableListOf<String>()
        val cambios = mutableListOf<Pair<String, Estado>>()
        hoy(listOf(luego, manana), AccionesAgenda(hecho = { cierres += it.id }, cambiarEstado = { a, e -> cambios += a.id to e }))
        regla.onNodeWithText("Hecho").assertIsDisplayed().performClick()
        assertEquals(listOf("a3"), cierres)
        regla.onNodeWithText("Empezar").assertIsDisplayed().performClick()
        assertEquals(listOf("a3" to Estado.EN_CURSO), cambios)
    }

    @Test
    fun `lo que llega por correo se responde o se queda desde hoy`() {
        val respondidos = mutableListOf<String>()
        val quedados = mutableListOf<String>()
        hoy(listOf(luego, deCorreo), AccionesAgenda(responder = { respondidos += it.id }, quedar = { quedados += it.id }))
        regla.onNodeWithText("Nuevos por correo").assertIsDisplayed()
        regla.onNodeWithText("Alarma sin cobertura en nave 3").assertIsDisplayed()
        regla.onNodeWithText("Responder").performClick()
        regla.onNodeWithText("Me lo quedo").performClick()
        assertEquals(listOf("a5"), respondidos)
        assertEquals(listOf("a5"), quedados)
    }

    // ---------------------------------------------------------------- deslizar las filas

    @Test
    fun `deslizar una fila del todo a la izquierda la da por hecha`() {
        val cambios = mutableListOf<Pair<String, Estado>>()
        hoy(listOf(luego, tarde), AccionesAgenda(cambiarEstado = { a, e -> cambios += a.id to e }))
        regla.onNodeWithText("Revision de sirena").performTouchInput { swipeLeft(startX = right - 5f, endX = left - 400f) }
        regla.waitForIdle()
        assertEquals(listOf("a4" to Estado.RESUELTO), cambios)
    }

    @Test
    fun `deslizar a medias descubre cancelar y cancelar lo manda borrar`() {
        val cancelados = mutableListOf<String>()
        val cambios = mutableListOf<Pair<String, Estado>>()
        hoy(listOf(luego, tarde), AccionesAgenda(cancelar = { cancelados += it.id }, cambiarEstado = { a, e -> cambios += a.id to e }))
        regla.onNodeWithText("Revision de sirena").performTouchInput { swipeLeft(startX = right - 5f, endX = right - 5f - 160.dp.toPx()) }
        regla.waitForIdle()
        regla.onNodeWithContentDescription("Cancelar aviso").assertIsDisplayed().performClick()
        regla.waitForIdle()
        assertEquals(listOf("a4"), cancelados)
        assertEquals(emptyList<Pair<String, Estado>>(), cambios)
    }

    @Test
    fun `deslizar a la derecha lo pone en curso`() {
        val cambios = mutableListOf<Pair<String, Estado>>()
        hoy(listOf(luego, tarde), AccionesAgenda(cambiarEstado = { a, e -> cambios += a.id to e }))
        regla.onNodeWithText("Revision de sirena").performTouchInput { swipeRight(startX = left + 5f, endX = right) }
        regla.waitForIdle()
        assertEquals(listOf("a4" to Estado.EN_CURSO), cambios)
    }

    // ---------------------------------------------------------------- la hoja de cierre

    @Test
    fun `la hoja de cierre trae las horas del cronometro y deja corregirlas`() {
        val cierres = mutableListOf<Pair<Double, String>>()
        pantalla { HojaCierre(enCurso, instante, alCerrar = { h, n -> cierres += h to n }, alFoto = {}) }
        /* 41 minutos en marcha: tres cuartos de hora. */
        regla.onNodeWithText("0,75 h").assertIsDisplayed()
        regla.onNodeWithContentDescription("Añadir un cuarto de hora").performClick()
        regla.onNodeWithText("1 h").assertIsDisplayed()
        regla.onNode(hasText("Cerrar aviso") and hasClickAction()).performClick()
        assertEquals(listOf(1.0 to ""), cierres)
    }

    @Test
    fun `sin haberlo empezado, la hoja no se inventa horas`() {
        val cierres = mutableListOf<Pair<Double, String>>()
        pantalla { HojaCierre(luego, instante, alCerrar = { h, n -> cierres += h to n }, alFoto = {}, notaInicial = "Cambiado el transformador") }
        regla.onNodeWithText("0 h").assertIsDisplayed()
        repeat(2) { regla.onNodeWithContentDescription("Añadir un cuarto de hora").performClick() }
        regla.onNode(hasText("Cerrar aviso") and hasClickAction()).performClick()
        assertEquals(listOf(0.5 to "Cambiado el transformador"), cierres)
    }

    // ---------------------------------------------------------------- la ficha

    @Test
    fun `en la ficha, sin empezar hay hecho y empezar`() {
        val estados = mutableListOf<Estado>()
        var cierres = 0
        pantalla { FichaPantalla(luego, listOf(yo), ahora, AccionesFicha(estado = { estados += it }, hecho = { cierres++ })) }
        regla.onNodeWithText("Hecho").assertIsDisplayed().performClick()
        assertEquals(1, cierres)
        regla.onNodeWithText("Empezar trabajo").assertIsDisplayed().performClick()
        assertEquals(listOf(Estado.EN_CURSO), estados)
    }

    @Test
    fun `en la ficha, lo que esta en curso se termina`() {
        val estados = mutableListOf<Estado>()
        var cierres = 0
        pantalla { FichaPantalla(enCurso, listOf(yo), ahora, AccionesFicha(estado = { estados += it }, hecho = { cierres++ })) }
        regla.onNodeWithText("Terminar").assertIsDisplayed().performClick()
        assertEquals(1, cierres)
        assertEquals(emptyList<Estado>(), estados)
    }

    /* Pedido por el usuario: contesta los avisos desde Outlook; aquí el correo va lo primero. */
    @Test
    fun `la ficha de un aviso de correo empieza por el correo`() {
        var respuestas = 0
        var reenvios = 0
        var quedados = 0
        var descartados = 0
        pantalla {
            FichaPantalla(
                deCorreo, listOf(yo), ahora,
                AccionesFicha(responder = { respuestas++ }, reenviar = { reenvios++ }, quedar = { quedados++ }, descartar = { descartados++ })
            )
        }
        regla.onNodeWithText("Responder").assertIsDisplayed().performClick()
        regla.onNodeWithText("Reenviar").assertIsDisplayed().performClick()
        regla.onNodeWithText("Me lo quedo").assertIsDisplayed().performClick()
        regla.onNodeWithText("Descartar").assertIsDisplayed().performClick()
        assertEquals(listOf(1, 1, 1, 1), listOf(respuestas, reenvios, quedados, descartados))
    }

    // ---------------------------------------------------------------- «Avisos»

    @Test
    fun `avisos busca entre abiertos y cerrados`() {
        val hecho = Aviso(id = "a9", ref = "AV-0001", titulo = "Lector de la puerta trasera", estado = Estado.RESUELTO.id, cerrado = instante.minusSeconds(86_400).toString())
        pantalla { AvisosPantalla(listOf(enCurso, manana, luego, hecho), listOf(yo), ahora, AccionesAgenda(), FiltroAvisos(texto = "lector")) }
        regla.onNodeWithText("2 resultados").assertIsDisplayed()
        regla.onNodeWithText("Lector de tarjetas").assertIsDisplayed()
        regla.onNodeWithText("Lector de la puerta trasera").assertIsDisplayed()
        assertEquals(0, regla.onAllNodesWithText("Mantenimiento anual").fetchSemanticsNodes().size)
    }

    @Test
    fun `todo aviso abierto sale en avisos`() {
        val sinFecha = Aviso(id = "a8", ref = "AV-0008", titulo = "Presupuesto de videoportero", estado = Estado.PENDIENTE.id, asignadoA = Tecnico.YO)
        val vencido = Aviso(id = "a7", ref = "AV-0002", titulo = "Detector de humo", fecha = "2026-11-10", estado = Estado.PROGRAMADO.id, asignadoA = Tecnico.YO)
        pantalla { AvisosPantalla(listOf(enCurso, manana, luego, tarde, deCorreo, sinFecha, vencido), listOf(yo), ahora, AccionesAgenda()) }
        val lista = regla.onNode(hasScrollToNodeAction())
        listOf(
            "Mantenimiento anual", "Lector de tarjetas", "Sustitucion de camaras", "Revision de sirena",
            "Alarma sin cobertura en nave 3", "Presupuesto de videoportero", "Detector de humo"
        ).forEach { titulo ->
            lista.performScrollToNode(hasText(titulo))
            regla.onNodeWithText(titulo).assertIsDisplayed()
        }
    }

    // ---------------------------------------------------------------- la barra de abajo

    @Test
    fun `la barra cambia de seccion y el + crea un aviso`() {
        val idas = mutableListOf<Seccion>()
        var nuevos = 0
        pantalla { MarcoSeccion(Seccion.HOY, { idas += it }, { nuevos++ }, SnackbarHostState()) {} }
        regla.onNodeWithContentDescription("Avisos").performClick()
        regla.onNodeWithContentDescription("Resumen").performClick()
        regla.onNodeWithContentDescription("Más").performClick()
        regla.onNodeWithContentDescription("Nuevo aviso").performClick()
        assertEquals(listOf(Seccion.AVISOS, Seccion.RESUMEN, Seccion.MAS), idas)
        assertEquals(1, nuevos)
    }

    @Test
    fun `fuera de hoy, lo que esta en curso sigue a un toque`() {
        val abiertos = mutableListOf<String>()
        pantalla { MarcoSeccion(Seccion.AVISOS, {}, {}, SnackbarHostState(), enCurso = enCurso, ahora = ahora, alAbrirEnCurso = { abiertos += it }) {} }
        regla.onNodeWithText("Mantenimiento anual").assertIsDisplayed().performClick()
        assertEquals(listOf("a1"), abiertos)
    }

    @Test
    fun `mantener pulsado el mas abre nuevo aviso y nuevo correo`() {
        var avisos = 0
        var correos = 0
        pantalla { MarcoSeccion(Seccion.HOY, {}, { avisos++ }, SnackbarHostState(), alNuevoCorreo = { correos++ }) {} }
        regla.onNodeWithContentDescription("Nuevo aviso").performTouchInput { longClick() }
        regla.waitForIdle()
        regla.onNodeWithText("Nuevo correo").assertIsDisplayed().performClick()
        regla.waitForIdle()
        assertEquals(1, correos)
        assertEquals(0, avisos)
        /* Al elegir, el menú se cierra. */
        assertEquals(0, regla.onAllNodesWithText("Nuevo correo").fetchSemanticsNodes().size)
    }
}
