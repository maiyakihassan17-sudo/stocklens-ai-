package com.example.ai

import android.util.Log
import com.example.data.model.IndustryTemplate
import com.example.data.model.ManagerPermissions
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Transcription
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private const val TAG = "StockLensVoice"
private const val LIVE_MODEL_PRIMARY = "gemini-3.1-flash-live-preview"
private const val LIVE_MODEL_FALLBACK = "gemini-2.5-flash-native-audio-preview-12-2025"

enum class VoiceSessionStatus {
    IDLE,
    CONNECTING,
    LIVE,
    ERROR
}

data class VoiceTranscriptLine(
    val id: Long,
    val speaker: String, // "You", "StockLens", "Action"
    val text: String
)

data class VoiceUiState(
    val status: VoiceSessionStatus = VoiceSessionStatus.IDLE,
    val statusNote: String = "Tap the mic to talk with your store inventory",
    val lines: List<VoiceTranscriptLine> = emptyList(),
    val errorMessage: String? = null
)

interface VoiceSystemBridge {
    fun getStoreSummary(): String
    fun getAlertsAndVariances(): String
    fun lookupSku(query: String): String
    fun listCreditDebtors(): String
    fun recordSale(skuName: String, quantity: Int, paymentMethod: String): String
    fun updateSkuPrice(skuName: String, newPriceNaira: Double): String
    fun switchTemplate(templateId: String): String
    fun getSupplierReliability(): String
}

@OptIn(PublicPreviewAPI::class)
class StockLensLiveVoiceService {

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var activeSession: LiveSession? = null
    private var lineCounter = 1L

    private fun buildDeclarations(): List<FunctionDeclaration> = listOf(
        FunctionDeclaration(
            name = "get_store_summary",
            description = "Get overall store summary: active depot, SKU count, total stock value (if permitted), today's sales, variance count, and low-stock count.",
            parameters = emptyMap(),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "list_alerts_and_variances",
            description = "List all low-stock items needing reorder, recent stock count variances, quarantined batches, and cost-jump alerts.",
            parameters = emptyMap(),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "lookup_sku",
            description = "Look up live stock balance, selling price, unit conversion, and verification status for a specific product.",
            parameters = mapOf(
                "query" to Schema.string(description = "Product name or partial keyword such as cement, tiles, coartem, coke, indomie")
            ),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "list_credit_debtors",
            description = "List trade and contractor customers who owe credit balances and invoice aging days.",
            parameters = emptyMap(),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "record_counter_sale",
            description = "Log a counter sale or damage write-off in retail units.",
            parameters = mapOf(
                "sku_name" to Schema.string(description = "Product name to sell or write off"),
                "quantity" to Schema.integer(description = "Number of retail units"),
                "payment_method" to Schema.enumeration(
                    values = listOf("CASH", "TRANSFER_POS", "DAMAGE_WRITEOFF"),
                    description = "Payment type or damage write-off"
                )
            ),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "update_sku_price",
            description = "Update the counter selling price in Naira for a product (requires Owner or price update permission).",
            parameters = mapOf(
                "sku_name" to Schema.string(description = "Product name"),
                "new_price_naira" to Schema.double(description = "New selling price in Nigerian Naira")
            ),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "switch_industry_template",
            description = "Switch the active store depot view to another template.",
            parameters = mapOf(
                "template_id" to Schema.enumeration(
                    values = listOf("building_materials", "pharmacy", "beverage", "fmcg"),
                    description = "Industry template ID"
                )
            ),
            optionalParameters = emptyList()
        ),
        FunctionDeclaration(
            name = "get_supplier_reliability",
            description = "Get supplier reliability scores (0-100) based on delivery speed and invoice accuracy for the active depot.",
            parameters = emptyMap(),
            optionalParameters = emptyList()
        )
    )

