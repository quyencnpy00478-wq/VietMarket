package com.vietmarket.util;

import java.text.NumberFormat;
import java.util.Locale;

/** Định dạng tiền tệ Việt Nam: 1.250.000 ₫ */
public final class MoneyUtil {

    private MoneyUtil() {
    }

    public static String format(java.math.BigDecimal amount) {
        if (amount == null) {
            return "0 ₫";
        }
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(amount) + " ₫";
    }
}
