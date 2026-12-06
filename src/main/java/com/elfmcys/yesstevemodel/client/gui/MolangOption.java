package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.gui.options.Option;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.function.DoubleFunction;
import java.util.function.Function;

/** Model settings take effect on interaction. The initial read may finish on a later client tick. */
final class MolangOption<T> extends Option<T> {
    private final Component label;
    private final Component description;
    private boolean edited;

    private MolangOption(String title, String desc, AnimatableEntity<?> model, String expression,
                         T initial, DoubleFunction<T> decode, Function<T, String> encode) {
        super("", () -> initial, value -> ModelSettingValue.write(model, encode.apply(value)));
        label = Component.literal(title == null ? "" : title);
        description = Component.literal(desc == null ? "" : desc);
        if (expression != null && !expression.isBlank()) {
            ModelSettingValue.read(model, expression, value -> {
                if (!edited) setCurrent(decode.apply(value));
            });
        }
    }

    static Option<Boolean> ofBoolean(String title, String desc, AnimatableEntity<?> model, String expression) {
        return new MolangOption<>(title, desc, model, expression, false, value -> value > 0,
                value -> expression + (value ? "=1" : "=0"));
    }

    static Option<Double> ofDouble(String title, String desc, AnimatableEntity<?> model, String expression) {
        return new MolangOption<>(title, desc, model, expression, 0d, value -> value,
                value -> expression + "=" + new BigDecimal(Float.toString(value.floatValue())).stripTrailingZeros().toPlainString());
    }

    static Option<Integer> ofIndex(String title, String desc, AnimatableEntity<?> model, String expression, String[] choices) {
        return new MolangOption<>(title, desc, model, expression, 0,
                value -> (int) Math.clamp(Math.round(value), 0, choices.length - 1), index -> choices[index]);
    }

    @Override public Component getLabel() { return label; }
    @Override public Component getDescription() { return description; }

    @Override
    public void setPending(T value) {
        if (!edited || !Objects.equals(get(), value)) write(value);
        edited = true;
        setCurrent(value);
    }
}
