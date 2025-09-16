package com.mywardrobe.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.Ignore;

import java.util.Objects;

@Entity(tableName = "clothing_items",
        // Define foreign key constraint to link to the cells table
        foreignKeys = @ForeignKey(entity = Cell.class,
                                   parentColumns = "id",
                                   childColumns = "assigned_cell_id",
                                   onDelete = ForeignKey.SET_NULL), // If a cell is deleted, set clothing item's cell ID to null
        // Add index on the foreign key for faster lookups
        indices = {@Index(value = {"assigned_cell_id"})}
)
public class ClothingItem {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "name")
    public String name;

    /** Store URI as String. Consider using TypeConverters if storing complex types. */
    @ColumnInfo(name = "image_uri")
    public String imageUri;

    /** Nullable Integer to store the foreign key. */
    @ColumnInfo(name = "assigned_cell_id")
    public Integer assignedCellId; // Null if not assigned

    // Default constructor required by Room
    public ClothingItem() {}

    // Convenience constructor
    @Ignore
    public ClothingItem(String name, String imageUri, Integer assignedCellId) {
        this.name = name;
        this.imageUri = imageUri;
        this.assignedCellId = assignedCellId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ClothingItem that = (ClothingItem) o;
        return id == that.id &&
               Objects.equals(name, that.name) &&
               Objects.equals(imageUri, that.imageUri) &&
               Objects.equals(assignedCellId, that.assignedCellId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, imageUri, assignedCellId);
    }

    @Override
    public String toString() {
        return "ClothingItem{" +
               "id=" + id +
               ", name='" + name + '\'' +
               ", imageUri='" + imageUri + '\'' +
               ", assignedCellId=" + assignedCellId +
               '}';
    }
} 