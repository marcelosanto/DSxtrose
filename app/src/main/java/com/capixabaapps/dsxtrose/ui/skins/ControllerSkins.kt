package com.capixabaapps.dsxtrose.ui.skins

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import java.io.File

data class ControllerSkin(
    val id: String,
    val name: String,
    val subtitle: String,
    val deckBackground: Color,
    val deckAccentLine: Color,
    val dpadFill: Color,
    val dpadPressed: Color,
    val dpadBorder: Color,
    val dpadLegend: Color,
    val buttonAFill: Color,
    val buttonBFill: Color,
    val buttonXFill: Color,
    val buttonYFill: Color,
    val buttonPressedFill: Color,
    val buttonLegend: Color,
    val shoulderFill: Color,
    val shoulderBorder: Color,
    val metaButtonFill: Color,
    val metaButtonLegend: Color,
    val cornerRadiusDp: Float = 24f,
    val isGlass: Boolean = false,
)

object ControllerSkins {

    val Carbon = ControllerSkin(
        id = "carbon",
        name = "DSperate Carbon",
        subtitle = "Obsidiana fosca • LED ciano",
        deckBackground = Color(0xFF0E141C),
        deckAccentLine = Color(0xFF00D4FF),
        dpadFill = Color(0xFF1A2431),
        dpadPressed = Color(0xFF00D4FF),
        dpadBorder = Color(0xFF2D3C52),
        dpadLegend = Color(0xFFE0ECF8),
        buttonAFill = Color(0xFF1A2B26),
        buttonBFill = Color(0xFF2C1B22),
        buttonXFill = Color(0xFF142736),
        buttonYFill = Color(0xFF2C2615),
        buttonPressedFill = Color(0xFF00D4FF),
        buttonLegend = Color(0xFFF1F5F9),
        shoulderFill = Color(0xFF18212E),
        shoulderBorder = Color(0xFF2F3F57),
        metaButtonFill = Color(0xFF1F2A38),
        metaButtonLegend = Color(0xFF9AA9BC),
        cornerRadiusDp = 24f,
    )

    val LitePearl = ControllerSkin(
        id = "pearl",
        name = "Lite Pearl",
        subtitle = "Translúcido claro • azul gelo",
        deckBackground = Color(0xFF18212C),
        deckAccentLine = Color(0xFF7CE8FF),
        dpadFill = Color(0xFFE5EDF5),
        dpadPressed = Color(0xFF00B4D8),
        dpadBorder = Color(0xFFFFFFFF),
        dpadLegend = Color(0xFF1F2937),
        buttonAFill = Color(0xFFF1F5F9),
        buttonBFill = Color(0xFFE8EEF4),
        buttonXFill = Color(0xFFF1F5F9),
        buttonYFill = Color(0xFFE8EEF4),
        buttonPressedFill = Color(0xFF00B4D8),
        buttonLegend = Color(0xFF0F172A),
        shoulderFill = Color(0xFFD8E4F0),
        shoulderBorder = Color(0xFFFFFFFF),
        metaButtonFill = Color(0xFFD5E1ED),
        metaButtonLegend = Color(0xFF334155),
        cornerRadiusDp = 26f,
    )

    val DsiCobalt = ControllerSkin(
        id = "cobalt",
        name = "DSi Cobalt",
        subtitle = "Safira metálica • alto contraste",
        deckBackground = Color(0xFF08142B),
        deckAccentLine = Color(0xFF4FC3F7),
        dpadFill = Color(0xFF132E5C),
        dpadPressed = Color(0xFF38BDF8),
        dpadBorder = Color(0xFF2B599E),
        dpadLegend = Color(0xFFE0F2FE),
        buttonAFill = Color(0xFF154378),
        buttonBFill = Color(0xFF154378),
        buttonXFill = Color(0xFF154378),
        buttonYFill = Color(0xFF154378),
        buttonPressedFill = Color(0xFF38BDF8),
        buttonLegend = Color(0xFFFFFFFF),
        shoulderFill = Color(0xFF102A54),
        shoulderBorder = Color(0xFF2F64B0),
        metaButtonFill = Color(0xFF163363),
        metaButtonLegend = Color(0xFFBAE6FD),
        cornerRadiusDp = 18f,
    )

