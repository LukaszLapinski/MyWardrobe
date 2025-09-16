package com.mywardrobe.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

// Need to import Wardrobe from the correct package too
import com.mywardrobe.data.db.entity.Wardrobe;

@Entity(tableName = "cells",
        foreignKeys = @ForeignKey(entity = Wardrobe.class,
                                   parentColumns = "id",
                                   childColumns = "wardrobe_id",
                                   onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"wardrobe_id"})}
)
public class Cell {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "wardrobe_id")
    public int wardrobeId;

    @ColumnInfo(name = "row_index")
    public int row;

    @ColumnInfo(name = "col_index")
    public int col;

    @ColumnInfo(name = "row_span", defaultValue = "1")
    public int rowSpan = 1;

    @ColumnInfo(name = "col_span", defaultValue = "1")
    public int colSpan = 1;

    @ColumnInfo(name = "name", defaultValue = "")
    public String name = "";

    // Default constructor required by Room
    public Cell() {}

    // Convenience constructor (optional)
    @Ignore // Use androidx.room.Ignore
    public Cell(int wardrobeId, int row, int col) {
        this.wardrobeId = wardrobeId;
        this.row = row;
        this.col = col;
        this.rowSpan = 1;
        this.colSpan = 1;
    }

    // TODO: Add equals() and hashCode() methods for proper comparison
    // TODO: Add toString() for debugging
} 