package com.northfield.slabyard.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.northfield.slabyard.domain.model.AiTakeoffDraft
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.RebarBarSize
import com.northfield.slabyard.domain.model.RebarSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class AiTakeoffPayload(
    val title: String = "Parsed Job Sketch",
    val shape: String = "MONOLITHIC_SLAB",
    val lengthFt: Double = 28.0,
    val widthFt: Double = 22.0,
    val thicknessIn: Double = 5.0,
    val haunchWidthIn: Double = 16.0,
    val haunchDepthIn: Double = 18.0,
    val pierDiameterIn: Double = 12.0,
    val pierDepthIn: Double = 48.0,
    val pierCount: Int = 6,
    val rebarSize: String = "NO_4",
    val rebarSpacingIn: Int = 16,
    val pricePerYardUsd: Double = 172.0,
    val psiRating: Int = 4000,
    val summary: String = "Extracted slab geometry and mix rate.",
)

interface AiTakeoffRepository {
    suspend fun parsePhotoToTakeoff(imageUri: Uri?): AiTakeoffDraft

    fun buildOfflineSampleTakeoff(): AiTakeoffDraft
}

class FirebaseAiTakeoffRepository(
    private val context: Context,
) : AiTakeoffRepository {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    override suspend fun parsePhotoToTakeoff(imageUri: Uri?): AiTakeoffDraft = withContext(Dispatchers.IO) {
        if (imageUri == null) {
            return@withContext buildOfflineSampleTakeoff()
        }
        val bitmap = decodeScaledBitmap(imageUri)
        if (bitmap == null) {
            return@withContext buildOfflineSampleTakeoff().copy(
                sourceLabel = "Offline Fallback (Image unreadable)",
            )
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            return@withContext buildOfflineSampleTakeoff().copy(
                sourceLabel = "Offline Sketch Parser (Firebase unprovisioned in CI)",
            )
        }

        runCatching {
            val model =
                Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = "gemini-2.5-flash",
                    generationConfig =
                        generationConfig {
                            responseMimeType = "application/json"
                            temperature = 0.2f
                        },
                )
            val prompt =
                "Analyze this construction slab sketch or concrete supplier batch ticket. " +
                    "Return strict JSON with keys: title, shape (RECTANGULAR_SLAB, L_SHAPED_SLAB, " +
                    "MONOLITHIC_SLAB, STRIP_FOOTING, SONOTUBE_PIER), lengthFt, widthFt, thicknessIn, " +
                    "haunchWidthIn, haunchDepthIn, pierDiameterIn, pierDepthIn, pierCount, " +
                    "rebarSize (NO_3, NO_4, NO_5), rebarSpacingIn (12, 16, 18, 24), " +
                    "pricePerYardUsd, psiRating, summary."
            val response =
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    },
                )
            val rawText = response.text.orEmpty()
            val payload = json.decodeFromString<AiTakeoffPayload>(extractJsonObject(rawText))
            payload.toDraft(sourceLabel = "Gemini 2.5 Flash (Firebase AI Logic)")
        }.getOrElse { error ->
            buildOfflineSampleTakeoff().copy(
                sourceLabel = "Offline Fallback (${error.javaClass.simpleName})",
            )
        }
    }

    override fun buildOfflineSampleTakeoff(): AiTakeoffDraft =
        AiTakeoffDraft(
            title = "Shop Pad + Thickened Haunch (Ticket #418)",
            shape = PourShape.MONOLITHIC_SLAB,
            lengthFt = 30.0,
            widthFt = 24.0,
            thicknessIn = 6.0,
            haunchWidthIn = 16.0,
            haunchDepthIn = 18.0,
            pierDiameterIn = 12.0,
            pierDepthIn = 48.0,
            pierCount = 6,
            rebarSize = RebarBarSize.NO_4,
            rebarSpacing = RebarSpacing.OC_16,
            pricePerYardUsd = 174.0,
            psiRating = 4000,
            sourceLabel = "Offline Batch Ticket Preview",
            rawSummary =
                "30' x 24' x 6\" monolithic shop pad, 16\"x18\" haunch, #4 @ 16\" O.C., 4000 PSI @ $174/yd3.",
        )

    private fun decodeScaledBitmap(uri: Uri): Bitmap? =
        runCatching {
            val maxSide = 1280
            val bounds =
                BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxSide * 2 || bounds.outHeight / sampleSize > maxSide * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw =
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return null
            if (raw.width <= maxSide && raw.height <= maxSide) {
                raw
            } else {
                val scale = maxSide.toFloat() / maxOf(raw.width, raw.height).toFloat()
                val scaled =
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).toInt().coerceAtLeast(1),
                        (raw.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                if (scaled !== raw) raw.recycle()
                scaled
            }
        }.getOrNull()

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }

    private fun AiTakeoffPayload.toDraft(sourceLabel: String): AiTakeoffDraft {
        val parsedShape =
            PourShape.entries.firstOrNull { it.name.equals(shape.trim(), ignoreCase = true) }
                ?: PourShape.MONOLITHIC_SLAB
        val parsedRebar =
            RebarBarSize.entries.firstOrNull { it.name.equals(rebarSize.trim(), ignoreCase = true) }
                ?: RebarBarSize.NO_4
        val parsedSpacing =
            RebarSpacing.entries.minByOrNull { kotlin.math.abs(it.inches - rebarSpacingIn) }
                ?: RebarSpacing.OC_16
        return AiTakeoffDraft(
            title = title.ifBlank { "Parsed Takeoff" }.take(60),
            shape = parsedShape,
            lengthFt = lengthFt.coerceIn(1.0, 400.0),
            widthFt = widthFt.coerceIn(1.0, 400.0),
            thicknessIn = thicknessIn.coerceIn(2.0, 36.0),
            haunchWidthIn = haunchWidthIn.coerceIn(6.0, 48.0),
            haunchDepthIn = haunchDepthIn.coerceIn(6.0, 72.0),
            pierDiameterIn = pierDiameterIn.coerceIn(6.0, 60.0),
            pierDepthIn = pierDepthIn.coerceIn(12.0, 240.0),
            pierCount = pierCount.coerceIn(1, 200),
            rebarSize = parsedRebar,
            rebarSpacing = parsedSpacing,
            pricePerYardUsd = pricePerYardUsd.coerceIn(0.0, 1000.0),
            psiRating = psiRating.coerceIn(2000, 8000),
            sourceLabel = sourceLabel,
            rawSummary = summary.take(240),
        )
    }
}
