package com.afrina.aimuse.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.DeepBlack

data class StudioEnvironment(
    val id: String,
    val labelEn: String,
    val labelFa: String
)

val STUDIO_ENVIRONMENTS = listOf(
    StudioEnvironment("Poolside Lounge", "Poolside", "لب استخر"),
    StudioEnvironment("Sunset Riviera Beach", "Seaside Beach", "کنار ساحل"),
    StudioEnvironment("Modern High-Tech Office", "Executive Office", "دفتر کار"),
    StudioEnvironment("Luxury Bedroom & Bed", "Bedroom & Bed", "روی تخت و اتاق خواب"),
    StudioEnvironment("Modern Designer Kitchen", "Designer Kitchen", "آشپزخانه مدرن"),
    StudioEnvironment("Grand Home Living Salon", "Living Salon", "سالن منزل"),
    StudioEnvironment("Haute Couture Showroom", "Couture Showroom", "مزون مد"),
    StudioEnvironment("Royal Persian Garden", "Persian Garden", "باغ ایرانی"),
    StudioEnvironment("Paris Fashion Studio", "Paris Atelier", "استودیو پاریس"),
    StudioEnvironment("Neo-Tokyo Future Loft", "Future Loft", "لافت مدرن")
)

fun DrawScope.drawEnvironmentBackdrop(environment: String) {
    val w = size.width
    val h = size.height

    when {
        "Pool" in environment || "استخر" in environment -> {
            // Sky and sunset reflection above luxury infinity pool
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A2940), Color(0xFF2B5876), Color(0xFF0E7490)),
                    startY = 0f,
                    endY = h * 0.62f
                ),
                size = Size(w, h * 0.62f)
            )
            // Warm glowing sun near horizon
            drawCircle(
                color = ChampagneGold.copy(alpha = 0.35f),
                radius = w * 0.14f,
                center = Offset(w * 0.78f, h * 0.25f)
            )
            // Infinity pool water surface
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0891B2), Color(0xFF0E7490), Color(0xFF164E63)),
                    startY = h * 0.62f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.62f),
                size = Size(w, h * 0.38f)
            )
            // Water shimmer ripples
            for (i in 1..4) {
                val y = h * (0.66f + i * 0.07f)
                drawLine(
                    color = Color(0xFF67E8F9).copy(alpha = 0.35f),
                    start = Offset(w * 0.1f * i, y),
                    end = Offset(w * (0.4f + 0.1f * i), y),
                    strokeWidth = 2f
                )
            }
            // Marble poolside deck edge
            drawRect(
                color = Color(0xFFD6CFC2).copy(alpha = 0.35f),
                topLeft = Offset(0f, h * 0.59f),
                size = Size(w, 6f)
            )
        }

        "Beach" in environment || "ساحل" in environment -> {
            // Golden hour seaside sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E1B4B), Color(0xFF7C2D12), Color(0xFFD97706)),
                    startY = 0f,
                    endY = h * 0.52f
                ),
                size = Size(w, h * 0.52f)
            )
            drawCircle(
                color = Color(0xFFFDE68A).copy(alpha = 0.45f),
                radius = w * 0.12f,
                center = Offset(w * 0.25f, h * 0.36f)
            )
            // Ocean waves
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F766E), Color(0xFF115E59)),
                    startY = h * 0.52f,
                    endY = h * 0.72f
                ),
                topLeft = Offset(0f, h * 0.52f),
                size = Size(w, h * 0.2f)
            )
            // Seafoam shoreline
            drawLine(
                color = Color(0xFFE0F2FE).copy(alpha = 0.55f),
                start = Offset(0f, h * 0.72f),
                end = Offset(w, h * 0.72f),
                strokeWidth = 3f
            )
            // Warm golden sand
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFC29B61).copy(alpha = 0.7f), Color(0xFF785A32).copy(alpha = 0.85f)),
                    startY = h * 0.72f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.72f),
                size = Size(w, h * 0.28f)
            )
        }

        "Office" in environment || "دفتر" in environment -> {
            // Sleek executive night skyline backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0B0B0E))
                ),
                size = size
            )
            // Panoramic floor-to-ceiling window mullions
            for (i in 1..3) {
                val x = w * (i / 4f)
                drawLine(
                    color = ChampagneGold.copy(alpha = 0.22f),
                    start = Offset(x, 0f),
                    end = Offset(x, h * 0.75f),
                    strokeWidth = 2f
                )
            }
            // City towers outside window
            val towerHeights = listOf(0.32f, 0.45f, 0.28f, 0.50f, 0.36f)
            towerHeights.forEachIndexed { idx, th ->
                val bw = w * 0.12f
                val bx = w * 0.08f + idx * (w * 0.18f)
                drawRect(
                    color = Color(0xFF334155).copy(alpha = 0.5f),
                    topLeft = Offset(bx, h * (0.72f - th)),
                    size = Size(bw, h * th)
                )
            }
            // Executive mahogany desk silhouette at bottom
            drawRect(
                color = Color(0xFF2B1D14),
                topLeft = Offset(w * 0.06f, h * 0.76f),
                size = Size(w * 0.88f, h * 0.24f)
            )
            drawLine(
                color = ChampagneGold.copy(alpha = 0.4f),
                start = Offset(w * 0.06f, h * 0.76f),
                end = Offset(w * 0.94f, h * 0.76f),
                strokeWidth = 2f
            )
        }

        "Bedroom" in environment || "Bed" in environment || "اتاق خواب" in environment || "تخت" in environment -> {
            // Warm romantic luxury bedroom suite
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F141A), Color(0xFF311E26), Color(0xFF170F13))
                ),
                size = size
            )
            // Warm bedside chandelier / sconce ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ChampagneGold.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.35f),
                    radius = w * 0.28f
                ),
                center = Offset(w * 0.18f, h * 0.35f),
                radius = w * 0.28f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ChampagneGold.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.35f),
                    radius = w * 0.28f
                ),
                center = Offset(w * 0.82f, h * 0.35f),
                radius = w * 0.28f
            )
            // Tufted Velvet Bed Headboard
            drawRoundRect(
                color = Color(0xFF422732).copy(alpha = 0.85f),
                topLeft = Offset(w * 0.14f, h * 0.42f),
                size = Size(w * 0.72f, h * 0.34f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = ChampagneGold.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.14f, h * 0.42f),
                size = Size(w * 0.72f, h * 0.34f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 2f)
            )
            // Silk bedding & cushions
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF3E5D8).copy(alpha = 0.45f), Color(0xFF7D5A65).copy(alpha = 0.7f)),
                    startY = h * 0.68f,
                    endY = h
                ),
                topLeft = Offset(w * 0.08f, h * 0.68f),
                size = Size(w * 0.84f, h * 0.32f)
            )
        }

        "Kitchen" in environment || "آشپزخانه" in environment -> {
            // Modern designer marble kitchen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F2421), Color(0xFF2C332E), Color(0xFF161917))
                ),
                size = size
            )
            // Pendant warm lights hanging from top
            for (xFrac in listOf(0.25f, 0.5f, 0.75f)) {
                drawLine(
                    color = ChampagneGold.copy(alpha = 0.5f),
                    start = Offset(w * xFrac, 0f),
                    end = Offset(w * xFrac, h * 0.18f),
                    strokeWidth = 2f
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                    radius = 12f,
                    center = Offset(w * xFrac, h * 0.2f)
                )
            }
            // Kitchen cabinetry backdrop
            drawRect(
                color = Color(0xFF3A3632).copy(alpha = 0.55f),
                topLeft = Offset(w * 0.08f, h * 0.26f),
                size = Size(w * 0.84f, h * 0.42f)
            )
            // Marble Kitchen Island Countertop
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFE7E2DA).copy(alpha = 0.5f), Color(0xFFD6CEC2).copy(alpha = 0.65f))
                ),
                topLeft = Offset(w * 0.04f, h * 0.72f),
                size = Size(w * 0.92f, h * 0.28f)
            )
        }

        "Living" in environment || "Salon" in environment || "سالن" in environment -> {
            // Grand home living salon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1D1814), Color(0xFF2F261E), Color(0xFF14110E))
                ),
                size = size
            )
            // Arched salon window
            drawArc(
                color = Color(0xFF3B4C66).copy(alpha = 0.55f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.3f, h * 0.12f),
                size = Size(w * 0.4f, h * 0.45f)
            )
            // Chandelier radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ChampagneGold.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.14f),
                    radius = w * 0.35f
                ),
                center = Offset(w * 0.5f, h * 0.14f),
                radius = w * 0.35f
            )
            // Velvet Salon Sofa silhouette
            drawRoundRect(
                color = Color(0xFF4A3B31).copy(alpha = 0.78f),
                topLeft = Offset(w * 0.1f, h * 0.68f),
                size = Size(w * 0.8f, h * 0.26f),
                cornerRadius = CornerRadius(14f, 14f)
            )
        }

        "Garden" in environment || "باغ" in environment -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1F13), Color(0xFF1A3826), Color(0xFF07130B))
                ),
                size = size
            )
            // Persian arched garden gate silhouette
            val arch = Path().apply {
                moveTo(w * 0.2f, h * 0.85f)
                lineTo(w * 0.2f, h * 0.35f)
                quadraticTo(w * 0.5f, h * 0.08f, w * 0.8f, h * 0.35f)
                lineTo(w * 0.8f, h * 0.85f)
            }
            drawPath(
                path = arch,
                color = ChampagneGold.copy(alpha = 0.3f),
                style = Stroke(width = 3f)
            )
        }

        "Paris" in environment || "پاریس" in environment -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F1926), Color(0xFF372C42), Color(0xFF130F17))
                ),
                size = size
            )
            // Eiffel silhouette hint
            drawLine(
                color = ChampagneGold.copy(alpha = 0.3f),
                start = Offset(w * 0.5f, h * 0.12f),
                end = Offset(w * 0.38f, h * 0.85f),
                strokeWidth = 2.5f
            )
            drawLine(
                color = ChampagneGold.copy(alpha = 0.3f),
                start = Offset(w * 0.5f, h * 0.12f),
                end = Offset(w * 0.62f, h * 0.85f),
                strokeWidth = 2.5f
            )
        }

        "Future" in environment || "لافت" in environment -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0B2E), Color(0xFF35124E), Color(0xFF0E061A))
                ),
                size = size
            )
            drawLine(
                color = Color(0xFF22D3EE).copy(alpha = 0.35f),
                start = Offset(0f, h * 0.72f),
                end = Offset(w, h * 0.72f),
                strokeWidth = 2f
            )
        }

        else -> {
            // Haute Couture Showroom spotlight
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2D241B), DeepBlack),
                    center = Offset(w / 2f, h * 0.35f),
                    radius = w * 0.75f
                ),
                size = size
            )
            drawRect(
                color = ChampagneGold.copy(alpha = 0.25f),
                topLeft = Offset(14f, 14f),
                size = Size(w - 28f, h - 28f),
                style = Stroke(width = 1.5f)
            )
        }
    }
}
