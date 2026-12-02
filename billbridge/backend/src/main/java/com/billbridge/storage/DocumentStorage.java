package com.billbridge.storage;

/** Private document storage. Local-disk implementation now; an S3/MinIO implementation with signed URLs arrives in Stage 3. */
public interface DocumentStorage {
    /** Stores bytes under a generated, unguessable key inside the folder and returns the key. */
    String store(String folder, String extension, byte[] data);

    byte[] load(String key);

    void delete(String key);
}
