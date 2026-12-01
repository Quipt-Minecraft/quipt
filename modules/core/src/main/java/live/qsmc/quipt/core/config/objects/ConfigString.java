package live.qsmc.quipt.core.config.objects;

import live.qsmc.quipt.core.QuiptIntegration;
import org.json.JSONObject;

public class ConfigString extends ConfigObject {

    String value;
    public ConfigString(QuiptIntegration integration, String id, String value){
        super(integration);
        this.value = value;
        super.id = id;
    }

    public ConfigString(QuiptIntegration integration, JSONObject json){
        super(integration, json);
    }

    public String value(){
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if(obj instanceof ConfigString string){
            return string.value().equals(value()) && string.id().equals(id());
        }
        return false;
    }

    @Override
    public String toString() {

        return value();
    }
}