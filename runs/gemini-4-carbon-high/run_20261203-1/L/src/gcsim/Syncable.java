package gcsim;

/** A server-side value that is mirrored to the client when it changes. */
public interface Syncable {
    String syncKey();

    int syncValue();

    boolean isDirty();

    void clearDirty();
}
