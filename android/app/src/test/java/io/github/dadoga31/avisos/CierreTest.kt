package io.github.dadoga31.avisos

import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tema
import io.github.dadoga31.avisos.ui.AppAvisos
import io.github.dadoga31.avisos.ui.AvisosTema
import io.github.dadoga31.avisos.ui.AvisosVM
import io.github.dadoga31.avisos.ui.LocalMovimiento
import io.github.dadoga31.avisos.ui.LocalRelojVivo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * El cierre de principio a fin, con la app entera (4.0.0): «Hecho» en un aviso
 * sin empezar abre la hoja, se ponen las horas y al cerrar queda resuelto con
 * ellas y la app vuelve a «Hoy». Lo pidió el usuario: cierra el aviso en el
 * momento en que lo hace, sin haberlo empezado antes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class CierreTest {
    @get:Rule val regla = createComposeRule()

    private fun esperar(que: () -> Boolean) {
        val limite = System.currentTimeMillis() + 5_000
        while (!que() && System.currentTimeMillis() < limite) {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
            regla.waitForIdle()
        }
    }

    @Test
    fun `hecho sin empezar pasa por la hoja y lo deja resuelto con sus horas`() {
        val app = ApplicationProvider.getApplicationContext<AvisosApp>()
        runBlocking {
            app.repositorio.borrarTodos()
            app.repositorio.asegurarYo()
            app.repositorio.guardar(Aviso(id = "c1", titulo = "Aviso para cerrar", fecha = LocalDate.now().toString(), hora = "10:00", asignadoA = Tecnico.YO))
        }
        val vm = AvisosVM(app)
        val ruta = MutableStateFlow<String?>("aviso/c1")
        regla.setContent {
            AvisosTema(Tema.CLARO) {
                CompositionLocalProvider(LocalMovimiento provides false, LocalRelojVivo provides false) {
                    val r by ruta.collectAsState()
                    AppAvisos(vm, r) { ruta.value = null }
                }
            }
        }
        regla.waitUntil(5_000) { regla.onAllNodesWithText("Empezar trabajo").fetchSemanticsNodes().isNotEmpty() }
        regla.onNodeWithText("Hecho").performClick()

        /* La hoja: nada de horas inventadas; se ponen dos cuartos. */
        val cerrar = hasText("Cerrar aviso") and hasClickAction()
        regla.waitUntil(5_000) { regla.onAllNodes(cerrar).fetchSemanticsNodes().isNotEmpty() }
        regla.onNodeWithContentDescription("Horas: 0 h").assertExists()
        repeat(2) { regla.onNodeWithContentDescription("Añadir un cuarto de hora").performClick() }
        regla.onNode(cerrar).performClick()

        esperar { runBlocking { app.repositorio.porId("c1") }?.estadoE == Estado.RESUELTO }
        val a = runBlocking { app.repositorio.porId("c1") }!!
        assertEquals(Estado.RESUELTO, a.estadoE)
        assertEquals(0.5, a.horas, 0.0)

        /* La hoja se ha ido, la ficha también, y queda «Hoy» con su lupa y la barra. */
        esperar { regla.onAllNodes(cerrar).fetchSemanticsNodes().isEmpty() && regla.onAllNodesWithText("Empezar trabajo").fetchSemanticsNodes().isEmpty() }
        assertEquals(0, regla.onAllNodes(cerrar).fetchSemanticsNodes().size)
        regla.onNodeWithContentDescription("Buscar").assertExists()
        regla.onNodeWithContentDescription("Nuevo aviso").assertExists()
    }
}
