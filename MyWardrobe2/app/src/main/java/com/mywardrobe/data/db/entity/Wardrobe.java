package com.mywardrobe.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "wardrobes")
public class Wardrobe {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "background_image_uri")
    public String backgroundImageUri; // Store as String URI, can be null

    // Constructor (consider adding one if needed, e.g., for easier testing or creation)
    public Wardrobe(String name, String backgroundImageUri) {
        this.name = name;
        this.backgroundImageUri = backgroundImageUri;
    }
} 