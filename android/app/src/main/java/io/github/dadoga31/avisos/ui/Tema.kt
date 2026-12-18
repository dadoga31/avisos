package io.github.dadoga31.avisos.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dadoga31.avisos.R
import io.github.dadoga31.avisos.datos.Estado
import io.github.dadoga31.avisos.datos.Tema

/*
 * Diseño «Foco» (4.0.0). La paleta sigue siendo la del usuario: Off-White
 * #F9F9F9, Matte Black #28282B y Red Orange #FF4200. La interfaz es neutra y
 * el naranja queda para lo que se puede hacer y para lo que está en curso.
 *
 * Contraste: #FF4200 sobre el Off-White da 3,3:1, que no vale para texto
 * pequeño. Los botones naranjas llevan letra casi negra (TintaNaranja) y el
 * texto naranja usa [Superficies.acentoTexto], más oscuro en claro (#C43300,
 * 5,4:1) y más claro en oscuro (#FF6B38). Los tres niveles de texto (tinta,
 * onSurfaceVariant y tenue) pasan de 4,5:1 en los dos modos.
 */

val RedOrange = Color(0xFFFF4200)
val OffWhite = Color(0xFFF9F9F9)
val MatteBlack = Color(0xFF28282B)

/** Letra sobre naranja: casi negra, con un punto de rojo. */
val TintaNaranja = Color(0xFF1A0600)

/** Texto secundario sobre naranja. */
val TintaNaranjaSuave = Color(0xFF3A0E00)

private val Claro = lightColorScheme(
    primary = RedOrange, onPrimary = TintaNaranja,
    primaryContainer = Color(0xFFFFE3D6), onPrimaryContainer = Color(0xFF6B1D00),
    /* Lo elegido (fichas, segmentos) va en Matte Black. */
    secondary = MatteBlack, onSecondary = OffWhite,
    secondaryContainer = MatteBlack, onSecondaryContainer = OffWhite,
    tertiary = Color(0xFF9A6200), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0D2), onTertiaryContainer = Color(0xFF5C3A00),
    error = Color(0xFFC43300), onError = Color.White,
    errorContainer = Color(0xFFFFE3D6), onErrorContainer = Color(0xFF6B1D00),
    background = OffWhite, onBackground = MatteBlack,
    surface = OffWhite, onSurface = MatteBlack,
    surfaceVariant = Color(0xFFEEEEF0), onSurfaceVariant = Color(0xFF54545B),
    outline = Color(0xFF8E8E96), outlineVariant = Color(0xFFE2E2E5),
    inverseSurface = MatteBlack, inverseOnSurface = OffWhite, inversePrimary = Color(0xFFFF6B38),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF4F4F5),
    surfaceContainerHighest = Color(0xFFEEEEF0), surfaceDim = Color(0xFFE6E6E9), surfaceBright = OffWhite,
    scrim = Color.Black
)

private val Oscuro = darkColorScheme(
    primary = RedOrange, onPrimary = TintaNaranja,
    primaryContainer = Color(0xFF5A1E08), onPrimaryContainer = Color(0xFFFFD9C9),
    secondary = OffWhite, onSecondary = MatteBlack,
    secondaryContainer = OffWhite, onSecondaryContainer = MatteBlack,
    tertiary = Color(0xFFFFB020), onTertiary = TintaNaranja,
    tertiaryContainer = Color(0xFF4A3410), onTertiaryContainer = Color(0xFFFFD58A),
    error = Color(0xFFFF6B38), onError = TintaNaranja,
    errorContainer = Color(0xFF5A1E08), onErrorContainer = Color(0xFFFFD9C9),
    background = Color(0xFF141416), onBackground = OffWhite,
    surface = Color(0xFF141416), onSurface = OffWhite,
    surfaceVariant = Color(0xFF2B2B2F), onSurfaceVariant = Color(0xFFC2C2C8),
    outline = Color(0xFF7C7C84), outlineVariant = Color(0xFF34343A),
    inverseSurface = OffWhite, inverseOnSurface = MatteBlack, inversePrimary = Color(0xFFC43300),
    surfaceContainerLowest = Color(0xFF0F0F11), surfaceContainerLow = Color(0xFF1F1F22),
    surfaceContainer = Color(0xFF1F1F22), surfaceContainerHigh = Color(0xFF26262A),
    surfaceContainerHighest = Color(0xFF2B2B2F), surfaceDim = Color(0xFF0F0F11), surfaceBright = Color(0xFF34343A),
    scrim = Color.Black
)

// ---------------------------------------------------------------- tipografía

/** Una sola letra para todo: Geist (OFL), con los cuatro pesos que se usan. */
val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold)
)

