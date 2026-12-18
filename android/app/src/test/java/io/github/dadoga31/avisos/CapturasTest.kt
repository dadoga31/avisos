package io.github.dadoga31.avisos

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Battery6Bar
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dadoga31.avisos.datos.AlmacenAjustes
import io.github.dadoga31.avisos.datos.Ajustes
import io.github.dadoga31.avisos.datos.Aviso
import io.github.dadoga31.avisos.datos.BaseDatos
import io.github.dadoga31.avisos.datos.Reglas
import io.github.dadoga31.avisos.datos.Repositorio
import io.github.dadoga31.avisos.datos.Tecnico
import io.github.dadoga31.avisos.datos.Tema
import io.github.dadoga31.avisos.correo.ConversorCorreo
import io.github.dadoga31.avisos.correo.MensajeCorreo
import io.github.dadoga31.avisos.datos.Adjunto
import io.github.dadoga31.avisos.ui.AccionesAgenda
import io.github.dadoga31.avisos.ui.AccionesCorreo
import io.github.dadoga31.avisos.ui.CorreoPantalla
import io.github.dadoga31.avisos.ui.RedactarPantalla
import io.github.dadoga31.avisos.ui.EstadoBuzon
import io.github.dadoga31.avisos.ui.FormCuenta
import io.github.dadoga31.avisos.ui.AccionesAjustes
import io.github.dadoga31.avisos.ui.AccionesFicha
import io.github.dadoga31.avisos.ui.AvisosPantalla
import io.github.dadoga31.avisos.ui.FiltroAvisos
import io.github.dadoga31.avisos.ui.HojaCierre
import io.github.dadoga31.avisos.ui.HoyPantalla
import io.github.dadoga31.avisos.ui.MasPantalla
import io.github.dadoga31.avisos.ui.ResumenPantalla
import io.github.dadoga31.avisos.ui.AvisosTema
import io.github.dadoga31.avisos.ui.EquipoPantalla
import io.github.dadoga31.avisos.ui.FichaPantalla
import io.github.dadoga31.avisos.ui.FormularioPantalla
import io.github.dadoga31.avisos.ui.HojaEstado
import io.github.dadoga31.avisos.ui.LocalColores
import io.github.dadoga31.avisos.ui.MarcoSeccion
import io.github.dadoga31.avisos.ui.Seccion
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Capturas de las pantallas de verdad (Compose renderizado por Robolectric),
 * a tamaño de Pixel 7, en claro y oscuro. Van a diseno/capturas-app/.
 * La barra de estado y la de gestos son de mentira, para que se vea como en el móvil.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi", application = android.app.Application::class)
class CapturasTest {
    private val ahora = LocalDateTime.of(2026, 11, 12, 9, 41, 27)
    private lateinit var avisos: List<Aviso>
    private lateinit var tecnicos: List<Tecnico>
    private val dir = File(System.getProperty("roborazzi.output.dir") ?: "build/capturas").apply { mkdirs() }

