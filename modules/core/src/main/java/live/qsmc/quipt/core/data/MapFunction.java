package live.qsmc.quipt.core.data;

@FunctionalInterface
public interface MapFunction<K,V,R>  {

    public R apply(K key, V value);
}


