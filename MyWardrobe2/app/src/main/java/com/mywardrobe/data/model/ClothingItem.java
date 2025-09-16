package com.mywardrobe.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;

import com.mywardrobe.data.db.entity.Cell;

import java.util.ArrayList;
import java.util.List;

/**
 * This is a compatibility class that extends the entity class
 * to fix import issues across the codebase.
 */
@Entity(tableName = "clothing_items",
        foreignKeys = @ForeignKey(entity = Cell.class,
                                 parentColumns = "id",
                                 childColumns = "assigned_cell_id",
                                 onDelete = ForeignKey.SET_NULL),
        indices = {@Index(value = {"assigned_cell_id"})},
        inheritSuperIndices = true)
public class ClothingItem extends com.mywardrobe.data.db.entity.ClothingItem {
    // This class exists to maintain backward compatibility with code
    // that imports from com.mywardrobe.data.model
    
    /**
     * Convert from entity to model
     */
    public static ClothingItem fromEntity(com.mywardrobe.data.db.entity.ClothingItem entity) {
        if (entity == null) return null;
        if (entity instanceof ClothingItem) return (ClothingItem) entity;
        
        ClothingItem item = new ClothingItem();
        item.id = entity.id;
        item.name = entity.name;
        item.imageUri = entity.imageUri;
        item.assignedCellId = entity.assignedCellId;
        return item;
    }
    
    /**
     * Convert a list of entities to model items
     */
    public static List<ClothingItem> fromEntityList(List<com.mywardrobe.data.db.entity.ClothingItem> entities) {
        if (entities == null) return null;
        List<ClothingItem> result = new ArrayList<>(entities.size());
        for (com.mywardrobe.data.db.entity.ClothingItem entity : entities) {
            result.add(fromEntity(entity));
        }
        return result;
    }
} 