    @Before
    fun preparar() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("ajustes", Context.MODE_PRIVATE).edit().clear().commit()
        val db = BaseDatos.enMemoria(ctx)
        val reloj = Clock.fixed(ahora.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault())
        val repo = Repositorio(db.dao(), AlmacenAjustes(ctx), reloj)
        repo.datosDeEjemplo()
        avisos = db.dao().todosAhora()
        tecnicos = db.dao().tecnicosAhora().sortedBy { if (it.id == Tecnico.YO) "" else it.nombre }
        db.close()
    }

    private fun foto(nombre: String, contenido: @Composable () -> Unit) {
        for (tema in listOf(Tema.CLARO, Tema.OSCURO)) {
            captureRoboImage(File(dir, "$nombre-${tema.id}.png").path) {
                AvisosTema(tema) {
                    /* Quietas: el pulso de «en curso» es infinito y no dejaría terminar la captura. */
                    androidx.compose.runtime.CompositionLocalProvider(
                        io.github.dadoga31.avisos.ui.LocalMovimiento provides false,
                        io.github.dadoga31.avisos.ui.LocalRelojVivo provides false
                    ) {
                        Movil(contenido)
                    }
                }
            }
        }
    }

    @Composable
    private fun Movil(contenido: @Composable () -> Unit) {
        val fondo = LocalColores.current.superficies.pagina
        val tinta = MaterialTheme.colorScheme.onSurface
        Column(Modifier.fillMaxSize().background(fondo)) {
            Row(
                Modifier.fillMaxWidth().height(32.dp).padding(start = 26.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("9:41", Modifier.weight(1f), color = tinta, style = MaterialTheme.typography.labelLarge)
                listOf(Icons.Rounded.SignalCellularAlt, Icons.Rounded.Wifi, Icons.Rounded.Battery6Bar).forEach {
                    Icon(it, null, Modifier.size(17.dp), tint = tinta)
                }
            }
            Box(Modifier.weight(1f)) { contenido() }
            Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(108.dp, 4.dp).background(tinta.copy(alpha = 0.75f), RoundedCornerShape(2.dp)))
            }
        }
    }

    @Composable
    private fun Marco(s: Seccion, lista: List<Aviso> = avisos, contenido: @Composable () -> Unit) =
        MarcoSeccion(s, {}, {}, SnackbarHostState(), enCurso = Reglas.enCurso(lista).firstOrNull(), ahora = ahora, contenido = contenido)

    private val enCurso get() = avisos.first { it.estado == "en_curso" }
    private val instante get() = ahora.atZone(ZoneId.systemDefault()).toInstant()

    /** Una hoja de abajo de mentira (la de verdad es otra ventana y no sale en la captura). */
    @Composable
    private fun ConHoja(fondo: @Composable () -> Unit, hoja: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            fondo()
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.36f)))
            Surface(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = LocalColores.current.superficies.item
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                    }
                    hoja()
                }
            }
        }
    }

    private fun avisoDeCorreo() = ConversorCorreo.aAviso(
        MensajeCorreo(
            uid = "9", messageId = "<9@naves>", de = "pedro@naves.es", deNombre = "Naves Logísticas Sur",
            asunto = "URGENTE: alarma sin cobertura en nave 3", fecha = "2026-11-12T07:50:00Z",
            texto = "Buenos días,\nLa central no comunica con la CRA desde anoche y la nave está sin cobertura.\n" +
                "Llamad a Pedro al 600 11 22 33.\n\nGracias"
        ), "c1", ahora.toLocalDate()
    ).copy(ref = "AV-0008", creado = "2026-11-12T07:50:00Z",
        adjuntos = listOf(Adjunto("f1", "parte-incidencia.pdf", "application/pdf", 182_000, "x")))

    /** Sin nada en marcha y con un correo recién llegado: la tarjeta del siguiente, con «Hecho» y «Empezar». */
    private fun sinEmpezar(): List<Aviso> = avisos.map {
        if (it.estado == "en_curso") it.copy(estado = "programado", empezado = "", hora = "10:30") else it
    } + avisoDeCorreo()

    // ---------------------------------------------------------------- Hoy

    @Test
    fun hoy() = foto("1-hoy") {
        Marco(Seccion.HOY) { HoyPantalla(avisos, tecnicos, Ajustes(), ahora, AccionesAgenda(), correo = true) }
    }

    @Test
    fun hoySiguiente() = foto("2-hoy-siguiente") {
        val lista = sinEmpezar()
        Marco(Seccion.HOY, lista) { HoyPantalla(lista, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = true) }
    }

    /** «Hoy» entero (más alto que la pantalla): la tarjeta, lo del correo, el resto del día y lo hecho. */
    @Test
    @Config(qualifiers = "w412dp-h1900dp-xhdpi")
    fun hoyCompleto() = foto("3-hoy-completo") {
        val lista = sinEmpezar()
        Marco(Seccion.HOY, lista) { HoyPantalla(lista, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = true) }
    }

    /** Como en el móvil del usuario: varios en curso a la vez, llegados del correo y sin hora. */
    @Test
    fun variosEnCurso() = foto("4-hoy-varios-en-curso") {
        val empezado = ahora.minusMinutes(12).atZone(ZoneId.systemDefault()).toInstant().toString()
        val extra = listOf(
            Aviso(id = "c1", ref = "AV-0010", titulo = "Sirena exterior no suena", estado = "en_curso", origen = "correo", empezado = empezado,
                fecha = ahora.toLocalDate().toString(), cliente = io.github.dadoga31.avisos.datos.Cliente("Talleres Ruiz", "C/ Industria 4", "912345678")),
            Aviso(id = "c2", ref = "AV-0011", titulo = "Cámara del parking sin imagen", estado = "en_curso", origen = "correo", empezado = empezado,
                fecha = ahora.toLocalDate().toString(), cliente = io.github.dadoga31.avisos.datos.Cliente("Hotel Mirador"))
        )
        Marco(Seccion.HOY) { HoyPantalla(avisos + extra, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = true) }
    }

    @Test
    fun hoyVacio() = foto("5-hoy-vacio") {
        Marco(Seccion.HOY, emptyList()) { HoyPantalla(emptyList(), tecnicos, Ajustes(), ahora, AccionesAgenda()) }
    }

    @Test
    fun actualizar() = foto("6-hoy-actualizar") {
        Marco(Seccion.HOY) {
            HoyPantalla(
                avisos, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = false,
                actualizacion = io.github.dadoga31.avisos.EstadoActualizacion.Descargando(Actualizador.Version(17, "4.0.0"), 0.42f)
            )
        }
    }

    /** Mantener pulsado el +. */
    @Test
    fun menuMas() = foto("7-menu-mas") {
        MarcoSeccion(Seccion.HOY, {}, {}, SnackbarHostState(), menuMasInicial = true) {
            HoyPantalla(avisos, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = true)
        }
    }

    /** «Terminar»: las horas del cronómetro ya puestas, qué se ha hecho y cerrar. */
    @Test
    fun cierre() = foto("8-cierre") {
        ConHoja({ Marco(Seccion.HOY) { HoyPantalla(avisos, tecnicos, Ajustes(pistaGestos = false), ahora, AccionesAgenda(), correo = true) } }) {
            HojaCierre(enCurso, instante, alCerrar = { _, _ -> }, alFoto = {}, notaInicial = "Revisados los 24 detectores. Cambiada la batería de la central.")
        }
    }

    // ---------------------------------------------------------------- Avisos

    /** Con algo en curso: su cápsula sigue encima de la barra. */
    @Test
    fun avisos() = foto("9-avisos") {
        val lista = avisos + avisoDeCorreo()
        Marco(Seccion.AVISOS, lista) { AvisosPantalla(lista, tecnicos, ahora, AccionesAgenda()) }
    }

    @Test
    fun avisosBuscando() = foto("10-avisos-buscando") {
        Marco(Seccion.AVISOS, emptyList()) { AvisosPantalla(avisos, tecnicos, ahora, AccionesAgenda(), FiltroAvisos(texto = "alarma")) }
    }

    @Test
    @Config(qualifiers = "w412dp-h1700dp-xhdpi")
    fun avisosCompleto() = foto("11-avisos-completo") {
        val lista = avisos + avisoDeCorreo()
        Marco(Seccion.AVISOS, emptyList()) { AvisosPantalla(lista, tecnicos, ahora, AccionesAgenda()) }
    }

    // ---------------------------------------------------------------- la ficha

    @Test
    fun ficha() = foto("12-ficha") {
        FichaPantalla(enCurso, tecnicos, ahora, AccionesFicha())
    }

    @Test
    fun fichaSinEmpezar() = foto("13-ficha-sin-empezar") {
        FichaPantalla(avisos.first { it.abierto && it.estado == "programado" && it.fecha == ahora.toLocalDate().toString() }, tecnicos, ahora, AccionesFicha())
    }

    /** Lo primero, el correo con «Responder» y «Reenviar»; abajo, «Me lo quedo». */
    @Test
    fun fichaDeCorreo() = foto("14-ficha-correo") {
        FichaPantalla(
            avisoDeCorreo().let { it.copy(adjuntos = it.adjuntos + Adjunto("f2", "foto-central.jpg", "image/jpeg", 1_450_000, "y")) },
            tecnicos, ahora, AccionesFicha()
        )
    }

    /** La ficha entera (más alta que la pantalla) con fotos y un PDF. */
    @Test
    @Config(qualifiers = "w412dp-h1700dp-xhdpi")
    fun fichaConFotos() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val a = enCurso
        val dir = File(ctx.filesDir, "adjuntos/${a.id}").apply { mkdirs() }
        val colores = listOf(0xFF3F5E98.toInt() to 0xFFF27427.toInt(), 0xFF2B6A3C.toInt() to 0xFFE0E2E8.toInt(), 0xFF5C4033.toInt() to 0xFFFFDBCB.toInt())
        val fotos = colores.mapIndexed { i, (fondo, forma) ->
            val bmp = android.graphics.Bitmap.createBitmap(400, 400, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(bmp).apply {
                drawColor(fondo)
                drawCircle(200f, 220f, 120f - i * 20, android.graphics.Paint().apply { color = forma; isAntiAlias = true })
            }
            val f = File(dir, "foto-$i.jpg").apply { outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) } }
            Adjunto("foto$i", f.name, "image/jpeg", f.length(), "adjuntos/${a.id}/${f.name}")
        }
        val conFotos = a.copy(adjuntos = fotos + Adjunto("pdf", "parte-de-trabajo.pdf", "application/pdf", 182_000, "x"))
        foto("15-ficha-completa") {
            androidx.compose.runtime.CompositionLocalProvider(io.github.dadoga31.avisos.ui.LocalMiniaturasAlMomento provides true) {
                FichaPantalla(conFotos, tecnicos, ahora, AccionesFicha())
            }
        }
    }

    @Test
    fun hojaEstado() = foto("16-estado") {
        ConHoja({ FichaPantalla(enCurso, tecnicos, ahora, AccionesFicha()) }) { HojaEstado(enCurso) {} }
    }

    // ---------------------------------------------------------------- nuevo aviso

    @Test
    fun nuevo() = foto("17-nuevo") {
        val conocido = avisos.first { it.cliente.nombre == "Farmacia Centro" }
        FormularioPantalla(
            Aviso(id = "nuevo", titulo = "Central de alarma no comunica", fecha = ahora.toLocalDate().toString(), hora = "17:00",
                asignadoA = Tecnico.YO, prioridad = "urgente", cliente = conocido.cliente),
            esNuevo = true, tecnicos = tecnicos, clientes = Reglas.clientesConocidos(avisos), hoy = ahora.toLocalDate(),
            alGuardar = {}, alCerrar = {}, ref = "AV-0009"
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h1700dp-xhdpi")
    fun nuevoConDetalles() = foto("18-nuevo-detalles") {
        FormularioPantalla(
            Aviso(id = "nuevo", fecha = ahora.toLocalDate().toString(), asignadoA = Tecnico.YO),
            esNuevo = true, tecnicos = tecnicos, clientes = Reglas.clientesConocidos(avisos), hoy = ahora.toLocalDate(),
            alGuardar = {}, alCerrar = {}, detallesAbiertos = true, ref = "AV-0009"
        )
    }

    // ---------------------------------------------------------------- Resumen, Más y Equipo

    @Test
    fun resumen() = foto("19-resumen") {
        Marco(Seccion.RESUMEN, emptyList()) { ResumenPantalla(avisos, ahora) {} }
    }

    @Test
    fun mas() = foto("20-mas") {
        Marco(Seccion.MAS, emptyList()) {
            MasPantalla(
                Ajustes(), avisos, tecnicos, EstadoBuzon(true, "avisos@empresa.es", imap = true, activo = true, ultima = instante.minusSeconds(180).toString()),
                AccionesAjustes(), instante
            )
        }
    }

    @Test
    @Config(qualifiers = "w412dp-h1300dp-xhdpi")
    fun masCompleto() = foto("21-mas-completo") {
        Marco(Seccion.MAS, emptyList()) {
            MasPantalla(
                Ajustes(), avisos, tecnicos, EstadoBuzon(true, "avisos@empresa.es", imap = true, activo = true, ultima = instante.minusSeconds(180).toString()),
                AccionesAjustes(), instante
            )
        }
    }

    @Test
    fun equipo() = foto("22-equipo") {
        EquipoPantalla(avisos, tecnicos, ahora, {}, {}, { _, _, _ -> }, {})
    }

    // ---------------------------------------------------------------- correo

    @Test
    fun correo() = foto("23-correo") {
        CorreoPantalla(
            EstadoBuzon(true, "avisos@empresa.es", imap = true, activo = true, ultima = instante.minusSeconds(180).toString()),
            FormCuenta("avisos@empresa.es", "", "imap.empresa.es"), listOf("@boletines.es", "no-responder@banco.es"),
            AccionesCorreo(), instante
        )
    }

    /** Más → Correo entero: buzón, envío (SMTP) y firma. */
    @Test
    @Config(qualifiers = "w412dp-h2600dp-xhdpi")
    fun correoEnvio() = foto("24-correo-envio") {
        CorreoPantalla(
            EstadoBuzon(true, "avisos@seguridadnorte.es", imap = false, activo = true, ultima = instante.minusSeconds(60).toString()),
            FormCuenta("avisos@seguridadnorte.es", "", "mail.seguridadnorte.es", imap = false, puerto = "995",
                nombre = "Dani · Seguridad Norte", smtpServidor = "mail.seguridadnorte.es", copiaParaMi = true),
            emptyList(), AccionesCorreo(), instante
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h1500dp-xhdpi")
    fun responder() = foto("25-responder") {
        val a = avisoDeCorreo().copy(fecha = "2026-11-12", hora = "11:30")
        RedactarPantalla(
            a, false, ahora.toLocalDate(), null, envioListo = true, copiaInicial = true, fichero = { File(it.ruta) },
            enviando = false, error = null, alEnviar = { _, _ -> }, alCerrar = {}, alConfigurar = {}
        )
    }

    @Test
    fun correoNuevo() = foto("26-correo-nuevo") {
        RedactarPantalla(
            null, false, ahora.toLocalDate(), null, envioListo = true, copiaInicial = false, fichero = { File(it.ruta) },
            enviando = false, error = null, alEnviar = { _, _ -> }, alCerrar = {}, alConfigurar = {},
            extras = listOf(io.github.dadoga31.avisos.correo.AdjuntoEnvio(File("presupuesto.pdf"), "presupuesto-videoportero.pdf", "application/pdf"))
        )
    }
}
