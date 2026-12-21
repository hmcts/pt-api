package uk.gov.hmcts.reform.pt.schema;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

public class ColumnLengthDetector {

    // length is null when the field has no @Column
    public record ColumnInfo(String filename, String table, Integer length, String field, String column) {
        public String toCsv() {
            return String.join(",", filename, table, String.valueOf(length), field, column);
        }
    }

    public static List<ColumnInfo> extract(String basePackage) throws ClassNotFoundException {
        List<ColumnInfo> results = new ArrayList<>();

        try (ScanResult scan = new ClassGraph()
            .enableAnnotationInfo()
            .enableClassInfo()
            .enableClasspath()
            .acceptPackages(basePackage)
            .scan()) {

            for (ClassInfo info : scan.getClassesWithAnnotation(Entity.class.getName())) {
                Class<?> entityClass = Class.forName(info.getName());

                if (!entityClass.isAnnotationPresent(Table.class)) {
                    continue;
                }

                String tableName = entityClass.getAnnotation(Table.class).name();
                String originalFilename = entityClass.getSimpleName() + ".java";

                // Walk up the superclass chain so inherited fields (e.g. from a
                // @MappedSuperclass such as AuditableEntity) are included
                for (Class<?> classUnderInspection = entityClass;
                     classUnderInspection != null && classUnderInspection != Object.class;
                     classUnderInspection = classUnderInspection.getSuperclass()) {

                    if (classUnderInspection != entityClass && classUnderInspection.isAnnotationPresent(Entity.class)) {
                        continue;
                    }

                    for (Field field : classUnderInspection.getDeclaredFields()) {
                        if (!field.getType().equals(String.class) || Modifier.isStatic(field.getModifiers())) {
                            continue;
                        }

                        Column column = field.getAnnotation(Column.class);
                        String columnName = column == null || column.name().isEmpty()
                            ? toSnakeCase(field.getName())
                            : column.name();

                        results.add(new ColumnInfo(
                            originalFilename,
                            tableName,
                            column == null ? null : column.length(),
                            field.getName(),
                            columnName
                        ));
                    }
                }
            }
        }
        return results;
    }

    static String toSnakeCase(String name) {
        return name
            .replaceAll("([A-Z]+)([A-Z][a-z])", "$1_$2")  // IDAMId -> IDAM_Id
            .replaceAll("([a-z])([A-Z])", "$1_$2")        // addressLine -> address_Line
            .replaceAll("([A-Za-z])([0-9])", "$1_$2")     // line1 -> line_1
            .replaceAll("([0-9])([A-Za-z])", "$1_$2")     // 1Line -> 1_Line
            .toLowerCase();
    }
}