    val Crimson = ControllerSkin(
        id = "crimson",
        name = "Classic Crimson",
        subtitle = "Rubi anodizado • edição dupla",
        deckBackground = Color(0xFF190A0D),
        deckAccentLine = Color(0xFFFF5252),
        dpadFill = Color(0xFF2B1317),
        dpadPressed = Color(0xFFFF5252),
        dpadBorder = Color(0xFF5C242C),
        dpadLegend = Color(0xFFFFE4E6),
        buttonAFill = Color(0xFF6B1D26),
        buttonBFill = Color(0xFF4A151B),
        buttonXFill = Color(0xFF6B1D26),
        buttonYFill = Color(0xFF4A151B),
        buttonPressedFill = Color(0xFFFF5252),
        buttonLegend = Color(0xFFFFFFFF),
        shoulderFill = Color(0xFF36161B),
        shoulderBorder = Color(0xFF702933),
        metaButtonFill = Color(0xFF3D1A20),
        metaButtonLegend = Color(0xFFFDA4AF),
        cornerRadiusDp = 22f,
    )

    val StealthGlass = ControllerSkin(
        id = "stealth",
        name = "Stealth Glass",
        subtitle = "Contorno fantasma • tela máxima",
        deckBackground = Color(0x330A0E14),
        deckAccentLine = Color(0x6600D4FF),
        dpadFill = Color(0x4416202E),
        dpadPressed = Color(0xCC00D4FF),
        dpadBorder = Color(0x885A718F),
        dpadLegend = Color(0xCCFFFFFF),
        buttonAFill = Color(0x3300E676),
        buttonBFill = Color(0x33FF5252),
        buttonXFill = Color(0x3300D4FF),
        buttonYFill = Color(0x33FFB300),
        buttonPressedFill = Color(0xCC00D4FF),
        buttonLegend = Color(0xEEFFFFFF),
        shoulderFill = Color(0x331B2636),
        shoulderBorder = Color(0x77738AA8),
        metaButtonFill = Color(0x33223044),
        metaButtonLegend = Color(0xCCCFDCEB),
        cornerRadiusDp = 28f,
        isGlass = true,
    )

    val builtIn: List<ControllerSkin> = listOf(Carbon, LitePearl, DsiCobalt, Crimson, StealthGlass)

    fun resolve(skinId: String?, customSkinPath: String?): ControllerSkin {
        if (skinId == "custom" && customSkinPath != null) {
            loadCustomSkin(customSkinPath)?.let { return it }
        }
        return builtIn.find { it.id == skinId } ?: Carbon
    }

    fun importCustomSkinJson(context: Context, uri: Uri): Pair<String, ControllerSkin>? {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return null
            val skin = parseSkinJson(raw) ?: return null
            val dir = File(context.filesDir, "skins").apply { mkdirs() }
            val file = File(dir, "custom_skin.json")
            file.writeText(raw)
            file.absolutePath to skin
        }.getOrNull()
    }

    private fun loadCustomSkin(path: String): ControllerSkin? {
        return runCatching {
            val file = File(path)
            if (!file.exists()) return null
            parseSkinJson(file.readText())
        }.getOrNull()
    }

    private fun parseSkinJson(raw: String): ControllerSkin? {
        val json = JSONObject(raw)
        fun colorOr(key: String, fallback: Color): Color {
            val hex = json.optString(key, "")
            if (hex.isBlank()) return fallback
            return runCatching {
                Color(android.graphics.Color.parseColor(hex))
            }.getOrDefault(fallback)
        }
        return ControllerSkin(
            id = "custom",
            name = json.optString("name", "Skin Customizada"),
            subtitle = json.optString("subtitle", "Importada via JSON"),
            deckBackground = colorOr("deckBackground", Carbon.deckBackground),
            deckAccentLine = colorOr("deckAccentLine", Carbon.deckAccentLine),
            dpadFill = colorOr("dpadFill", Carbon.dpadFill),
            dpadPressed = colorOr("dpadPressed", Carbon.dpadPressed),
            dpadBorder = colorOr("dpadBorder", Carbon.dpadBorder),
            dpadLegend = colorOr("dpadLegend", Carbon.dpadLegend),
            buttonAFill = colorOr("buttonAFill", Carbon.buttonAFill),
            buttonBFill = colorOr("buttonBFill", Carbon.buttonBFill),
            buttonXFill = colorOr("buttonXFill", Carbon.buttonXFill),
            buttonYFill = colorOr("buttonYFill", Carbon.buttonYFill),
            buttonPressedFill = colorOr("buttonPressedFill", Carbon.buttonPressedFill),
            buttonLegend = colorOr("buttonLegend", Carbon.buttonLegend),
            shoulderFill = colorOr("shoulderFill", Carbon.shoulderFill),
            shoulderBorder = colorOr("shoulderBorder", Carbon.shoulderBorder),
            metaButtonFill = colorOr("metaButtonFill", Carbon.metaButtonFill),
            metaButtonLegend = colorOr("metaButtonLegend", Carbon.metaButtonLegend),
            cornerRadiusDp = json.optDouble("cornerRadius", 24.0).toFloat(),
            isGlass = json.optBoolean("isGlass", false),
        )
    }
}
