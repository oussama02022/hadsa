package app.hadsa.domain.economy

/** حركة في دفتر المحفظة. المبلغ موجب للكسب وسالب للإنفاق. */
data class LedgerEntry(val delta: Int, val reason: String)

/**
 * محفظة عملات بدفتر محدود (آخر [maxLedger] حركة). لا رصيد سالب أبدًا.
 * لا تعرف شيئًا عن الإعلانات أو المراحل: من يربطها يستدعي earn/spend.
 */
class Wallet(initial: Int = 0, private val maxLedger: Int = 200) {
    init { require(initial >= 0 && maxLedger >= 1) }

    var balance: Int = initial
        private set

    private val log = ArrayDeque<LedgerEntry>()
    val ledger: List<LedgerEntry> get() = log.toList()

    fun earn(amount: Int, reason: String): Boolean {
        if (amount <= 0) return false
        // حماية من تجاوز Int
        if (balance > Int.MAX_VALUE - amount) return false
        balance += amount
        record(amount, reason)
        return true
    }

    /** ينفق إن كفى الرصيد؛ وإلا لا يتغير شيء ويرجع false. */
    fun spend(amount: Int, reason: String): Boolean {
        if (amount <= 0 || amount > balance) return false
        balance -= amount
        record(-amount, reason)
        return true
    }

    fun canAfford(amount: Int): Boolean = amount in 1..balance

    private fun record(delta: Int, reason: String) {
        log.addLast(LedgerEntry(delta, reason))
        while (log.size > maxLedger) log.removeFirst()
    }
}
