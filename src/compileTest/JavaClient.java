package consumer;

import io.github.fenrur.signal.JdkSignals;
import io.github.fenrur.signal.MutableSignal;
import io.github.fenrur.signal.Signal;
import io.github.fenrur.signal.Signals;
import io.github.fenrur.signal.operators.SignalExtensions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Flow;

/** Separate Java consumer. The optional Reactive Streams JAR must be absent. */
public final class JavaClient {
    public static void main(String[] args) throws Exception {
        try {
            Class.forName("org.reactivestreams.Publisher");
            throw new AssertionError("Unexpected Reactive Streams dependency");
        } catch (ClassNotFoundException expected) {
            JdkSignals.class.getDeclaredMethods();
        }

        Flow.Publisher<Integer> publisher = subscriber -> subscriber.onSubscribe(new Flow.Subscription() {
            public void request(long amount) { subscriber.onNext(42); }
            public void cancel() {}
        });
        if (JdkSignals.fromPublisher(publisher, 4).getValue() != 4) throw new AssertionError();
        List<Integer> values = new ArrayList<>();
        List<Throwable> errors = new ArrayList<>();
        try (var stop = JdkSignals.subscribe(JdkSignals.fromPublisher(publisher), values::add, errors::add)) {
            if (!values.equals(List.of(42))) throw new AssertionError(values);
        }

        MutableSignal<Integer> input = Signals.mutableSignalOf(2);
        Signal<Integer> quotient = SignalExtensions.map(input, value -> 12 / value);
        try (var stop = JdkSignals.subscribe(quotient, values::add, errors::add)) {
            input.setValue(0);
            input.setValue(3);
        }
        input.setValue(6);
        if (!values.equals(List.of(42, 6, 4))) throw new AssertionError(values);
        if (errors.size() != 1 || !(errors.get(0) instanceof ArithmeticException)) {
            throw new AssertionError(errors);
        }
    }
}
