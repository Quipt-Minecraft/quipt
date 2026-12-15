package live.qsmc.quipt.minecraft;

import live.qsmc.quipt.core.data.Metadata;
import live.qsmc.quipt.core.QuiptIntegration;

import java.io.File;

import static net.kyori.adventure.text.Component.text;

public abstract class MinecraftIntegration<T, I> extends QuiptIntegration {


    private final Metadata metadata;
    private final String name;
    private final String id;
    private final String version;
    private final File folder;
    private final T instance;



    public MinecraftIntegration(Metadata metadata, T instance) {
        this.metadata = metadata;
        this.instance = instance;
        this.name = metadata.value("name", String.class);
        this.id = metadata.value("id", String.class);
        this.version = metadata.value("version", String.class);
        this.folder = metadata.value("folder", File.class);

    }



    public T instance() {
        return instance;
    }

    public String id() {
        return id;
    }

    public Metadata metadata() {
        return metadata;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String version() {
        return version;
    }

    @Override
    public File folder() {
        return folder;
    }




    public abstract I identifier(String id);


    public abstract File addons();
}
