package com.lifegrid.service;

import java.util.List;

/** Default categories offered by the finance and budget modules. */
public final class FinanceCategories {
    private FinanceCategories() {}

    public static final List<String> EXPENSE = List.of(
            "Food", "Shopping", "Education", "Transport", "Health", "Entertainment", "Bills", "Other");
    public static final List<String> INCOME = List.of(
            "Salary", "Freelance", "Allowance", "Gift", "Investment", "Other");
    public static final List<String> PAYMENT_METHODS = List.of(
            "Cash", "UPI", "Card", "Net Banking", "Wallet", "Other");
}
