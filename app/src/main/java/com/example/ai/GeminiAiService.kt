package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ScanDocumentType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AssistantTurn(val isUser: Boolean, val text: String)

/**
 * Integrates Firebase AI Logic (Gemini) with lazy model initialization, explicit
 * ThinkingConfig, split-timeout transient failover, and streaming responses.
 * Never returns mock or hardcoded fallback data.
 */
class GeminiAiService {

    private val scanRowSchema = Schema.obj(
        properties = mapOf(
            "date" to Schema.string(description = "Date au format JJ/MM/AAAA si visible, sinon null", nullable = true),
            "time" to Schema.string(description = "Heure au format HH:mm si visible, sinon null", nullable = true),
            "fluidIntakeMl" to Schema.integer(description = "Quantité de boisson consommée en mL (null si absente)", nullable = true),
            "drinkType" to Schema.string(description = "Type de boisson si visible", nullable = true),
            "voidedVolumeMl" to Schema.integer(description = "Volume uriné spontané en mL uniquement (ne jamais confondre avec RPM ou sondage)", nullable = true),
            "pvrMl" to Schema.integer(description = "Résidu post-mictionnel (RPM / PVR / bladder scanner) en mL uniquement", nullable = true),
            "catheterVolumeMl" to Schema.integer(description = "Volume recueilli par sondage uniquement en mL", nullable = true),
            "urgency" to Schema.boolean(description = "Envie urgente d'uriner si explicitement cochée/écrite", nullable = true),
            "leak" to Schema.boolean(description = "Fuite urinaire si explicitement cochée/écrite", nullable = true),
            "painScore" to Schema.integer(description = "Douleur ou gêne sur 10 si chiffrée", nullable = true),
            "notes" to Schema.string(description = "Observations manuscrites fidèlement retranscrites", nullable = true),
            "measurementType" to Schema.string(description = "Ex: miction, residu_post_mictionnel, sondage, boisson, poche_graduee, bladder_scanner"),
            "uncertainFields" to Schema.array(
                items = Schema.string(),
                description = "Noms exacts des champs dont la lecture est incertaine, floue ou estimée (ex: voidedVolumeMl, pvrMl, time, date)"
            )
        ),
        optionalProperties = listOf(
            "date", "time", "fluidIntakeMl", "drinkType", "voidedVolumeMl",
            "pvrMl", "catheterVolumeMl", "urgency", "leak", "painScore", "notes"
        )
    )

    private val scanResultSchema = Schema.obj(
        properties = mapOf(
            "detectedDocumentType" to Schema.string(description = "Type de support détecté en français"),
            "isGraduatedContainer" to Schema.boolean(description = "true s'il s'agit d'une poche ou d'un récipient gradué"),
            "readabilityStatus" to Schema.enumeration(values = listOf("bonne", "moyenne", "faible")),
            "generalWarning" to Schema.string(description = "Alerte utile si image floue, reflets, graduations partiellement lisibles, ou null", nullable = true),
            "rows" to Schema.array(
                items = scanRowSchema,
                description = "Toutes les lignes de mesure visibles dans l'image, sans jamais inventer de valeur"
            )
        ),
        optionalProperties = listOf("generalWarning")
    )

    private val scanSystemInstruction: Content = content {
        text(
            """
            Tu es un module de transcription médicale rigoureux pour l'application Urosnap.
            Règles ABSOLUES :
            1. Réponds uniquement en français dans le JSON structuré.
            2. NE JAMAIS inventer une valeur illisible ou absente : renvoie null et ajoute le champ concerné dans uncertainFields si la lecture est douteuse.
            3. Distingue STRICTEMENT :
               - voidedVolumeMl : volume uriné spontanément (miction normale)
               - pvrMl : résidu post-mictionnel (RPM / PVR / bladder scanner après miction)
               - catheterVolumeMl : volume recueilli par sondage
               - fluidIntakeMl : boissons consommées
               Ne les confonds JAMAIS.
            4. Pour une poche ou un récipient gradué, ne propose un volume que si les graduations ET le niveau du liquide sont suffisamment visibles. Ajoute systématiquement le champ estimé dans uncertainFields et précise dans generalWarning qu'une confirmation manuelle est requise.
            5. Si le document contient plusieurs lignes, retranscris TOUTES les lignes visibles.
            6. Ne pose aucun diagnostic médical.
            """.trimIndent()
        )
    }

    private fun scanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scanResultSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = scanConfig(ThinkingLevel.LOW),
            systemInstruction = scanSystemInstruction
        )
    }

    private val fallbackScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = scanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = scanSystemInstruction
        )
    }

    private val assistantSystemInstruction: Content = content {
        text(
            """
            Tu es l'assistant de suivi personnel Urosnap. Tu réponds exclusivement en français, de manière claire, bienveillante, concise et accessible à tous les âges.
            Règles STRICTES :
            1. Base-toi EXCLUSIVEMENT sur les données chiffrées locales fournies dans le contexte. N'invente jamais de mesure ou de tendance.
            2. Distingue explicitement les données manquantes (« non mesuré ») des valeurs égales à 0 mL.
            3. Mentionne toujours les unités (mL), la période analysée et le nombre de mesures (n=...) quand tu cites une moyenne.
            4. Si le contexte signale des données de démonstration, rappelle-le brièvement.
            5. INTERDICTION ABSOLUE de poser un diagnostic médical, d'interpréter une pathologie, de prescrire un traitement ou de recommander une modification de traitement. Invite à partager les mesures et le rapport PDF avec un professionnel de santé ou un urologue pour toute décision médicale.
            """.trimIndent()
        )
    }

    private fun assistantConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAssistantModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = assistantConfig(ThinkingLevel.LOW),
            systemInstruction = assistantSystemInstruction
        )
    }

    private val fallbackAssistantModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = assistantConfig(ThinkingLevel.MINIMAL),
            systemInstruction = assistantSystemInstruction
        )
    }

    suspend fun analyzeDocumentPhoto(
        bitmap: Bitmap,
        selectedType: ScanDocumentType
    ): ScanAnalysisResult {
        val prompt = content {
            image(bitmap)
            text(
                "Type de support indiqué par l'utilisateur : ${selectedType.labelFr} (${selectedType.hintFr}). " +
                    "Analyse l'image et retranscris toutes les mesures visibles sans rien inventer."
            )
        }

        val jsonText = runWithFallback(primaryScanModel, fallbackScanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini n’a renvoyé aucune donnée exploitable pour cette image.")
        }
        return ScanJsonParser.parse(jsonText, selectedType)
    }

    suspend fun askAssistantStream(
        question: String,
        statsContext: String,
        history: List<AssistantTurn>,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(12).map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val contextualMessage = "$statsContext\n\nQuestion de l'utilisateur : $question"

        return runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