    private fun buildLiveModel(
        modelName: String,
        role: UserRole,
        permissions: ManagerPermissions,
        template: IndustryTemplate
    ): LiveGenerativeModel {
        val roleRules = when (role) {
            UserRole.OWNER ->
                "Current user is Store OWNER with full access to all figures, margins, audits, credit ledgers, and actions."
            UserRole.ATTENDANT ->
                "Current user is Sales ATTENDANT (Chinedu - Sales). Allow stock lookups and recording counter sales/damage, but STRICTLY withhold cost prices, profit margins, total stock valuations, credit ledger details, and price updates."
            UserRole.MANAGER -> buildString {
                append("Current user is Store MANAGER. Follow these strict Owner-configured rules: ")
                append("viewFinancialValues=${permissions.viewFinancialValues}; ")
                append("viewAuditHistory=${permissions.viewAuditHistory}; ")
                append("viewCreditLedger=${permissions.viewCreditLedger}; ")
                append("allowCounterSales=${permissions.allowCounterSales}; ")
                append("allowPriceUpdates=${permissions.allowPriceUpdates}. ")
                append("If a permission is false, politely inform the Manager that the Owner has restricted that information or action.")
            }
        }

        val instructionText = """
            You are StockLens Voice, a calm, natural, helpful store assistant for Nigerian retail and wholesale merchants.
            Active store depot: ${template.depotName} (${template.displayName}).
            $roleRules
            Keep spoken answers short, clear, and practical (1-3 sentences). Speak Nigerian Naira clearly (e.g., "8,900 Naira").
            Always use the provided tool functions to inspect real store data before answering inventory, variance, sales, or credit questions.
        """.trimIndent()

        return Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = modelName,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("Sadaltager"))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            tools = listOf(Tool.functionDeclarations(buildDeclarations())),
            systemInstruction = content { text(instructionText) }
        )
    }

    suspend fun startSession(
        role: UserRole,
        permissions: ManagerPermissions,
        template: IndustryTemplate,
        bridge: VoiceSystemBridge
    ) {
        stopSession()
        _state.value = VoiceUiState(
            status = VoiceSessionStatus.CONNECTING,
            statusNote = "Connecting voice session…",
            lines = emptyList()
        )

        try {
            val session = try {
                buildLiveModel(LIVE_MODEL_PRIMARY, role, permissions, template).connect()
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "Primary Live model connect failed, trying fallback", primaryErr)
                buildLiveModel(LIVE_MODEL_FALLBACK, role, permissions, template).connect()
            }

            activeSession = session
            _state.value = _state.value.copy(
                status = VoiceSessionStatus.LIVE,
                statusNote = "Listening — speak naturally",
                errorMessage = null
            )

            val config = liveAudioConversationConfig {
                functionCallHandler = { call ->
                    handleToolCall(call, bridge)
                }
                transcriptHandler = { input: Transcription?, output: Transcription? ->
                    input?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { txt ->
                        appendOrMergeTranscript("You", txt)
                    }
                    output?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { txt ->
                        appendOrMergeTranscript("StockLens", txt)
                    }
                }
                goAwayHandler = {
                    _state.value = _state.value.copy(
                        statusNote = "Voice session wrapping up soon — reconnect if needed"
                    )
                }
                enableInterruptions = true
            }

            session.startAudioConversation(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live voice session error", e)
            _state.value = _state.value.copy(
                status = VoiceSessionStatus.ERROR,
                statusNote = "Could not connect voice assistant",
                errorMessage = e.localizedMessage ?: "Check network or microphone permission and try again."
            )
            runCatching { activeSession?.close() }
            activeSession = null
        }
    }

    suspend fun sendQuickTextPrompt(prompt: String) {
        val session = activeSession ?: return
        if (session.isClosed()) return
        appendOrMergeTranscript("You", prompt)
        runCatching {
            session.send(prompt, turnComplete = true)
        }.onFailure { err ->
            Log.w(TAG, "Quick prompt send failed: ${err.message}")
        }
    }

    suspend fun stopSession() {
        val session = activeSession
        activeSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
        }
        _state.value = _state.value.copy(
            status = VoiceSessionStatus.IDLE,
            statusNote = "Tap the mic to talk with your store inventory"
        )
    }

    private fun appendOrMergeTranscript(speaker: String, chunk: String) {
        val current = _state.value.lines.toMutableList()
        val last = current.lastOrNull()
        if (last != null && last.speaker == speaker) {
            val separator = if (last.text.endsWith(" ") || chunk.startsWith(" ")) "" else " "
            current[current.lastIndex] = last.copy(text = (last.text + separator + chunk).trim())
        } else {
            current.add(VoiceTranscriptLine(id = lineCounter++, speaker = speaker, text = chunk))
        }
        _state.value = _state.value.copy(lines = current.takeLast(30))
    }

    private fun handleToolCall(call: FunctionCallPart, bridge: VoiceSystemBridge): FunctionResponsePart {
        val args = call.args
        val resultText = when (call.name) {
            "get_store_summary" -> bridge.getStoreSummary()
            "list_alerts_and_variances" -> bridge.getAlertsAndVariances()
            "lookup_sku" -> {
                val query = args["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                bridge.lookupSku(query)
            }
            "list_credit_debtors" -> bridge.listCreditDebtors()
            "record_counter_sale" -> {
                val skuName = args["sku_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val qty = args["quantity"]?.jsonPrimitive?.intOrNull ?: 1
                val method = args["payment_method"]?.jsonPrimitive?.contentOrNull ?: "CASH"
                val res = bridge.recordSale(skuName, qty, method)
                appendOrMergeTranscript("Action", res)
                res
            }
            "update_sku_price" -> {
                val skuName = args["sku_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val price = args["new_price_naira"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val res = bridge.updateSkuPrice(skuName, price)
                appendOrMergeTranscript("Action", res)
                res
            }
            "switch_industry_template" -> {
                val templateId = args["template_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val res = bridge.switchTemplate(templateId)
                appendOrMergeTranscript("Action", res)
                res
            }
            "get_supplier_reliability" -> bridge.getSupplierReliability()
            else -> "Unknown tool ${call.name}"
        }

        val json: JsonObject = buildJsonObject {
            put("result", resultText)
        }
        return FunctionResponsePart(
            name = call.name,
            response = json,
            id = call.id
        )
    }
}
