package com.playhm.android.feature.lab;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class CalculatorState {
    @NonNull public final String display;
    @Nullable public final BigDecimal accumulator;
    @Nullable public final Character pendingOp;
    public final boolean resetOnNextDigit, isError;

    public CalculatorState() { this("0", null, null, false, false); }
    public CalculatorState(@NonNull String display, @Nullable BigDecimal accumulator, @Nullable Character pendingOp,
                           boolean resetOnNextDigit, boolean isError) {
        this.display = display; this.accumulator = accumulator; this.pendingOp = pendingOp;
        this.resetOnNextDigit = resetOnNextDigit; this.isError = isError;
    }

    public CalculatorState inputDigit(char d) {
        if (d < '0' || d > '9') throw new IllegalArgumentException("Not a digit: " + d);
        if (isError) return new CalculatorState(String.valueOf(d), null, null, false, false);
        if (resetOnNextDigit) return new CalculatorState(String.valueOf(d), accumulator, pendingOp, false, false);
        String next = "0".equals(display) ? String.valueOf(d) : (display + d);
        if (next.length() > 16) next = next.substring(0, 16);
        return new CalculatorState(next, accumulator, pendingOp, false, false);
    }
    public CalculatorState inputDot() {
        if (isError) return new CalculatorState("0.", null, null, false, false);
        if (resetOnNextDigit) return new CalculatorState("0.", accumulator, pendingOp, false, false);
        return display.contains(".") ? this : new CalculatorState(display + ".", accumulator, pendingOp, false, false);
    }
    public CalculatorState clearAll() { return new CalculatorState(); }
    public CalculatorState toggleSign() {
        if (isError || "0".equals(display)) return this;
        return new CalculatorState(display.startsWith("-") ? display.substring(1) : "-" + display, accumulator, pendingOp, resetOnNextDigit, false);
    }
    public CalculatorState percent() {
        if (isError) return this;
        BigDecimal cur = parse(display); if (cur == null) return this;
        return new CalculatorState(formatNumber(cur.divide(BigDecimal.valueOf(100), MathContext.DECIMAL64).stripTrailingZeros()), accumulator, pendingOp, true, false);
    }
    public CalculatorState applyOperator(char op) {
        if (isError) return this;
        BigDecimal cur = parse(display); if (cur == null) cur = BigDecimal.ZERO;
        if (accumulator != null && pendingOp != null && !resetOnNextDigit) {
            BigDecimal ev = eval(accumulator, cur, pendingOp);
            if (ev == null) return new CalculatorState("Error", null, null, false, true);
            return new CalculatorState(formatNumber(ev), ev, op, true, false);
        }
        return new CalculatorState(display, cur, op, true, false);
    }
    public CalculatorState evaluateEquals() {
        if (isError || accumulator == null || pendingOp == null) return this;
        BigDecimal rhs = parse(display); if (rhs == null) rhs = BigDecimal.ZERO;
        BigDecimal ev = eval(accumulator, rhs, pendingOp);
        if (ev == null) return new CalculatorState("Error", null, null, false, true);
        return new CalculatorState(formatNumber(ev), null, null, true, false);
    }
    @Nullable private static BigDecimal eval(BigDecimal l, BigDecimal r, char op) {
        return switch (op) {
            case '+' -> l.add(r, MathContext.DECIMAL64);
            case '-' -> l.subtract(r, MathContext.DECIMAL64);
            case '*' -> l.multiply(r, MathContext.DECIMAL64);
            case '/' -> r.compareTo(BigDecimal.ZERO) == 0 ? null : l.divide(r, 10, RoundingMode.HALF_UP).stripTrailingZeros();
            default -> r;
        };
    }
    @Nullable private static BigDecimal parse(String s) { try { return new BigDecimal(s); } catch (Exception e) { return null; } }
    @NonNull public static String formatNumber(@NonNull BigDecimal v) {
        String p = v.stripTrailingZeros().toPlainString(); return "-0".equals(p) ? "0" : p;
    }
}
