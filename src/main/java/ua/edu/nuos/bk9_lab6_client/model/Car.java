package ua.edu.nuos.bk9_lab6_client.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record Car(Integer id,
                  String brand,
                  String model,
                  Integer productionYear,
                  String fuelType,
                  String color,
                  Integer mileage,
                  BigDecimal price) {


    public static Car fromMap(Map<String, Object> m) {
        return new Car(
                intOrNull(m.get("id")),
                strOrNull(m.get("brand")),
                strOrNull(m.get("model")),
                intOrNull(m.get("productionYear")),
                strOrNull(m.get("fuelType")),
                strOrNull(m.get("color")),
                intOrNull(m.get("mileage")),
                m.get("price") instanceof BigDecimal bd ? bd : null);
    }


    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("brand", brand);
        m.put("model", model);
        m.put("productionYear", productionYear);
        m.put("fuelType", fuelType);
        m.put("color", color);
        m.put("mileage", mileage);
        m.put("price", price);
        return m;
    }

    private static Integer intOrNull(Object o) {
        return o instanceof BigDecimal bd ? bd.intValue() : null;
    }

    private static String strOrNull(Object o) {
        return o instanceof String s ? s : null;
    }
}
