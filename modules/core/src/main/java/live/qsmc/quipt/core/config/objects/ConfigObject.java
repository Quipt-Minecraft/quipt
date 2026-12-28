package live.qsmc.quipt.core.config.objects;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.data.JsonSerializable;
import org.json.JSONObject;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public class ConfigObject implements JsonSerializable {

    public String id;
    public String className;
    public final QuiptIntegration integration;

    public ConfigObject(QuiptIntegration integration) {
        this.integration = integration;
        this.className = getClass().getName();
    }

    public ConfigObject(QuiptIntegration integration, String id, JSONObject json) {
        this.integration = integration;
        this.id = id;
        fromJson(json);
    }

    public ConfigObject(QuiptIntegration integration, JSONObject json) {
        this.integration = integration;
        fromJson(json);
    }

    public QuiptIntegration integration() {
        return integration;
    }


    public String id() {
        return id;
    }


    public interface Factory<T extends ConfigObject> {
        default String getClassName(){
            for (Type type : getClass().getGenericInterfaces()) {
                if (type instanceof ParameterizedType p
                        && p.getRawType() == Factory.class
                        && p.getActualTypeArguments()[0] instanceof Class<?> c) {
                    return c.getName();
                }
            }
            return getClass().getName();
        }
        default T createFromJson(QuiptIntegration integration, JSONObject json){
            try {
                T instance = (T) Class.forName(getClassName()).getDeclaredConstructor(QuiptIntegration.class).newInstance(integration);
                instance.fromJson(json);
                return instance;
            } catch (InstantiationException | IllegalAccessException |
                     NoSuchMethodException | ClassNotFoundException | InvocationTargetException e) {
                e.printStackTrace();
                return null;
            }
        }
    }
}
