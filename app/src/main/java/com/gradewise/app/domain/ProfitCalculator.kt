package com.gradewise.app.domain

import com.gradewise.app.data.GradeDistribution
import com.gradewise.app.data.ProfitInputs
import com.gradewise.app.data.ProfitResult

object ProfitCalculator {
    fun calculate(input: ProfitInputs, distribution: GradeDistribution): ProfitResult {
        require(input.rawPurchasePrice >= 0 && input.gradingAndShipping >= 0)
        require(input.sellingFeesRate in 0.0..0.99)
        val weightedSale = distribution.psa10 * input.psa10Resale +
            distribution.psa9 * input.psa9Resale +
            distribution.psa8OrLower * input.psa8Resale
        val netRevenue = weightedSale * (1.0 - input.sellingFeesRate)
        val fixedCosts = input.gradingAndShipping
        val total = input.rawPurchasePrice + fixedCosts
        return ProfitResult(
            expectedNetRevenue = netRevenue,
            totalCost = total,
            expectedProfit = netRevenue - total,
            breakEvenRawPrice = netRevenue - fixedCosts
        )
    }
}
