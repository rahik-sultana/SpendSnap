package com.example.expensetracker

import org.junit.Assert.assertEquals
import org.junit.Test

class UserManagerBudgetTest {

    @Test
    fun resolveEffectiveBudget_usesMonthIncomeWhenAutoEnabled() {
        assertEquals(30000L, UserManager.resolveEffectiveBudget(isAutoFromIncome = true, customBudget = 7000L, monthIncome = 30000L))
        assertEquals(0L, UserManager.resolveEffectiveBudget(isAutoFromIncome = true, customBudget = 7000L, monthIncome = 0L))
    }

    @Test
    fun resolveEffectiveBudget_usesCustomBudgetWhenAutoDisabled() {
        assertEquals(15000L, UserManager.resolveEffectiveBudget(isAutoFromIncome = false, customBudget = 15000L, monthIncome = 30000L))
    }

    @Test
    fun resolveBudgetUsagePct_handlesZeroBudgetSafely() {
        assertEquals(0, UserManager.resolveBudgetUsagePct(expense = 5000L, budget = 0L))
        assertEquals(35, UserManager.resolveBudgetUsagePct(expense = 10500L, budget = 30000L))
        assertEquals(120, UserManager.resolveBudgetUsagePct(expense = 36000L, budget = 30000L))
    }
}