/** Estilo de texto en Geist. [cifras]: números de ancho fijo, para horas y cronómetros que no bailen. */
fun letra(tam: Number, peso: FontWeight = FontWeight.Normal, alto: Number? = null, espacio: Double = 0.0, cifras: Boolean = false) = TextStyle(
    fontFamily = Geist, fontSize = tam.toFloat().sp, lineHeight = (alto?.toFloat() ?: (tam.toFloat() * 1.32f)).sp, fontWeight = peso,
    letterSpacing = espacio.sp, fontFeatureSettings = if (cifras) "tnum" else null
)

val Tipografia = Typography(
    displayLarge = letra(54, FontWeight.Bold, 58, -2.0, cifras = true),
    displayMedium = letra(44, FontWeight.Bold, 48, -1.5),
    displaySmall = letra(36, FontWeight.Bold, 40, -1.0),
    headlineLarge = letra(28, FontWeight.SemiBold, 34, -0.6),
    headlineMedium = letra(24, FontWeight.SemiBold, 30, -0.4),
    headlineSmall = letra(22, FontWeight.SemiBold, 28, -0.3),
    titleLarge = letra(20, FontWeight.SemiBold, 26, -0.2),
    titleMedium = letra(17, FontWeight.SemiBold, 23, -0.1),
    titleSmall = letra(15, FontWeight.SemiBold, 20),
    bodyLarge = letra(16, FontWeight.Normal, 23),
    bodyMedium = letra(14.5, FontWeight.Normal, 20),
    bodySmall = letra(13, FontWeight.Normal, 18),
    labelLarge = letra(15, FontWeight.SemiBold, 20),
    labelMedium = letra(13, FontWeight.Medium, 18),
    labelSmall = letra(12, FontWeight.Medium, 16)
)

/** Texto de apoyo de una línea: «AV-0003 · En curso», lo que va bajo un título. */
val EstiloDato = letra(14, FontWeight.Medium, 19)

/** Lo que va en una ficha o botón pequeño. */
val EstiloEtiqueta = letra(13, FontWeight.SemiBold, 17)

/** Horas, referencias y cantidades: mismas letras, cifras de ancho fijo. */
val EstiloMono = letra(14, FontWeight.Medium, 19, cifras = true)

val Formas = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

// ---------------------------------------------------------------- colores propios

/**
 * Colores de un estado. [color]: la marca (iconos, rellenos). [texto]: para
 * texto pequeño con contraste suficiente. [fondo]/[sobreFondo]: el recuadro
 * del icono del estado.
 */
@Immutable
data class ColorEstado(val color: Color, val texto: Color, val fondo: Color, val sobreFondo: Color)

@Immutable
data class Superficies(
    /** Fondo de las pantallas. */
    val pagina: Color,
    /** Tarjetas y filas agrupadas. */
    val item: Color,
    /** Un escalón más: fichas, campos, botones secundarios. */
    val relieve: Color,
    /** Barras flotantes (menú, barra de la ficha), con desenfoque detrás. */
    val flotante: Color,
    /** Línea fina entre filas y alrededor de las tarjetas. */
    val borde: Color,
    /** Tramos sin hacer de la barra del día. */
    val segmento: Color,
    /** La tarjeta de lo siguiente: Matte Black en los dos modos. */
    val heroe: Color,
    val sobreHeroe: Color,
    val sobreHeroeSuave: Color,
    /** Naranja para texto (el puro no llega al contraste mínimo). */
    val acentoTexto: Color,
    val oscuro: Boolean,
    /** Velo naranja de lo que pide atención. */
    val tinte: Color,
    /** Lo que va bien (correo escuchando, hecho). */
    val ok: Color,
    /** Tercer nivel de texto: horas pasadas, ayudas, iconos apagados. */
    val tenue: Color
)

@Immutable
data class ColoresAvisos(val estados: Map<Estado, ColorEstado>, val superficies: Superficies) {
    fun de(e: Estado) = estados.getValue(e)
}

private fun estado(color: Color, texto: Color, oscuro: Boolean) =
    ColorEstado(color, texto, color.copy(alpha = if (oscuro) 0.16f else 0.10f), color)

private val EstadosClaro = mapOf(
    Estado.PENDIENTE to estado(Color(0xFF8E8E96), Color(0xFF54545B), false),
    Estado.PROGRAMADO to estado(MatteBlack, MatteBlack, false),
    Estado.EN_CURSO to ColorEstado(RedOrange, Color(0xFFC43300), RedOrange, TintaNaranja),
    Estado.EN_ESPERA to estado(Color(0xFFE09A00), Color(0xFF8A5800), false),
    Estado.RESUELTO to estado(Color(0xFF1F9D55), Color(0xFF157A41), false),
    Estado.CANCELADO to estado(Color(0xFF8E8E96), Color(0xFF66666E), false)
)

