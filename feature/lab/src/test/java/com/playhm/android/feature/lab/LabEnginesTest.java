package com.playhm.android.feature.lab;

import static org.junit.Assert.*;
import java.util.*;
import org.junit.Test;

public class LabEnginesTest {
    @Test public void calculatorEvaluatesAndGuardsDivZero() {
        CalculatorState r = new CalculatorState().inputDigit('1').inputDigit('2').applyOperator('+')
            .inputDigit('8').applyOperator('*').inputDigit('3').evaluateEquals();
        assertEquals("60", r.display);
        CalculatorState dz = new CalculatorState().inputDigit('9').applyOperator('/').inputDigit('0').evaluateEquals();
        assertTrue(dz.isError); assertEquals("Error", dz.display);
    }
    @Test public void pixelConverterRoundTrips() {
        PixelUnitConverter.ConversionOutput o = PixelUnitConverter.convertFromPx(108, 3, 1, 1080, 720);
        assertEquals(36.0, o.vp, .001); assertEquals(36.0, o.fp, .001); assertEquals(72.0, o.lpx, .001);
        assertEquals(108.0, PixelUnitConverter.toPx(36, "vp", 3, 1, 1080, 720), .001);
    }
    @Test public void labToolOrderingNormalizesAndRoundTrips() {
        List<LabTool> all = Arrays.asList(LabTool.values());
        List<LabTool> norm = LabToolOrdering.normalize(List.of("TODO","NET_TEST","CALCULATOR"), all);
        assertEquals(List.of(LabTool.TODO, LabTool.NET_TEST, LabTool.CALCULATOR), norm.subList(0, 3));
        assertEquals(all.size(), norm.size());
        assertEquals(all, LabToolOrdering.normalize(List.of(), all));
        List<LabTool> dirty = LabToolOrdering.normalize(List.of("UNKNOWN","TODO","TODO"," "), all);
        assertEquals(all.size(), dirty.size()); assertEquals(LabTool.TODO, dirty.get(0));
    }
}
