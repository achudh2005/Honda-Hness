package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "document_records")
public class DocumentRecord {

    public static final String[] CATEGORIES = {
            "Registration Certificate (RC)",
            "Insurance",
            "Pollution Certificate (PUC)",
            "Driving Licence",
            "Service Bills",
            "Purchase Invoice",
            "Warranty",
            "Other"
    };

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String category = "Other";

    public long issueDateMillis;
    public long expiryDateMillis;
    public String notes = "";

    @NonNull
    public String encryptedFileName = "";

    public String originalFileName = "";
    public String mimeType = "";
    public long sizeBytes;
    public long addedDateMillis;
    public boolean isImportant;
}