private val EstadosOscuro = mapOf(
    Estado.PENDIENTE to estado(Color(0xFF96969E), Color(0xFFC2C2C8), true),
    Estado.PROGRAMADO to estado(OffWhite, OffWhite, true),
    Estado.EN_CURSO to ColorEstado(RedOrange, Color(0xFFFF6B38), RedOrange, TintaNaranja),
    Estado.EN_ESPERA to estado(Color(0xFFFFB020), Color(0xFFFFB020), true),
    Estado.RESUELTO to estado(Color(0xFF3DDC84), Color(0xFF3DDC84), true),
    Estado.CANCELADO to estado(Color(0xFF7C7C84), Color(0xFF96969E), true)
)

private val SuperficiesClaro = Superficies(
    pagina = OffWhite, item = Color.White, relieve = Color(0xFFEEEEF0), flotante = Color(0xFFFCFCFC).copy(alpha = 0.86f),
    borde = MatteBlack.copy(alpha = 0.11f), segmento = MatteBlack.copy(alpha = 0.15f),
    heroe = MatteBlack, sobreHeroe = OffWhite, sobreHeroeSuave = Color(0xFFC2C2C8),
    acentoTexto = Color(0xFFC43300), oscuro = false,
    tinte = RedOrange.copy(alpha = 0.09f), ok = Color(0xFF157A41), tenue = Color(0xFF66666E)
)

private val SuperficiesOscuro = Superficies(
    pagina = Color(0xFF141416), item = Color(0xFF1F1F22), relieve = Color(0xFF2B2B2F), flotante = Color(0xFF161619).copy(alpha = 0.84f),
    borde = Color.White.copy(alpha = 0.09f), segmento = Color.White.copy(alpha = 0.16f),
    heroe = MatteBlack, sobreHeroe = OffWhite, sobreHeroeSuave = Color(0xFFC2C2C8),
    acentoTexto = Color(0xFFFF6B38), oscuro = true,
    tinte = RedOrange.copy(alpha = 0.14f), ok = Color(0xFF3DDC84), tenue = Color(0xFF96969E)
)

val LocalColores = staticCompositionLocalOf { ColoresAvisos(EstadosClaro, SuperficiesClaro) }

/** Avatares de técnicos: sobrios, con las iniciales. */
fun colorTecnico(indice: Int, oscuro: Boolean): Pair<Color, Color> {
    val claros = listOf(
        MatteBlack to OffWhite, RedOrange to TintaNaranja, Color(0xFF66666E) to Color.White, Color(0xFFE2E2E5) to MatteBlack,
        Color(0xFF1F9D55) to Color.White, Color(0xFFE09A00) to TintaNaranja, Color(0xFF3A3A3F) to OffWhite, Color(0xFFFFE3D6) to Color(0xFF6B1D00)
    )
    val oscuros = listOf(
        OffWhite to MatteBlack, RedOrange to TintaNaranja, Color(0xFFA6A6AD) to TintaNaranja, Color(0xFF46464B) to OffWhite,
        Color(0xFF3DDC84) to TintaNaranja, Color(0xFFFFB020) to TintaNaranja, Color(0xFF5A5A61) to OffWhite, Color(0xFF5A1E08) to Color(0xFFFFD9C9)
    )
    val l = if (oscuro) oscuros else claros
    return l[((indice % l.size) + l.size) % l.size]
}

fun esOscuro(tema: Tema, sistema: Boolean) = when (tema) {
    Tema.AUTO -> sistema
    Tema.CLARO -> false
    Tema.OSCURO -> true
}

/**
 * [materialYou] ya no hace nada: la app tiene su paleta y con los colores del
 * fondo de pantalla dejaba de parecerse a sí misma. Se conserva el parámetro
 * para no tocar a quien lo pasa.
 */
@Composable
fun AvisosTema(tema: Tema = Tema.AUTO, @Suppress("UNUSED_PARAMETER") materialYou: Boolean = false, contenido: @Composable () -> Unit) {
    val oscuro = esOscuro(tema, isSystemInDarkTheme())
    val esquema = if (oscuro) Oscuro else Claro
    CompositionLocalProvider(
        LocalColores provides ColoresAvisos(if (oscuro) EstadosOscuro else EstadosClaro, if (oscuro) SuperficiesOscuro else SuperficiesClaro)
    ) {
        MaterialTheme(colorScheme = esquema, typography = Tipografia, shapes = Formas) {
            /* Sin esto, el texto que no está dentro de un Surface sale negro también en oscuro. */
            CompositionLocalProvider(LocalContentColor provides esquema.onSurface, content = contenido)
        }
    }
}
