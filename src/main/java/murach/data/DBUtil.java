package murach.data;

import java.util.HashMap;
import java.util.Map;
import javax.persistence.*;

public class DBUtil {
    private static final EntityManagerFactory emf = createEntityManagerFactory();

    private static EntityManagerFactory createEntityManagerFactory() {
        Map<String, Object> properties = new HashMap<>();
        addProperty(properties, "javax.persistence.jdbc.url", "DB_URL");
        addProperty(properties, "javax.persistence.jdbc.user", "DB_USER");
        addProperty(properties, "javax.persistence.jdbc.password", "DB_PASSWORD");
        return Persistence.createEntityManagerFactory("emailListPU", properties);
    }

    private static void addProperty(Map<String, Object> properties, String key, String environmentVariable) {
        String value = System.getenv(environmentVariable);
        if (value != null && !value.trim().isEmpty()) {
            properties.put(key, value);
        }
    }

    public static EntityManagerFactory getEmFactory() {
        return emf;
    }
}
