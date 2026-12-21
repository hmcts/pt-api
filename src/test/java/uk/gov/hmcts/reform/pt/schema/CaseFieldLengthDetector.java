package uk.gov.hmcts.reform.pt.schema;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

public class CaseFieldLengthDetector {

    private CaseFieldLengthDetector() {
    }

    // Key is the field's path from the case class, value is its @CCD max, or null when it has none
    public static Map<String, Integer> extract(Class<?> caseClass) {
        Map<String, Integer> results = new TreeMap<>();
        collect(caseClass, "", caseClass.getPackageName(), results);
        return results;
    }

    private static void collect(Class<?> type, String prefix, String domainPackage, Map<String, Integer> results) {
        // Walk up the superclass chain so inherited fields (e.g. from AddressDetails) are included
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                CCD ccd = field.getAnnotation(CCD.class);

                if (Modifier.isStatic(field.getModifiers())
                    || field.isAnnotationPresent(JsonIgnore.class)
                    || (ccd != null && ccd.ignore())) {
                    continue;
                }

                String path = prefix + fieldName(field);
                Class<?> fieldClass = field.getType();

                if (fieldClass.equals(String.class)) {
                    results.put(path, ccd != null && ccd.max() < Integer.MAX_VALUE ? ccd.max() : null);
                } else if (Collection.class.isAssignableFrom(fieldClass)) {
                    Class<?> elementClass = elementClass(field.getGenericType());
                    if (isDomainClass(elementClass, domainPackage)) {
                        collect(elementClass, path + "[].", domainPackage, results);
                    }
                } else if (isDomainClass(fieldClass, domainPackage)) {
                    collect(fieldClass, path + ".", domainPackage, results);
                }
            }
        }
    }

    private static Class<?> elementClass(Type collectionType) {
        if (!(collectionType instanceof ParameterizedType collection)) {
            return null;
        }

        Type element = collection.getActualTypeArguments()[0];
        if (element instanceof ParameterizedType listValue && listValue.getRawType().equals(ListValue.class)) {
            element = listValue.getActualTypeArguments()[0];
        }

        return element instanceof Class<?> elementClass ? elementClass : null;
    }

    private static boolean isDomainClass(Class<?> type, String domainPackage) {
        return type != null && !type.isEnum() && type.getPackageName().equals(domainPackage);
    }

    private static String fieldName(Field field) {
        JsonProperty property = field.getAnnotation(JsonProperty.class);
        return property == null || property.value().isEmpty() ? field.getName() : property.value();
    }
}
