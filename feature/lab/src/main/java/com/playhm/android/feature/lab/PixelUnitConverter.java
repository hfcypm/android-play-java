package com.playhm.android.feature.lab;

import androidx.annotation.NonNull;

public final class PixelUnitConverter {
    private PixelUnitConverter() { }
    public static final class ConversionOutput {
        public final double px, vp, fp, lpx;
        public ConversionOutput(double px, double vp, double fp, double lpx) { this.px=px; this.vp=vp; this.fp=fp; this.lpx=lpx; }
    }
    @NonNull public static ConversionOutput convertFromPx(double px, double density, double fontScale, double screenW, double designW) {
        double sd = Math.max(.1, density), sf = Math.max(.1, fontScale), sw = Math.max(1.0, screenW);
        return new ConversionOutput(px, px / sd, px / (sd * sf), px * (designW / sw));
    }
    public static double toPx(double val, @NonNull String unit, double density, double fontScale, double screenW, double designW) {
        return switch (unit) {
            case "vp" -> val * density;
            case "fp" -> val * density * fontScale;
            case "lpx" -> val * (screenW / Math.max(1.0, designW));
            default -> val;
        };
    }
}
