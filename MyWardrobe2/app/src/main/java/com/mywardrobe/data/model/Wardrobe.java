package com.mywardrobe.data.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "wardrobes")
public class Wardrobe {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "name")
    public String name;

    // Store the URI as a String
    @ColumnInfo(name = "background_image_uri")
    public String backgroundImageUri;

    // Default constructor required by Room
    public Wardrobe() {}

    // Convenience constructor (optional)
    @androidx.room.Ignore
    public Wardrobe(String name, String backgroundImageUri) {
        this.name = name;
        this.backgroundImageUri = backgroundImageUri;
    }

    // Recommended: equals(), hashCode(), toString()
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Wardrobe wardrobe = (Wardrobe) o;
        return id == wardrobe.id &&
               Objects.equals(name, wardrobe.name) &&
               Objects.equals(backgroundImageUri, wardrobe.backgroundImageUri);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, backgroundImageUri);
    }

    @Override
    public String toString() {
        // Useful for Spinner display
        return name != null ? name : "Wardrobe " + id;
    }
} 