package live.qsmc.quipt.core.data.registries;

import live.qsmc.quipt.core.data.JsonSerializable;

public abstract class RegistryObject implements JsonSerializable {

    public String id;

    public RegistryObject(String id) {
        this.id = id;
    }

}
