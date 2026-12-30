package com.yldst.pixframe.engine.render

import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.domain.SupportedValues
import com.yldst.pixframe.domain.ThemeOption
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.Rect
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class FrameTheme(
    val id: String,
    val supportsDarkMode: Boolean,
    val options: List<ThemeOption>,
    val draw: (
        source: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        logos: MakerLogoRegistry,
        outputScale: Float,
    ) -> RenderSurface,
)

class ResolvedOptions(private val values: Map<String, String>) {
    fun str(key: String, fallback: String = ""): String = values[key]?.trim() ?: fallback
    fun rawStr(key: String, fallback: String = ""): String = values[key] ?: fallback
    fun bool(key: String, fallback: Boolean = false): Boolean = values[key]?.toBooleanStrictOrNull() ?: fallback
    fun num(key: String, fallback: Float = 0f): Float = values[key]?.toFloatOrNull() ?: fallback
    fun int(key: String, fallback: Int = 0): Int = values[key]?.toFloatOrNull()?.roundToInt() ?: fallback
}

object ThemeRegistry {
    private val alignOptions = listOf("center", "right", "left")
    private val styleOptions = listOf("normal", "italic")
    private val fontOptions = SupportedValues.FONT_FAMILIES

    val all: List<FrameTheme> = listOf(
        FrameTheme("No frame", false, emptyList()) { src, _, _, settings, _, _, scale ->
            CanvasSandbox.create(src, "#ffffff", FramePadding(0f, 0f, 0f, 0f), settings.aspectRatio, settings.cropToFill, scale)
        },
        FrameTheme(
            "Just frame",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 100),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
            ),
        ) { src, _, opts, settings, _, _, scale ->
            CanvasSandbox.create(
                src,
                opts.str("BACKGROUND_COLOR", "#ffffff"),
                FramePadding(opts.num("PADDING_TOP", 100f), opts.num("PADDING_RIGHT", 100f), opts.num("PADDING_BOTTOM", 100f), opts.num("PADDING_LEFT", 100f)),
                settings.aspectRatio,
                settings.cropToFill,
                scale,
            )
        },
        FrameTheme(
            "Simple",
            true,
            listOf(
                ThemeOption.Text("LABEL", "@username"),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
                ThemeOption.Toggle("PADDING_INSIDE", false),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 400),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            val label = opts.str("LABEL")
            val fontFamily = opts.str("FONT_FAMILY", "Barlow")
            val padInside = opts.bool("PADDING_INSIDE", false)
            val padTop = opts.num("PADDING_TOP", 100f)
            val padBottom = opts.num("PADDING_BOTTOM", 400f)
            val padLeft = opts.num("PADDING_LEFT", 100f)
            val padRight = opts.num("PADDING_RIGHT", 100f)
            val dark = settings.themeDarkMode
            val bg = if (dark) "#000000" else "#ffffff"
            val primaryColor = if (dark) COLOR_WHITE else COLOR_BLACK
            val secondaryColor = if (dark) 0xFF888888.toInt() else 0xFFA0A0A0.toInt()

            val surface = CanvasSandbox.create(
                src,
                bg,
                if (padInside) FramePadding(0f, 0f, 0f, 0f) else FramePadding(padTop, padRight, padBottom, padLeft),
                settings.aspectRatio,
                settings.cropToFill,
                scale,
            )
            val c = surface.canvas
            val cx = surface.virtualWidth / 2f
            val h = surface.virtualHeight

            CanvasSandbox.drawTextMiddle(c, label, cx, h - 60f, CanvasSandbox.makeTextStyle(fonts, fontFamily, 300, false, 40f, secondaryColor))

            val make = settings.resolveMake(photo.exif)
            val model = settings.resolveModel(photo.exif)
            val boldStyle = CanvasSandbox.makeTextStyle(fonts, fontFamily, 700, false, 100f, primaryColor, align = SkiaTextAlign.LEFT)
            val lightStyle = CanvasSandbox.makeTextStyle(fonts, fontFamily, 300, false, 100f, primaryColor, align = SkiaTextAlign.LEFT)
            val makerW = if (make.isNotEmpty()) boldStyle.measureText("$make ") else 0f
            val modelW = if (model.isNotEmpty()) lightStyle.measureText(model) else 0f
            val startX = cx - (makerW + modelW) / 2f
            val titleY = h - padBottom / 2f - 100f
            CanvasSandbox.drawTextMiddle(c, make, startX, titleY, boldStyle)
            CanvasSandbox.drawTextMiddle(c, model, startX + makerW, titleY, lightStyle)

            val takenAt = settings.resolveTakenAt(photo.exif)
            CanvasSandbox.drawTextMiddle(c, takenAt, cx, h - padBottom / 2f + 80f, CanvasSandbox.makeTextStyle(fonts, fontFamily, 300, false, 30f, secondaryColor))

            if (!settings.hideExposureMeter) {
                val exp = listOf(
                    settings.resolveIso(photo.exif),
                    settings.resolveFocalLength(photo.exif),
                    settings.resolveFNumber(photo.exif),
                    settings.resolveExposureTime(photo.exif),
                ).filter { it.isNotEmpty() }.joinToString(" · ")
                CanvasSandbox.drawTextMiddle(c, exp, cx, h - padBottom / 2f, CanvasSandbox.makeTextStyle(fonts, fontFamily, 300, false, 50f, secondaryColor))
            }
            surface
        },
        FrameTheme(
            "Strap",
            true,
            listOf(
                ThemeOption.Text("ARTIST", ""),
                ThemeOption.Toggle("DARK_MODE", false),
                ThemeOption.Slider("SECONDARY_TEXT_FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("PADDING_TOP", 0),
                ThemeOption.Number("PADDING_BOTTOM", 0),
                ThemeOption.Number("PADDING_LEFT", 0),
                ThemeOption.Number("PADDING_RIGHT", 0),
                ThemeOption.Text("TEMPLATE1", "{ISO}{MM}{F}{SEC}", isTemplate = true),
                ThemeOption.Text("TEMPLATE2", "{MAKER}{BODY}", isTemplate = true),
                ThemeOption.Text("TEMPLATE3", "{TAKEN_AT}", isTemplate = true),
                ThemeOption.Text("TEMPLATE4", "{LENS}", isTemplate = true),
            ),
        ) { src, photo, opts, settings, fonts, logos, scale ->
            drawStrapTheme(src, photo, opts, settings, fonts, logos, scale)
        },
        FrameTheme(
            "One line",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Toggle("PADDING_INSIDE", false),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 250),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
                ThemeOption.Color("TEXT_COLOR", "#000000"),
                ThemeOption.Slider("TEXT_ALPHA", 1f, 0f, 1f, 0.01f),
                ThemeOption.Select("TEXT_ALIGN", alignOptions, "center"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 70, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
                ThemeOption.Text("TOP_LABEL", ""),
                ThemeOption.Text("DIVIDER", "·"),
                ThemeOption.Text("TEMPLATE", "{MAKER}{BODY}{LENS}{ISO}{MM}{F}{SEC}", isTemplate = true),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawOneLineTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Two line",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Toggle("PADDING_INSIDE", false),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 350),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
                ThemeOption.Color("TEXT_COLOR", "#000000"),
                ThemeOption.Slider("TEXT_ALPHA", 1f, 0f, 1f, 0.01f),
                ThemeOption.Select("TEXT_ALIGN", alignOptions, "center"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 70, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
                ThemeOption.Text("TOP_LABEL", ""),
                ThemeOption.Text("DIVIDER", "·"),
                ThemeOption.Text("TEMPLATE1", "{MAKER}{BODY}{LENS}", isTemplate = true),
                ThemeOption.Text("TEMPLATE2", "{ISO}{MM}{F}{SEC}", isTemplate = true),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawTwoLineTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Shot on one line",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Color("TEXT_COLOR", "#000000"),
                ThemeOption.Number("PADDING_TOP", 0),
                ThemeOption.Number("PADDING_BOTTOM", 0),
                ThemeOption.Number("PADDING_LEFT", 0),
                ThemeOption.Number("PADDING_RIGHT", 0),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawShotOnOneLineTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Shot on two line",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Number("PADDING_TOP", 200),
                ThemeOption.Number("PADDING_BOTTOM", 300),
                ThemeOption.Number("PADDING_LEFT", 50),
                ThemeOption.Number("PADDING_RIGHT", 50),
                ThemeOption.Color("TEXT_COLOR", "#000000"),
                ThemeOption.Text("TOP_LABEL", ""),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawShotOnTwoLineTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Film",
            false,
            listOf(
                ThemeOption.Text("ARTIST", ""),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "digital-7"),
                ThemeOption.Color("TEXT_COLOR", "#FFA500"),
                ThemeOption.Slider("TEXT_ALPHA", 1f, 0f, 1f, 0.01f),
                ThemeOption.Color("BACKGROUND_COLOR", "#000000"),
                ThemeOption.Number("PADDING_TOP", 0),
                ThemeOption.Number("PADDING_BOTTOM", 0),
                ThemeOption.Number("PADDING_LEFT", 0),
                ThemeOption.Number("PADDING_RIGHT", 0),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawFilmTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Monitor",
            true,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#000000"),
                ThemeOption.Toggle("PADDING_INSIDE", false),
                ThemeOption.Toggle("COMPACT", false),
                ThemeOption.Number("PADDING_TOP", 0),
                ThemeOption.Number("PADDING_BOTTOM", 100),
                ThemeOption.Number("PADDING_LEFT", 0),
                ThemeOption.Number("PADDING_RIGHT", 0),
                ThemeOption.Color("TEXT_COLOR", "#ffffff"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 70, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawMonitorTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Lightroom",
            false,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#1f1f1f"),
                ThemeOption.Number("PADDING_TOP", 50),
                ThemeOption.Number("PADDING_BOTTOM", 150),
                ThemeOption.Number("PADDING_LEFT", 50),
                ThemeOption.Number("PADDING_RIGHT", 50),
                ThemeOption.Color("TEXT_COLOR", "#ffffff"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 50, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawLightroomTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Custom One Line",
            false,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Toggle("PADDING_INSIDE", true),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 250),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
                ThemeOption.Text("TEXT", "Your Text"),
                ThemeOption.Slider("TEXT_ALPHA", 1f, 0f, 1f, 0.01f),
                ThemeOption.Color("TEXT_COLOR", "#ffffff"),
                ThemeOption.Select("TEXT_ALIGN", alignOptions, "center"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 70, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
            ),
        ) { src, _, opts, settings, fonts, _, scale ->
            drawCustomLinesTheme(src, opts, settings, fonts, scale, twoLines = false)
        },
        FrameTheme(
            "Custom Two Line",
            false,
            listOf(
                ThemeOption.Color("BACKGROUND_COLOR", "#ffffff"),
                ThemeOption.Toggle("PADDING_INSIDE", true),
                ThemeOption.Number("PADDING_TOP", 100),
                ThemeOption.Number("PADDING_BOTTOM", 350),
                ThemeOption.Number("PADDING_LEFT", 100),
                ThemeOption.Number("PADDING_RIGHT", 100),
                ThemeOption.Text("TEXT1", "Your Text"),
                ThemeOption.Text("TEXT2", "Your Text"),
                ThemeOption.Slider("TEXT_ALPHA", 1f, 0f, 1f, 0.01f),
                ThemeOption.Color("TEXT_COLOR", "#ffffff"),
                ThemeOption.Select("TEXT_ALIGN", alignOptions, "center"),
                ThemeOption.Select("FONT_STYLE", styleOptions, "normal"),
                ThemeOption.Slider("FONT_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("FONT_SIZE", 70, min = 20, max = 300),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
            ),
        ) { src, _, opts, settings, fonts, _, scale ->
            drawCustomLinesTheme(src, opts, settings, fonts, scale, twoLines = true)
        },
        FrameTheme(
            "Poster",
            false,
            listOf(
                ThemeOption.Toggle("DARK_MODE", false),
                ThemeOption.Number("PADDING_TOP", 400),
                ThemeOption.Number("PADDING_BOTTOM", 400),
                ThemeOption.Number("PADDING_LEFT", 150),
                ThemeOption.Text("TEXT1", "2001.01.01"),
                ThemeOption.Text("TEXT2", "Lorem Ipsum"),
                ThemeOption.Text("TEXT3", "dolor sit amet, consectetur"),
                ThemeOption.Text("TEXT4", "White House"),
                ThemeOption.Text("TEXT5", "1600 Pennsylvania Avenue NW, Washington, DC 20500"),
                ThemeOption.Number("TEXT1_SIZE", 80, min = 20, max = 400),
                ThemeOption.Slider("TEXT1_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Number("TEXT2_SIZE", 200, min = 20, max = 500),
                ThemeOption.Slider("TEXT2_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Number("TEXT3_SIZE", 200, min = 20, max = 500),
                ThemeOption.Slider("TEXT3_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Number("TEXT4_SIZE", 150, min = 20, max = 400),
                ThemeOption.Slider("TEXT4_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Number("TEXT5_SIZE", 80, min = 20, max = 400),
                ThemeOption.Slider("TEXT5_WEIGHT", 300f, 100f, 900f, 100f),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
                ThemeOption.Number("SHADOW_SIZE", 10, min = 0, max = 100, isPx = false),
            ),
        ) { src, _, opts, settings, fonts, _, scale ->
            drawPosterTheme(src, opts, settings, fonts, scale)
        },
        FrameTheme(
            "Tip",
            false,
            listOf(
                ThemeOption.Toggle("DARK_MODE", false),
                ThemeOption.Toggle("HIDE_TEXT", false),
                ThemeOption.Text("TAG", "TIP"),
                ThemeOption.Text("TITLE", "01. Lorem ipsum"),
                ThemeOption.Text("DESCRIPTION1", "Pellentesque a pharetra justo"),
                ThemeOption.Text("DESCRIPTION2", "Nam maximus risus et rhoncus eleifend"),
                ThemeOption.Number("PADDING_TOP", 250),
                ThemeOption.Number("PADDING_BOTTOM", 125),
                ThemeOption.Number("TAG_SIZE", 140, min = 20, max = 400),
                ThemeOption.Slider("TAG_WEIGHT", 700f, 100f, 900f, 100f),
                ThemeOption.Number("TITLE_SIZE", 120, min = 20, max = 400),
                ThemeOption.Slider("TITLE_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Number("DESCRIPTION_SIZE", 95, min = 20, max = 300),
                ThemeOption.Slider("DESCRIPTION_WEIGHT", 200f, 100f, 900f, 100f),
                ThemeOption.Number("EXIF_SIZE", 60, min = 20, max = 200),
                ThemeOption.Slider("EXIF_WEIGHT", 500f, 100f, 900f, 100f),
                ThemeOption.Select("FONT_FAMILY", fontOptions, "Barlow"),
                ThemeOption.Number("SHADOW_SIZE", 10, min = 0, max = 100, isPx = false),
            ),
        ) { src, photo, opts, settings, fonts, _, scale ->
            drawTipTheme(src, photo, opts, settings, fonts, scale)
        },
        FrameTheme("Cinema Scope", false, emptyList()) { src, _, _, _, _, _, scale ->
            drawCinemaScopeTheme(src, scale)
        },
    )

    fun findById(id: String): FrameTheme = all.firstOrNull { it.id == id } ?: all.first()

    fun resolveOptions(theme: FrameTheme, settings: AppSettings): ResolvedOptions {
        val merged = linkedMapOf<String, String>()
        for (opt in theme.options) {
            val saved = settings.themeOptions[opt.id]
            merged[opt.id] = saved ?: opt.defaultValue
        }
        if (theme.supportsDarkMode) {
            when (theme.id) {
                "Strap" -> merged["DARK_MODE"] = settings.themeDarkMode.toString()
                "Monitor" -> {
                    merged["BACKGROUND_COLOR"] = if (settings.themeDarkMode) "#000000" else "#ffffff"
                    merged["TEXT_COLOR"] = if (settings.themeDarkMode) "#ffffff" else "#000000"
                }

                else -> if (settings.themeDarkMode) {
                    merged["BACKGROUND_COLOR"] = "#000000"
                    merged["TEXT_COLOR"] = "#ffffff"
                }
            }
        }
        return ResolvedOptions(merged)
    }

    fun render(
        source: Image,
        photo: PhotoItem,
        settings: AppSettings,
        fonts: FontRegistry,
        logos: MakerLogoRegistry,
        outputScale: Float = 1f,
        applyFixedWidth: Boolean = true,
    ): Image {
        val theme = findById(settings.selectedThemeId)
        val resolved = resolveOptions(theme, settings)
        val surface = theme.draw(source, photo, resolved, settings, fonts, logos, outputScale)

        if (settings.enableWatermark && settings.watermarkText.isNotBlank()) {
            val fontSize = 100f
            val wmStyle = CanvasSandbox.makeTextStyle(
                fonts = fonts,
                family = "Barlow",
                weight = 500,
                italic = false,
                sizePx = fontSize,
                color = COLOR_WHITE,
                align = SkiaTextAlign.RIGHT,
                shadowBlur = 10f,
                shadowColor = COLOR_BLACK,
            )
            CanvasSandbox.drawTextBottom(
                surface.canvas,
                settings.watermarkText,
                surface.virtualWidth - fontSize / 2f,
                surface.virtualHeight - fontSize / 2f,
                wmStyle,
            )
        }

        var result = surface.snapshotAndClose()
        if (applyFixedWidth && settings.enableFixedWidth && settings.fixedImageWidth > 0) {
            val limit = settings.fixedImageWidth.coerceIn(100, 4096)
            val w = result.width
            val h = result.height
            val targetW: Int
            val targetH: Int
            if (w > h) {
                targetW = limit
                targetH = ((limit.toFloat() * h) / w).roundToInt().coerceAtLeast(1)
            } else {
                targetH = limit
                targetW = ((limit.toFloat() * w) / h).roundToInt().coerceAtLeast(1)
            }
            if (targetW != w || targetH != h) {
                val resized = CanvasSandbox.resizeImage(result, targetW, targetH)
                result.close()
                result = resized
            }
        }
        return result
    }

    private fun toAlign(align: String): SkiaTextAlign = when (align.lowercase()) {
        "left" -> SkiaTextAlign.LEFT
        "right" -> SkiaTextAlign.RIGHT
        else -> SkiaTextAlign.CENTER
    }

    private fun alignX(align: String, width: Float, padLeft: Float, padRight: Float): Float = when (align.lowercase()) {
        "left" -> padLeft
        "right" -> width - padRight
        else -> width / 2f
    }

    private fun drawStrapTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        logos: MakerLogoRegistry,
        scale: Float,
    ): RenderSurface {
        val artist = opts.str("ARTIST")
        val darkMode = opts.bool("DARK_MODE", false)
        val secWeight = opts.int("SECONDARY_TEXT_FONT_WEIGHT", 300)
        val padTop = opts.num("PADDING_TOP", 0f)
        val padBottom = opts.num("PADDING_BOTTOM", 0f) + 300f
        val padLeft = opts.num("PADDING_LEFT", 0f)
        val padRight = opts.num("PADDING_RIGHT", 0f)
        val fontSize = 70f
        val bg = if (darkMode) "#000000" else "#ffffff"
        val primaryColor = if (darkMode) COLOR_WHITE else COLOR_BLACK
        val secondaryColor = if (darkMode) 0xFF888888.toInt() else 0xFF333333.toInt()
        val isPortrait = src.height > src.width

        val text1 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE1", "{ISO}{MM}{F}{SEC}"), photo, settings, "", isPortrait)
        val text2 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE2", "{MAKER}{BODY}"), photo, settings, "", isPortrait)
        val text3 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE3", "{TAKEN_AT}"), photo, settings, "", isPortrait)
        val text4 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE4", "{LENS}"), photo, settings, "", isPortrait)

        val surface = CanvasSandbox.create(src, bg, FramePadding(padTop, padRight, padBottom, padLeft), settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val w = surface.virtualWidth
        val h = surface.virtualHeight
        val topLineY = h - padBottom / 2f - fontSize / 2f
        val bottomLineY = h - padBottom / 2f + fontSize / 2f

        val leftPrimaryStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", 500, false, fontSize, primaryColor, align = SkiaTextAlign.LEFT)
        val leftPrimaryText = if (settings.hideExposureMeter) "" else text1
        if (leftPrimaryText.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, leftPrimaryText, fontSize, topLineY, leftPrimaryStyle)
        }
        val leftPrimaryW = if (leftPrimaryText.isNotEmpty()) leftPrimaryStyle.measureText(leftPrimaryText) else 0f

        val leftSecStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", secWeight, false, fontSize, secondaryColor, align = SkiaTextAlign.LEFT)
        val leftSecondaryText = if (artist.isNotEmpty()) "Shot by © $artist" else text3
        CanvasSandbox.drawTextMiddle(c, leftSecondaryText, fontSize, bottomLineY, leftSecStyle)
        val leftSecW = if (leftSecondaryText.isNotEmpty()) leftSecStyle.measureText(leftSecondaryText) else 0f
        val leftW = max(leftPrimaryW, leftSecW)

        val logo = logos.loadLogo(settings.rawMake(photo.exif), settings.rawModel(photo.exif), darkMode)

        val rightPrimaryStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", 500, false, fontSize, primaryColor, align = SkiaTextAlign.RIGHT)
        val rightSecStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", secWeight, false, fontSize, secondaryColor, align = SkiaTextAlign.RIGHT)

        var makerModelText = if (logo != null && isPortrait) settings.resolveModel(photo.exif).trim() else text2
        var topW = if (makerModelText.isNotEmpty()) rightPrimaryStyle.measureText(makerModelText) else 0f
        val lensModelText = text4
        val bottomW = if (lensModelText.isNotEmpty()) rightSecStyle.measureText(lensModelText) else 0f

        var rightW = max(topW, bottomW)
        var rightBlockLeft = w - fontSize - rightW
        var maxLogoRight = rightBlockLeft - fontSize * 2f
        val minLogoLeft = fontSize + leftW + fontSize
        var availLogoW = maxLogoRight - minLogoLeft

        if (logo != null && isPortrait && availLogoW <= 0f) {
            val compactModel = settings.resolveModel(photo.exif).trim()
            if (compactModel.isNotEmpty() && compactModel != makerModelText) {
                makerModelText = compactModel
                topW = rightPrimaryStyle.measureText(makerModelText)
                rightW = max(topW, bottomW)
                rightBlockLeft = w - fontSize - rightW
                maxLogoRight = rightBlockLeft - fontSize * 2f
                availLogoW = maxLogoRight - minLogoLeft
            }
            if (availLogoW <= 0f) {
                makerModelText = ""
                topW = 0f
                rightW = bottomW
                rightBlockLeft = w - fontSize - rightW
                maxLogoRight = rightBlockLeft - fontSize * 2f
                availLogoW = maxLogoRight - minLogoLeft
            }
        }

        if (makerModelText.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, makerModelText, w - fontSize, topLineY, rightPrimaryStyle)
        }
        if (lensModelText.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, lensModelText, w - fontSize, bottomLineY, rightSecStyle)
        }

        if (makerModelText.isNotEmpty() || lensModelText.isNotEmpty()) {
            val dividerX = rightBlockLeft - fontSize
            val linePaint = Paint().apply {
                isAntiAlias = true
                color = secondaryColor
                strokeWidth = 2f
                mode = PaintMode.STROKE
            }
            c.drawLine(dividerX, topLineY - fontSize / 2f, dividerX, bottomLineY + fontSize / 2f, linePaint)
        }

        if (logo != null && logo.width > 0 && logo.height > 0) {
            val srcRect = Rect.makeWH(logo.width.toFloat(), logo.height.toFloat())
            val targetLogoWidth = 500f
            if (availLogoW > 0f) {
                var targetH = fontSize * 2.5f
                var logoW = (logo.width.toFloat() / logo.height) * targetH
                val maxW = min(targetLogoWidth, availLogoW)
                if (logoW > maxW) {
                    logoW = maxW
                    targetH = (logo.height.toFloat() / logo.width) * logoW
                }
                val dstLeft = maxLogoRight - logoW
                val dstTop = h - padBottom / 2f - targetH / 2f
                c.drawImageRect(logo, srcRect, Rect.makeLTRB(dstLeft, dstTop, dstLeft + logoW, dstTop + targetH), CanvasSandbox.highQualitySampling, null, true)
            } else {
                var fallbackH = fontSize * 2.2f
                var logoW = (logo.width.toFloat() / logo.height) * fallbackH
                val fallbackMaxW = min(targetLogoWidth, min(max(bottomW, fontSize * 5f), w - fontSize * 2f))
                if (logoW > fallbackMaxW) {
                    logoW = fallbackMaxW
                    fallbackH = (logo.height.toFloat() / logo.width) * logoW
                }
                val dstLeft = w - fontSize - logoW
                val dstTop = topLineY - fallbackH / 2f
                c.drawImageRect(logo, srcRect, Rect.makeLTRB(dstLeft, dstTop, dstLeft + logoW, dstTop + fallbackH), CanvasSandbox.highQualitySampling, null, true)
            }
        }
        return surface
    }

    private fun drawOneLineTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#ffffff")
        val padInside = opts.bool("PADDING_INSIDE", false)
        val padTop = opts.num("PADDING_TOP", 100f)
        val padBottom = opts.num("PADDING_BOTTOM", 250f)
        val padLeft = opts.num("PADDING_LEFT", 100f)
        val padRight = opts.num("PADDING_RIGHT", 100f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#000000"), COLOR_BLACK)
        val alpha = opts.num("TEXT_ALPHA", 1f)
        val align = opts.str("TEXT_ALIGN", "center")
        val italic = opts.str("FONT_STYLE", "normal").equals("italic", ignoreCase = true)
        val weight = opts.int("FONT_WEIGHT", 300)
        val fontSize = opts.num("FONT_SIZE", 70f)
        val family = opts.str("FONT_FAMILY", "Barlow")
        val topLabel = opts.str("TOP_LABEL")
        val divider = opts.str("DIVIDER", "·")
        val template = opts.str("TEMPLATE", "{MAKER}{BODY}{LENS}{ISO}{MM}{F}{SEC}")

        val surface = CanvasSandbox.create(
            src,
            bg,
            if (padInside) FramePadding(0f, 0f, 0f, 0f) else FramePadding(padTop, padRight, padBottom, padLeft),
            settings.aspectRatio,
            settings.cropToFill,
            scale,
        )
        val c = surface.canvas
        if (topLabel.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, topLabel, surface.virtualWidth / 2f, padTop / 2f, CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor, alpha))
        }

        val text = CanvasSandbox.expandTemplate(template, photo, settings, divider, src.height > src.width)
        val maxW = (surface.virtualWidth - padLeft - padRight).coerceAtLeast(40f)
        val style = CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor, alpha, toAlign(align))
        val fitted = CanvasSandbox.shrinkToFit(fontSize) { candidate ->
            style.textSize = candidate
            style.measureText(text) > maxW
        }
        style.textSize = fitted
        CanvasSandbox.drawTextMiddle(c, text, alignX(align, surface.virtualWidth, padLeft, padRight), surface.virtualHeight - padBottom / 2f, style)
        return surface
    }

    private fun drawTwoLineTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#ffffff")
        val padInside = opts.bool("PADDING_INSIDE", false)
        val padTop = opts.num("PADDING_TOP", 100f)
        val padBottom = opts.num("PADDING_BOTTOM", 350f)
        val padLeft = opts.num("PADDING_LEFT", 100f)
        val padRight = opts.num("PADDING_RIGHT", 100f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#000000"), COLOR_BLACK)
        val alpha = opts.num("TEXT_ALPHA", 1f)
        val align = opts.str("TEXT_ALIGN", "center")
        val italic = opts.str("FONT_STYLE", "normal").equals("italic", ignoreCase = true)
        val weight = opts.int("FONT_WEIGHT", 300)
        val fontSize = opts.num("FONT_SIZE", 70f)
        val family = opts.str("FONT_FAMILY", "Barlow")
        val topLabel = opts.str("TOP_LABEL")
        val divider = opts.str("DIVIDER", "·")
        val isPortrait = src.height > src.width

        val surface = CanvasSandbox.create(
            src,
            bg,
            if (padInside) FramePadding(0f, 0f, 0f, 0f) else FramePadding(padTop, padRight, padBottom, padLeft),
            settings.aspectRatio,
            settings.cropToFill,
            scale,
        )
        val c = surface.canvas
        if (topLabel.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, topLabel, surface.virtualWidth / 2f, padTop / 2f, CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor, alpha))
        }

        val x = alignX(align, surface.virtualWidth, padLeft, padRight)
        val maxW = (surface.virtualWidth - padLeft - padRight).coerceAtLeast(40f)
        val style = CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor, alpha, toAlign(align))

        fun drawFitted(text: String, y: Float) {
            if (text.isEmpty()) return
            val size = CanvasSandbox.shrinkToFit(fontSize) { candidate ->
                style.textSize = candidate
                style.measureText(text) > maxW
            }
            style.textSize = size
            CanvasSandbox.drawTextMiddle(c, text, x, y, style)
        }

        val t1 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE1", "{MAKER}{BODY}{LENS}"), photo, settings, divider, isPortrait)
        drawFitted(t1, surface.virtualHeight - padBottom / 2f - fontSize / 1.5f)
        if (!settings.hideExposureMeter) {
            val t2 = CanvasSandbox.expandTemplate(opts.str("TEMPLATE2", "{ISO}{MM}{F}{SEC}"), photo, settings, divider, isPortrait)
            drawFitted(t2, surface.virtualHeight - padBottom / 2f + fontSize / 1.5f)
        }
        return surface
    }

    private fun drawShotOnOneLineTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#ffffff")
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#000000"), COLOR_BLACK)
        val padTop = opts.num("PADDING_TOP", 0f)
        val padBottom = opts.num("PADDING_BOTTOM", 0f) + 200f
        val padLeft = opts.num("PADDING_LEFT", 0f)
        val padRight = opts.num("PADDING_RIGHT", 0f)
        val baseFontSize = 70f

        val surface = CanvasSandbox.create(src, bg, FramePadding(padTop, padRight, padBottom, padLeft), settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val isPortrait = src.height > src.width

        val exposureText = if (settings.hideExposureMeter) {
            ""
        } else {
            listOf(
                settings.resolveIso(photo.exif),
                settings.resolveFocalLength(photo.exif),
                settings.resolveFNumber(photo.exif),
                settings.resolveExposureTime(photo.exif),
            ).filter { it.isNotEmpty() }.joinToString("  ")
        }
        val modelText = listOf(
            if (isPortrait) "" else settings.resolveMake(photo.exif),
            settings.resolveModel(photo.exif),
            settings.resolveLensModel(photo.exif),
        ).filter { it.isNotEmpty() }.joinToString(" ")

        val thinStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", 100, false, baseFontSize, textColor, align = SkiaTextAlign.LEFT)
        val medStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", 500, false, baseFontSize, textColor, align = SkiaTextAlign.LEFT)
        val maxLineW = surface.virtualWidth - baseFontSize * 2f - if (exposureText.isNotEmpty()) baseFontSize else 0f

        val fitted = CanvasSandbox.shrinkToFit(baseFontSize) { candidate ->
            thinStyle.textSize = candidate
            medStyle.textSize = candidate
            thinStyle.measureText("Shot on  ") + medStyle.measureText(modelText) + thinStyle.measureText(exposureText) > maxLineW
        }

        val y = surface.virtualHeight - padBottom / 2f
        thinStyle.textSize = fitted
        medStyle.textSize = fitted

        if (exposureText.isNotEmpty()) {
            thinStyle.align = SkiaTextAlign.RIGHT
            CanvasSandbox.drawTextMiddle(c, exposureText, surface.virtualWidth - baseFontSize, y, thinStyle)
        }
        thinStyle.align = SkiaTextAlign.LEFT
        CanvasSandbox.drawTextMiddle(c, "Shot on  ", baseFontSize, y, thinStyle)
        val shotOnW = thinStyle.measureText("Shot on  ")
        CanvasSandbox.drawTextMiddle(c, modelText, shotOnW + baseFontSize, y, medStyle)
        return surface
    }

    private fun drawShotOnTwoLineTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#ffffff")
        val padTop = opts.num("PADDING_TOP", 200f)
        val padBottom = opts.num("PADDING_BOTTOM", 300f)
        val padLeft = opts.num("PADDING_LEFT", 50f)
        val padRight = opts.num("PADDING_RIGHT", 50f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#000000"), COLOR_BLACK)
        val topLabel = opts.str("TOP_LABEL")

        val surface = CanvasSandbox.create(src, bg, FramePadding(padTop, padRight, padBottom, padLeft), settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val cx = surface.virtualWidth / 2f

        if (topLabel.isNotEmpty()) {
            CanvasSandbox.drawTextMiddle(c, topLabel, cx, max(padTop - 75f, 25f), CanvasSandbox.makeTextStyle(fonts, "Barlow", 100, false, 50f, textColor))
        }

        val isPortrait = src.height > src.width
        val rawMake = settings.resolveMake(photo.exif)
        val makerName = if (isPortrait) ShortMakerName.shorten(rawMake) else rawMake
        val maxW = (surface.virtualWidth - padLeft - padRight).coerceAtLeast(40f)

        fun drawFitted(text: String, weight: Int, startSize: Float, y: Float) {
            if (text.isEmpty()) return
            val style = CanvasSandbox.makeTextStyle(fonts, "Barlow", weight, false, startSize, textColor)
            val size = CanvasSandbox.shrinkToFit(startSize) { candidate ->
                style.textSize = candidate
                style.measureText(text) > maxW
            }
            style.textSize = size
            CanvasSandbox.drawTextMiddle(c, text, cx, y, style)
        }

        val shotOn = listOf(makerName, settings.resolveModel(photo.exif)).filter { it.isNotEmpty() }.joinToString(" ")
        if (shotOn.isNotEmpty()) {
            drawFitted("shot on $shotOn", 500, 80f, surface.virtualHeight - padBottom + 100f)
        }
        if (!settings.hideExposureMeter) {
            val exp = listOf(
                settings.resolveIso(photo.exif),
                settings.resolveFocalLength(photo.exif),
                settings.resolveFNumber(photo.exif),
                settings.resolveExposureTime(photo.exif),
            ).filter { it.isNotEmpty() }.joinToString("    ")
            drawFitted(exp, 100, 50f, surface.virtualHeight - padBottom + 200f)
        }
        return surface
    }

    private fun drawFilmTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val artist = opts.str("ARTIST")
        val family = opts.str("FONT_FAMILY", "digital-7")
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#FFA500"), 0xFFFFA500.toInt())
        val alpha = opts.num("TEXT_ALPHA", 1f)
        val bg = opts.str("BACKGROUND_COLOR", "#000000")
        val pad = FramePadding(opts.num("PADDING_TOP", 0f), opts.num("PADDING_RIGHT", 0f), opts.num("PADDING_BOTTOM", 0f), opts.num("PADDING_LEFT", 0f))

        val surface = CanvasSandbox.create(src, bg, pad, settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val w = surface.virtualWidth
        val h = surface.virtualHeight

        if (!settings.hideExposureMeter) {
            val items = buildList {
                settings.resolveIso(photo.exif).takeIf { it.isNotEmpty() }?.let { add("ISO" to it.removePrefix("ISO")) }
                settings.resolveExposureTime(photo.exif).takeIf { it.isNotEmpty() }?.let { add("SEC" to it.removeSuffix("s")) }
                settings.resolveFNumber(photo.exif).takeIf { it.isNotEmpty() }?.let { add("F" to it.removePrefix("F")) }
            }
            val valStyle = CanvasSandbox.makeTextStyle(fonts, family, 400, false, 100f, textColor, alpha, SkiaTextAlign.RIGHT)
            val keyStyle = CanvasSandbox.makeTextStyle(fonts, family, 400, false, 60f, textColor, alpha, SkiaTextAlign.RIGHT)
            items.forEachIndexed { idx, (key, value) ->
                CanvasSandbox.drawTextBottom(c, value, w - 100f, h - 100f - idx * 100f, valStyle)
                val valW = valStyle.measureText(value)
                CanvasSandbox.drawTextBottom(c, key, w - 100f - valW - 20f, h - 110f - idx * 100f, keyStyle)
            }
        }

        val leftStyle = CanvasSandbox.makeTextStyle(fonts, family, 400, false, 70f, textColor, alpha, SkiaTextAlign.LEFT)
        val lens = settings.resolveLensModel(photo.exif)
        val body = listOf(settings.resolveMake(photo.exif), settings.resolveModel(photo.exif)).filter { it.isNotEmpty() }.joinToString(" ")
        CanvasSandbox.drawTextBottom(c, lens, 100f, h - 105f, leftStyle)
        CanvasSandbox.drawTextBottom(c, body, 100f, h - 205f, leftStyle)
        leftStyle.textSize = 50f
        CanvasSandbox.drawTextBottom(c, artist.ifEmpty { settings.resolveTakenAt(photo.exif) }, 100f, h - 305f, leftStyle)
        return surface
    }

    private fun drawMonitorTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#000000")
        val padInside = opts.bool("PADDING_INSIDE", false)
        val compact = opts.bool("COMPACT", false)
        val padTop = opts.num("PADDING_TOP", 0f)
        val padBottom = opts.num("PADDING_BOTTOM", 100f)
        val padLeft = opts.num("PADDING_LEFT", 0f)
        val padRight = opts.num("PADDING_RIGHT", 0f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#ffffff"), COLOR_WHITE)
        val italic = opts.str("FONT_STYLE", "normal").equals("italic", ignoreCase = true)
        val weight = opts.int("FONT_WEIGHT", 500)
        val fontSize = opts.num("FONT_SIZE", 70f)
        val family = opts.str("FONT_FAMILY", "Barlow")

        val surface = CanvasSandbox.create(
            src,
            bg,
            if (padInside) FramePadding(0f, 0f, 0f, 0f) else FramePadding(padTop, padRight, padBottom, padLeft),
            settings.aspectRatio,
            settings.cropToFill,
            scale,
        )
        if (!settings.hideExposureMeter) {
            val style = CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor)
            val w = surface.virtualWidth
            val y = surface.virtualHeight - padBottom / 2f
            val f = settings.resolveFNumber(photo.exif).replace("f/", "F")
            val exp = settings.resolveExposureTime(photo.exif)
            val iso = settings.resolveIso(photo.exif)
            val fl = settings.resolveFocalLength(photo.exif)
            val span = if (compact) w / 2f else w
            val start = if (compact) (w - span) / 2f else 0f
            CanvasSandbox.drawTextMiddle(surface.canvas, f, start + (span / 5f) * 1f, y, style)
            CanvasSandbox.drawTextMiddle(surface.canvas, exp, start + (span / 5f) * 2f, y, style)
            CanvasSandbox.drawTextMiddle(surface.canvas, iso, start + (span / 5f) * 3f, y, style)
            CanvasSandbox.drawTextMiddle(surface.canvas, fl, start + (span / 5f) * 4f, y, style)
        }
        return surface
    }

    private fun drawLightroomTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#1f1f1f")
        val padTop = opts.num("PADDING_TOP", 50f)
        val padBottom = opts.num("PADDING_BOTTOM", 150f)
        val padLeft = opts.num("PADDING_LEFT", 50f)
        val padRight = opts.num("PADDING_RIGHT", 50f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#ffffff"), COLOR_WHITE)
        val italic = opts.str("FONT_STYLE", "normal").equals("italic", ignoreCase = true)
        val weight = opts.int("FONT_WEIGHT", 300)
        val fontSize = opts.num("FONT_SIZE", 50f)
        val family = opts.str("FONT_FAMILY", "Barlow")

        val surface = CanvasSandbox.create(src, bg, FramePadding(padTop, padRight, padBottom, padLeft), settings.aspectRatio, settings.cropToFill, scale)
        val isPortrait = src.height > src.width
        val spacing = if (isPortrait) "  " else "    "
        val rawMake = settings.resolveMake(photo.exif)
        val makerName = if (isPortrait) ShortMakerName.shorten(rawMake) else rawMake

        val exposureText = if (settings.hideExposureMeter) {
            ""
        } else {
            listOf(
                settings.resolveIso(photo.exif),
                settings.resolveExposureTime(photo.exif),
                settings.resolveFNumber(photo.exif),
                settings.resolveFocalLength(photo.exif),
            ).filter { it.isNotEmpty() }.joinToString(spacing)
        }
        val centerText = listOf(makerName, settings.resolveModel(photo.exif), settings.resolveLensModel(photo.exif))
            .filter { it.isNotEmpty() }
            .joinToString(spacing)
        val takenAtText = settings.resolveTakenAt(photo.exif)

        val style = CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor)
        val w = surface.virtualWidth
        val fitted = CanvasSandbox.shrinkToFit(fontSize) { candidate ->
            style.textSize = candidate
            val lw = if (exposureText.isNotEmpty()) style.measureText(exposureText) else 0f
            val rw = if (takenAtText.isNotEmpty()) style.measureText(takenAtText) else 0f
            val leftEdge = padLeft + if (lw > 0f) lw + fontSize else 0f
            val rightEdge = w - padRight - if (rw > 0f) rw + fontSize else 0f
            style.measureText(centerText) > 2f * min(w / 2f - leftEdge, rightEdge - w / 2f)
        }
        style.textSize = fitted
        val y = surface.virtualHeight - padBottom / 2f

        if (exposureText.isNotEmpty()) {
            style.align = SkiaTextAlign.LEFT
            CanvasSandbox.drawTextMiddle(surface.canvas, exposureText, padLeft, y, style)
        }
        style.align = SkiaTextAlign.CENTER
        CanvasSandbox.drawTextMiddle(surface.canvas, centerText, w / 2f, y, style)
        style.align = SkiaTextAlign.RIGHT
        CanvasSandbox.drawTextMiddle(surface.canvas, takenAtText, w - padRight, y, style)
        return surface
    }

    private fun drawCustomLinesTheme(
        src: Image,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
        twoLines: Boolean,
    ): RenderSurface {
        val bg = opts.str("BACKGROUND_COLOR", "#ffffff")
        val padInside = opts.bool("PADDING_INSIDE", true)
        val padTop = opts.num("PADDING_TOP", 100f)
        val padBottom = opts.num("PADDING_BOTTOM", if (twoLines) 350f else 250f)
        val padLeft = opts.num("PADDING_LEFT", 100f)
        val padRight = opts.num("PADDING_RIGHT", 100f)
        val alpha = opts.num("TEXT_ALPHA", 1f)
        val textColor = CanvasSandbox.parseHexColor(opts.str("TEXT_COLOR", "#ffffff"), COLOR_WHITE)
        val align = opts.str("TEXT_ALIGN", "center")
        val italic = opts.str("FONT_STYLE", "normal").equals("italic", ignoreCase = true)
        val weight = opts.int("FONT_WEIGHT", 300)
        val fontSize = opts.num("FONT_SIZE", 70f)
        val family = opts.str("FONT_FAMILY", "Barlow")

        val surface = CanvasSandbox.create(
            src,
            bg,
            if (padInside) FramePadding(0f, 0f, 0f, 0f) else FramePadding(padTop, padRight, padBottom, padLeft),
            settings.aspectRatio,
            settings.cropToFill,
            scale,
        )
        val style = CanvasSandbox.makeTextStyle(fonts, family, weight, italic, fontSize, textColor, alpha, toAlign(align))
        val x = alignX(align, surface.virtualWidth, padLeft, padRight)
        if (!twoLines) {
            CanvasSandbox.drawTextMiddle(surface.canvas, opts.rawStr("TEXT", "Your Text"), x, surface.virtualHeight - padBottom / 2f, style)
        } else {
            CanvasSandbox.drawTextMiddle(surface.canvas, opts.rawStr("TEXT1", "Your Text"), x, surface.virtualHeight - padBottom / 2f - fontSize / 1.5f, style)
            CanvasSandbox.drawTextMiddle(surface.canvas, opts.rawStr("TEXT2", "Your Text"), x, surface.virtualHeight - padBottom / 2f + fontSize / 1.5f, style)
        }
        return surface
    }

    private fun drawPosterTheme(
        src: Image,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val darkMode = opts.bool("DARK_MODE", false)
        val padTop = opts.num("PADDING_TOP", 400f)
        val padBottom = opts.num("PADDING_BOTTOM", 400f)
        val padLeft = opts.num("PADDING_LEFT", 150f)
        val family = opts.str("FONT_FAMILY", "Barlow")
        val shadow = opts.num("SHADOW_SIZE", 10f)
        val textColor = if (darkMode) COLOR_BLACK else COLOR_WHITE
        val shadowColor = if (darkMode) COLOR_WHITE else COLOR_BLACK

        val surface = CanvasSandbox.create(src, if (darkMode) "#ffffff" else "#000000", FramePadding(0f, 0f, 0f, 0f), settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val h = surface.virtualHeight
        val s1 = opts.num("TEXT1_SIZE", 80f)
        val s2 = opts.num("TEXT2_SIZE", 200f)
        val s3 = opts.num("TEXT3_SIZE", 200f)
        val s4 = opts.num("TEXT4_SIZE", 150f)
        val s5 = opts.num("TEXT5_SIZE", 80f)

        fun drawLine(text: String, weight: Int, size: Float, y: Float) {
            if (text.isEmpty()) return
            val style = CanvasSandbox.makeTextStyle(fonts, family, weight, false, size, textColor, align = SkiaTextAlign.LEFT, shadowBlur = shadow, shadowColor = shadowColor)
            CanvasSandbox.drawTextMiddle(c, text, padLeft, y, style)
        }

        drawLine(opts.str("TEXT1", "2001.01.01"), opts.int("TEXT1_WEIGHT", 300), s1, padTop)
        drawLine(opts.str("TEXT2", "Lorem Ipsum"), opts.int("TEXT2_WEIGHT", 500), s2, padTop + s1 * 2f)
        drawLine(opts.str("TEXT3", "dolor sit amet, consectetur"), opts.int("TEXT3_WEIGHT", 500), s3, padTop + s1 * 2f + s2 * 1.2f)
        drawLine(opts.str("TEXT4", "White House"), opts.int("TEXT4_WEIGHT", 500), s4, h - padBottom - s5 * 1.5f)
        drawLine(opts.str("TEXT5", "1600 Pennsylvania Avenue NW, Washington, DC 20500"), opts.int("TEXT5_WEIGHT", 300), s5, h - padBottom)
        return surface
    }

    private fun drawTipTheme(
        src: Image,
        photo: PhotoItem,
        opts: ResolvedOptions,
        settings: AppSettings,
        fonts: FontRegistry,
        scale: Float,
    ): RenderSurface {
        val darkMode = opts.bool("DARK_MODE", false)
        val hideText = opts.bool("HIDE_TEXT", false)
        val padTop = opts.num("PADDING_TOP", 250f)
        val padBottom = opts.num("PADDING_BOTTOM", 125f)
        val tagSize = opts.num("TAG_SIZE", 140f)
        val titleSize = opts.num("TITLE_SIZE", 120f)
        val descSize = opts.num("DESCRIPTION_SIZE", 95f)
        val exifSize = opts.num("EXIF_SIZE", 60f)
        val family = opts.str("FONT_FAMILY", "Barlow")
        val shadow = opts.num("SHADOW_SIZE", 10f)
        val textColor = if (darkMode) COLOR_BLACK else COLOR_WHITE
        val shadowColor = if (darkMode) COLOR_WHITE else COLOR_BLACK

        val surface = CanvasSandbox.create(src, if (darkMode) "#ffffff" else "#000000", FramePadding(0f, 0f, 0f, 0f), settings.aspectRatio, settings.cropToFill, scale)
        val c = surface.canvas
        val cx = surface.virtualWidth / 2f
        val h = surface.virtualHeight

        fun drawCentered(text: String, weight: Int, size: Float, x: Float, y: Float) {
            if (text.isEmpty()) return
            val style = CanvasSandbox.makeTextStyle(fonts, family, weight, false, size, textColor, shadowBlur = shadow, shadowColor = shadowColor)
            CanvasSandbox.drawTextMiddle(c, text, x, y, style)
        }

        if (!hideText) {
            drawCentered(opts.str("TAG", "TIP"), opts.int("TAG_WEIGHT", 700), tagSize, cx, padTop)
            drawCentered(opts.str("TITLE", "01. Lorem ipsum"), opts.int("TITLE_WEIGHT", 500), titleSize, cx, padTop + tagSize + titleSize / 2f)
            drawCentered(opts.str("DESCRIPTION1", "Pellentesque a pharetra justo"), opts.int("DESCRIPTION_WEIGHT", 200), descSize, cx, h - padBottom - exifSize - descSize * 2.2f)
            drawCentered(opts.str("DESCRIPTION2", "Nam maximus risus et rhoncus eleifend"), opts.int("DESCRIPTION_WEIGHT", 200), descSize, cx, h - padBottom - exifSize - descSize)
        }

        if (!settings.hideExposureMeter) {
            val exifW = surface.virtualWidth / 2f
            val exifWeight = opts.int("EXIF_WEIGHT", 500)
            val y = h - padBottom
            drawCentered(settings.resolveFNumber(photo.exif).replace("f/", "F"), exifWeight, exifSize, cx - exifW / 2f + (exifW / 5f) * 1f, y)
            drawCentered(settings.resolveExposureTime(photo.exif), exifWeight, exifSize, cx - exifW / 2f + (exifW / 5f) * 2f, y)
            drawCentered(settings.resolveIso(photo.exif), exifWeight, exifSize, cx - exifW / 2f + (exifW / 5f) * 3f, y)
            drawCentered(settings.resolveFocalLength(photo.exif), exifWeight, exifSize, cx - exifW / 2f + (exifW / 5f) * 4f, y)
        }
        return surface
    }

    private fun drawCinemaScopeTheme(src: Image, scale: Float): RenderSurface {
        val virtualW = VIRTUAL_MAX_SIZE
        val virtualH = VIRTUAL_MAX_SIZE * (1f / 2.35f) * 1.311875f
        val letterbox = (virtualH - VIRTUAL_MAX_SIZE * (1f / 2.35f)) / 2f
        val ratio = src.height.toFloat() / src.width.toFloat().coerceAtLeast(1f)
        val surface = CanvasSandbox.allocateSurface(virtualW, virtualH, scale)
        val c = surface.canvas
        c.clear(COLOR_BLACK)
        val drawH = virtualW * ratio
        val top = -(drawH - virtualH) / 2f
        c.drawImageRect(
            src,
            Rect.makeWH(src.width.toFloat(), src.height.toFloat()),
            Rect.makeLTRB(0f, top, virtualW, top + drawH),
            CanvasSandbox.highQualitySampling,
            null,
            true,
        )
        val black = Paint().apply { color = COLOR_BLACK }
        c.drawRect(Rect.makeLTRB(0f, 0f, virtualW, letterbox), black)
        c.drawRect(Rect.makeLTRB(0f, virtualH - letterbox, virtualW, virtualH), black)
        return surface
    }
}
