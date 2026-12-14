package live.qsmc.quipt.core.data.registries;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.data.JsonSerializable;
import live.qsmc.quipt.core.data.MapFunction;
import org.json.JSONObject;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public class Registries {

    private static final Map<RegistryKey, Registry<?>> registries = new HashMap<>();
    private static final Map<String, RegistryKey> keys = new HashMap<>();

    private static QuiptIntegration.Logger logger;

    //Utility Class
    private Registries(){}

    public static void initialize(QuiptIntegration.Logger logger){
        Registries.logger = logger;
    }


    public static <T> Registry<T> register(String key, MapFunction<String, JSONObject, T> defaultSupplier) {
        if (keys.containsKey(key)) throw new IllegalArgumentException("Key already registered: " + key);
        RegistryKey registryKey = new RegistryKey(key);
        keys.put(key, registryKey);
        Registry<T> registry = new Registry<>(registryKey, defaultSupplier);
        registries.put(registryKey, registry);
        logger.log("Registries", "Registered new registry: " + key);
        return registry;
    }

    public static RegistryKey key(String key) {

        if (!keys.containsKey(key))
            return null;

        return keys.get(key);
    }

    @Deprecated
    public static Registry<?> get(String key) {
        return registries.get(key(key));
    }

    @Deprecated
    public static <T> Registry<T> get(String key, Class<T> type) {
        return get(key(key), type);
    }


    public static <T> Registry<T> get(RegistryKey key, Class<T> type) throws ClassCastException {
        return (Registry<T>) registries.get(key);
    }


    public static Registry<?> get(RegistryKey key) {
        return registries.get(key);
    }

    public static void reset() {
        for (Registry<?> registry : registries.values()) {
            registry.clear();
        }
        keys.clear();
    }

    public static Collection<RegistryKey> keys() {
        return keys.values();
    }

    public static JSONObject dump() {
        JSONObject root = new JSONObject();
        for (Map.Entry<String, RegistryKey> keyEntry : keys.entrySet()) {
            String skey = keyEntry.getKey();
            RegistryKey key = keyEntry.getValue();
            Registry<?> registry = registries.get(key);
            JSONObject json = new JSONObject();
            registry.forEach((s, instance) -> {
                json.put(s, instance instanceof JsonSerializable serial ? serial.json() : instance.toString());
            });
            root.put(skey, json);
        }
        return root;
    }

    public static void dump(QuiptIntegration.Logger logger) {
        for (Map.Entry<String, RegistryKey> keyEntry : keys.entrySet()) {
            String skey = keyEntry.getKey();
            RegistryKey key = keyEntry.getValue();
            Registry<?> registry = registries.get(key);
            logger.log("Registries", "Dumping Registry: " + skey);
            registry.forEach((s, instance) -> {
                logger.log("Registries", "Key: '" + skey + ":" + s + "'");
                logger.log("Registries", "Value: " + instance.toString());
            });
        }
    }
}