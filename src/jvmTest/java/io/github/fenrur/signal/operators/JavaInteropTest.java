package io.github.fenrur.signal.operators;

import io.github.fenrur.signal.BindableMutableSignal;
import io.github.fenrur.signal.MutableSignal;
import io.github.fenrur.signal.Signal;
import io.github.fenrur.signal.Signals;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JavaInteropTest {
    @Test
    void existingFacadeAndNewListOperatorsWorkFromJava() {
        MutableSignal<List<Integer>> items = Signals.mutableSignalOf(Arrays.asList(10, 20));
        MutableSignal<Integer> index = Signals.mutableSignalOf(0);
        Signal<Integer> size = SignalExtensions.size(items);
        Signal<Integer> selected = SignalExtensions.getListSignal(items, index);
        assertEquals(10, selected.getValue().intValue());
        SignalExtensions.addToList(items, 30);
        index.setValue(2);
        assertEquals(3, size.getValue().intValue());
        assertEquals(30, selected.getValue().intValue());
    }

    @Test
    void mutableBindingsWorkWithNumericAndPrimitiveArrayOverloads() {
        MutableSignal<int[]> items = Signals.mutableSignalOf(new int[] {20, 40});
        BindableMutableSignal<Integer> index = Signals.bindableMutableSignalOf(0, false);
        Signal<Integer> selected = SignalExtensions.getOrNullIntArray(items, index);
        Signal<Integer> doubled = SignalExtensions.timesIntValue(selected, 2);
        assertEquals(40, doubled.getValue().intValue());

        MutableSignal<Integer> next = Signals.mutableSignalOf(1);
        index.bindTo(next);
        assertEquals(80, doubled.getValue().intValue());
        index.setValue(0);
        SignalExtensions.setIntArray(items, 0, 3);
        assertEquals(0, next.getValue().intValue());
        assertEquals(6, doubled.getValue().intValue());
    }

    @Test
    void javaTypesExposeBothConstantAndReactiveOverloads() {
        MutableSignal<BigDecimal> price = Signals.mutableSignalOf(new BigDecimal("2.50"));
        MutableSignal<BigDecimal> units = Signals.mutableSignalOf(new BigDecimal("3"));
        Signal<BigDecimal> total = BigDecimalSignalExtensions.times(price, units);
        Signal<BigDecimal> withFee = BigDecimalSignalExtensions.plus(total, new BigDecimal("0.50"));
        assertEquals(new BigDecimal("8.00"), withFee.getValue());
        units.setValue(new BigDecimal("5"));
        assertEquals(new BigDecimal("13.00"), withFee.getValue());
    }
}
