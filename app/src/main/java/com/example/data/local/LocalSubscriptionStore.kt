package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.BillingCycle
import com.example.data.model.ComingSoonFeature
import com.example.data.model.PlanCheckoutMethod
import com.example.data.model.SubscriptionPlanId
import com.example.data.model.SubscriptionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private data class FeatureSeed(
    val id: String,
    val title: String,
    val subtitle: String,
    val planTierLabel: String,
    val defaultVotes: Int
)

private val ROADMAP_SEEDS = listOf(
    FeatureSeed(
        id = "ai_shop_agent",
        title = "24/7 AI Shop Assistant",
        subtitle = "Auto-reply buyers & reserve WhatsApp orders using verified stock",
        planTierLabel = "Growth",
        defaultVotes = 14
    ),
    FeatureSeed(
        id = "social_status_share",
        title = "1-Tap Social Status & Promo Cards",
        subtitle = "Share branded 9:16 WhatsApp Status cards with live Naira prices",
        planTierLabel = "Starter",
        defaultVotes = 11
    ),
    FeatureSeed(
        id = "nafdac_son_intake",
        title = "NAFDAC & SON Batch Intake Check",
        subtitle = "Verify supplier batch numbers & expiry dates before shelf intake",
        planTierLabel = "Growth",
        defaultVotes = 9
    ),
    FeatureSeed(
        id = "multi_branch_tower",
        title = "Multi-Branch Owner Control Tower",
        subtitle = "Monitor variances, sales & staff across multiple depots in one view",
        planTierLabel = "Multi-Branch",
        defaultVotes = 6
    ),
    FeatureSeed(
        id = "pidgin_voice_logger",
        title = "Pidgin Voice-to-Sale Logger",
        subtitle = "Hands-free sales & stock check logging in Nigerian Pidgin or English",
        planTierLabel = "Growth",
        defaultVotes = 12
    )
)

class LocalSubscriptionStore internal constructor(
    private val prefs: SharedPreferences,
    initialBusinessId: String = DEFAULT_BUSINESS_ID
) {
    constructor(context: Context, initialBusinessId: String = DEFAULT_BUSINESS_ID) : this(
        context.getSharedPreferences("stocklens_mvp_prefs", Context.MODE_PRIVATE),
        initialBusinessId
    )

    private var activeBusinessId: String = sanitizeKey(initialBusinessId)

    private val _subscriptionState = MutableStateFlow(readSubscriptionState(activeBusinessId))
    val subscriptionState: StateFlow<SubscriptionUiState> = _subscriptionState.asStateFlow()

    private val _comingSoonFeatures = MutableStateFlow(readFeatures(activeBusinessId))
    val comingSoonFeatures: StateFlow<List<ComingSoonFeature>> = _comingSoonFeatures.asStateFlow()

    fun switchBusiness(businessId: String) {
        val next = sanitizeKey(businessId)
        if (next == activeBusinessId) return
        activeBusinessId = next
        _subscriptionState.value = readSubscriptionState(activeBusinessId)
        _comingSoonFeatures.value = readFeatures(activeBusinessId)
    }

    private fun key(bizId: String, name: String): String = "biz_${bizId}_$name"

    private fun sanitizeKey(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { DEFAULT_BUSINESS_ID }

    private fun readSubscriptionState(bizId: String): SubscriptionUiState {
        val planName = prefs.getString(key(bizId, "active_plan"), SubscriptionPlanId.TRIAL.name)
        val cycleName = prefs.getString(key(bizId, "billing_cycle"), BillingCycle.MONTHLY.name)
        val methodName = prefs.getString(key(bizId, "payment_method"), null)
        val activatedKey = key(bizId, "activated_at_ms")
        val activatedAt = if (prefs.contains(activatedKey)) prefs.getLong(activatedKey, 0L) else null
        return SubscriptionUiState(
            activePlan = SubscriptionPlanId.entries.firstOrNull { it.name == planName }
                ?: SubscriptionPlanId.TRIAL,
            billingCycle = BillingCycle.entries.firstOrNull { it.name == cycleName }
                ?: BillingCycle.MONTHLY,
            trialDaysRemaining = prefs.getInt(key(bizId, "trial_days_remaining"), 14),
            lastPaymentMethod = methodName?.let { m ->
                PlanCheckoutMethod.entries.firstOrNull { it.name == m }
            },
            activatedAtMs = activatedAt
        )
    }

    private fun readFeatures(bizId: String): List<ComingSoonFeature> = ROADMAP_SEEDS.map { seed ->
        val notified = prefs.getBoolean(key(bizId, "notify_${seed.id}"), false)
        val votes = prefs.getInt(key(bizId, "votes_${seed.id}"), seed.defaultVotes)
        ComingSoonFeature(
            id = seed.id,
            title = seed.title,
            subtitle = seed.subtitle,
            planTierLabel = seed.planTierLabel,
            notifiedByUser = notified,
            voteCount = votes
        )
    }

    fun setBillingCycle(cycle: BillingCycle) {
        prefs.edit().putString(key(activeBusinessId, "billing_cycle"), cycle.name).apply()
        _subscriptionState.value = _subscriptionState.value.copy(billingCycle = cycle)
    }

    fun activatePlan(planId: SubscriptionPlanId, method: PlanCheckoutMethod) {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(key(activeBusinessId, "active_plan"), planId.name)
            .putString(key(activeBusinessId, "payment_method"), method.name)
            .putLong(key(activeBusinessId, "activated_at_ms"), now)
            .apply()
        _subscriptionState.value = _subscriptionState.value.copy(
            activePlan = planId,
            lastPaymentMethod = method,
            activatedAtMs = now
        )
    }

    fun toggleFeatureNotifyMe(featureId: String): ComingSoonFeature? {
        val current = _comingSoonFeatures.value
        val target = current.firstOrNull { it.id == featureId } ?: return null
        val nextNotified = !target.notifiedByUser
        val nextVotes = if (nextNotified) target.voteCount + 1 else (target.voteCount - 1).coerceAtLeast(0)
        prefs.edit()
            .putBoolean(key(activeBusinessId, "notify_${featureId}"), nextNotified)
            .putInt(key(activeBusinessId, "votes_${featureId}"), nextVotes)
            .apply()
        val updated = current.map {
            if (it.id == featureId) it.copy(notifiedByUser = nextNotified, voteCount = nextVotes) else it
        }
        _comingSoonFeatures.value = updated
        return updated.firstOrNull { it.id == featureId }
    }

    fun resetActiveBusiness() {
        val prefix = "biz_${activeBusinessId}_"
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
        _subscriptionState.value = readSubscriptionState(activeBusinessId)
        _comingSoonFeatures.value = readFeatures(activeBusinessId)
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        _subscriptionState.value = readSubscriptionState(activeBusinessId)
        _comingSoonFeatures.value = readFeatures(activeBusinessId)
    }

    companion object {
        const val DEFAULT_BUSINESS_ID = "biz_building"
    }
}
