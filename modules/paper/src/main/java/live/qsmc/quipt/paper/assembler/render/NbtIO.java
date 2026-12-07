package live.qsmc.quipt.paper.assembler.render;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Minimal NBT reader/writer for structure files.
 * Compounds are represented as {@code Map<String, Object>}, lists as {@code List<Object>},
 * and all other tags as their boxed Java type or primitive array.
 */
public final class NbtIO {

    private static final int TAG_END = 0;
    private static final int TAG_BYTE = 1;
    private static final int TAG_SHORT = 2;
    private static final int TAG_INT = 3;
    private static final int TAG_LONG = 4;
    private static final int TAG_FLOAT = 5;
    private static final int TAG_DOUBLE = 6;
    private static final int TAG_BYTE_ARRAY = 7;
    private static final int TAG_STRING = 8;
    private static final int TAG_LIST = 9;
    private static final int TAG_COMPOUND = 10;
    private static final int TAG_INT_ARRAY = 11;
    private static final int TAG_LONG_ARRAY = 12;

    private NbtIO() {
    }

    /**
     * Read a root compound from a stream. Gzip compression is detected automatically.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> read(InputStream stream) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(stream);
        buffered.mark(2);
        int first = buffered.read();
        int second = buffered.read();
        buffered.reset();
        InputStream source = first == 0x1f && second == 0x8b ? new GZIPInputStream(buffered) : buffered;

        DataInputStream in = new DataInputStream(source);
        int type = in.readUnsignedByte();
        if (type != TAG_COMPOUND) {
            throw new IOException("Root tag is not a compound: " + type);
        }
        in.readUTF();
        return (Map<String, Object>) readPayload(in, type);
    }

    /**
     * Write a root compound to a stream using gzip compression.
     */
    public static void write(Map<String, Object> root, OutputStream stream) throws IOException {
        GZIPOutputStream gzip = new GZIPOutputStream(stream);
        DataOutputStream out = new DataOutputStream(gzip);
        out.writeByte(TAG_COMPOUND);
        out.writeUTF("");
        writePayload(out, root);
        out.flush();
        gzip.finish();
    }

    private static Object readPayload(DataInputStream in, int type) throws IOException {
        switch (type) {
            case TAG_BYTE:
                return in.readByte();
            case TAG_SHORT:
                return in.readShort();
            case TAG_INT:
                return in.readInt();
            case TAG_LONG:
                return in.readLong();
            case TAG_FLOAT:
                return in.readFloat();
            case TAG_DOUBLE:
                return in.readDouble();
            case TAG_BYTE_ARRAY: {
                byte[] bytes = new byte[in.readInt()];
                in.readFully(bytes);
                return bytes;
            }
            case TAG_STRING:
                return in.readUTF();
            case TAG_LIST: {
                int elementType = in.readUnsignedByte();
                int length = in.readInt();
                List<Object> list = new ArrayList<>(Math.max(length, 0));
                for (int i = 0; i < length; i++) {
                    list.add(readPayload(in, elementType));
                }
                return list;
            }
            case TAG_COMPOUND: {
                Map<String, Object> compound = new LinkedHashMap<>();
                int childType;
                while ((childType = in.readUnsignedByte()) != TAG_END) {
                    String name = in.readUTF();
                    compound.put(name, readPayload(in, childType));
                }
                return compound;
            }
            case TAG_INT_ARRAY: {
                int[] ints = new int[in.readInt()];
                for (int i = 0; i < ints.length; i++) {
                    ints[i] = in.readInt();
                }
                return ints;
            }
            case TAG_LONG_ARRAY: {
                long[] longs = new long[in.readInt()];
                for (int i = 0; i < longs.length; i++) {
                    longs[i] = in.readLong();
                }
                return longs;
            }
            default:
                throw new IOException("Unknown NBT tag type: " + type);
        }
    }

    private static int typeOf(Object value) throws IOException {
        if (value instanceof Byte) return TAG_BYTE;
        if (value instanceof Short) return TAG_SHORT;
        if (value instanceof Integer) return TAG_INT;
        if (value instanceof Long) return TAG_LONG;
        if (value instanceof Float) return TAG_FLOAT;
        if (value instanceof Double) return TAG_DOUBLE;
        if (value instanceof byte[]) return TAG_BYTE_ARRAY;
        if (value instanceof String) return TAG_STRING;
        if (value instanceof List) return TAG_LIST;
        if (value instanceof Map) return TAG_COMPOUND;
        if (value instanceof int[]) return TAG_INT_ARRAY;
        if (value instanceof long[]) return TAG_LONG_ARRAY;
        throw new IOException("Unsupported NBT value: " + (value == null ? "null" : value.getClass().getName()));
    }

    private static void writePayload(DataOutputStream out, Object value) throws IOException {
        switch (typeOf(value)) {
            case TAG_BYTE:
                out.writeByte((Byte) value);
                break;
            case TAG_SHORT:
                out.writeShort((Short) value);
                break;
            case TAG_INT:
                out.writeInt((Integer) value);
                break;
            case TAG_LONG:
                out.writeLong((Long) value);
                break;
            case TAG_FLOAT:
                out.writeFloat((Float) value);
                break;
            case TAG_DOUBLE:
                out.writeDouble((Double) value);
                break;
            case TAG_BYTE_ARRAY: {
                byte[] bytes = (byte[]) value;
                out.writeInt(bytes.length);
                out.write(bytes);
                break;
            }
            case TAG_STRING:
                out.writeUTF((String) value);
                break;
            case TAG_LIST: {
                List<?> list = (List<?>) value;
                int elementType = list.isEmpty() ? TAG_END : typeOf(list.get(0));
                out.writeByte(elementType);
                out.writeInt(list.size());
                for (Object element : list) {
                    if (typeOf(element) != elementType) {
                        throw new IOException("NBT lists cannot contain mixed tag types");
                    }
                    writePayload(out, element);
                }
                break;
            }
            case TAG_COMPOUND: {
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    out.writeByte(typeOf(entry.getValue()));
                    out.writeUTF(String.valueOf(entry.getKey()));
                    writePayload(out, entry.getValue());
                }
                out.writeByte(TAG_END);
                break;
            }
            case TAG_INT_ARRAY: {
                int[] ints = (int[]) value;
                out.writeInt(ints.length);
                for (int i : ints) {
                    out.writeInt(i);
                }
                break;
            }
            case TAG_LONG_ARRAY: {
                long[] longs = (long[]) value;
                out.writeInt(longs.length);
                for (long l : longs) {
                    out.writeLong(l);
                }
                break;
            }
            default:
                throw new IOException("Unsupported NBT value: " + value);
        }
    }
}
