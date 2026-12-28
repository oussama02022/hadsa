package app.hadsa.domain.economy

sealed interface HintOutcome {
    /** مُنح التلميح دون ثمن. */
    data object GrantedFree : HintOutcome
    /** مُنح بعد خصم [cost]. */
    data class GrantedPaid(val cost: Int) : HintOutcome
    /** لا يكفي الرصيد؛ يمكن عرض إعلان مكافأة إن كان متاحًا. */
    data class NeedsAd(val cost: Int) : HintOutcome
    /** لا يكفي الرصيد ولا إعلان متاح. */
    data class Denied(val cost: Int) : HintOutcome
}

/**
 * سعر التلميحات الثلاثة: الأولى مجانية افتراضيًا، والباقيتان بعملات (قابلة للضبط).
 * القرار نقي: [request] يخصم من المحفظة فقط عند منح مدفوع. مكافأة الإعلان تُمنح لاحقًا بـ[rewardAd].
 */
class HintEconomy(
    private val costs: Map<Int, Int> = mapOf(1 to 0, 2 to 20, 3 to 50),
    private val adReward: Int = 25,
) {
    init {
        require(costs.keys == setOf(1, 2, 3) && costs.values.all { it >= 0 })
        require(adReward > 0)
    }

    fun costOf(tier: Int): Int = costs.getValue(tier.coerceIn(1, 3))

    fun request(tier: Int, wallet: Wallet, adAvailable: Boolean): HintOutcome {
        val cost = costOf(tier)
        if (cost == 0) return HintOutcome.GrantedFree
        if (wallet.spend(cost, "hint$tier")) return HintOutcome.GrantedPaid(cost)
        return if (adAvailable) HintOutcome.NeedsAd(cost) else HintOutcome.Denied(cost)
    }

    /** بعد إكمال إعلان المكافأة فعلًا: يضيف العملات. */
    fun rewardAd(wallet: Wallet): Boolean = wallet.earn(adReward, "ad")
}
