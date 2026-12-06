package com.gradewise.app.data

/**
 * Domain model. Scores are visual indicators, not official PSA subgrades.
 * Probabilities must be calibrated on a labelled dataset before production use.
 */
data class CardInspection(
    val id: String,
    val cardName: String?,
    val frontImageUri: String?,
    val backImageUri: String?,
    val centeringScore: Int?,
    val cornersScore: Int?,
    val edgesScore: Int?,
    val surfaceScore: Int?,
    val estimatedGrade: Int?,
    val confidence: Float?,
    val observations: List<String>,
    val createdAtEpochMs: Long
)

data class GradeDistribution(
    val psa10: Float,
    val psa9: Float,
    val psa8OrLower: Float
) {
    init {
        require(listOf(psa10, psa9, psa8OrLower).all { it in 0f..1f })
        require(kotlin.math.abs(psa10 + psa9 + psa8OrLower - 1f) < 0.001f)
    }
}

data class ProfitInputs(
    val rawPurchasePrice: Double,
    val gradingAndShipping: Double,
    val sellingFeesRate: Double,
    val psa10Resale: Double,
    val psa9Resale: Double,
    val psa8Resale: Double
)

data class ProfitResult(
    val expectedNetRevenue: Double,
    val totalCost: Double,
    val expectedProfit: Double,
    val breakEvenRawPrice: Double
)
