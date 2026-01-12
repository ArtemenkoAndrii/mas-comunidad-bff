package common.validation;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.validation.valueextraction.ExtractedValue;
import jakarta.validation.valueextraction.UnwrapByDefault;
import jakarta.validation.valueextraction.ValueExtractor;
import org.openapitools.jackson.nullable.JsonNullable;

@RegisterForReflection
@UnwrapByDefault
public final class JsonNullableValueExtractor
        implements ValueExtractor<JsonNullable<@ExtractedValue ?>> {

    @Override
    public void extractValues(JsonNullable<?> originalValue,
                              ValueExtractor.ValueReceiver receiver) {
        // undefined -> поле не прислали, пропускаем валидацию
        if (originalValue == null || !originalValue.isPresent()) {
            return;
        }
        // present(null|value) -> отдаём внутрь для проверок (@NotNull/@Size/...)
        receiver.value(null, originalValue.orElse(null));
    }
}