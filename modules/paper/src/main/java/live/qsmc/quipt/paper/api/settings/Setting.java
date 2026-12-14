package live.qsmc.quipt.paper.api.settings;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.core.data.registries.Registries;
import live.qsmc.quipt.core.data.registries.Registry;

public class Setting extends ConfigObject {

    private ConfigObject value;

    public Setting(QuiptIntegration integration, String id, ConfigObject defaultValue) {
        super(integration);
        super.id = id;
        this.value = defaultValue;
        Registry<ConfigObject> registry;
        if(Registries.key("settings") == null) {
            registry = Registries.register("settings", (k,v) -> new ConfigObject(integration,k,v));
        } else registry = Registries.get(Registries.key("settings"), ConfigObject.class);
        if(registry.get(id).isPresent()) throw new IllegalArgumentException("Setting ID already exists");
        registry.register(id, defaultValue);
    }

    public ConfigObject value() {
        return value;
    }

    public void set(ConfigObject value) {
        this.value = value;
    }

}
