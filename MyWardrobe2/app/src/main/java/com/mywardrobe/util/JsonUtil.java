package com.mywardrobe.util;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mywardrobe.data.db.entity.Cell;

import java.lang.reflect.Type;
import java.util.List;

public class JsonUtil {

    private static final Gson gson = new Gson();
    private static final Type CELL_LIST_TYPE = new TypeToken<List<Cell>>() {}.getType();

    /**
     * Serializes a list of Cell objects to a JSON string.
     *
     * @param cells The list of cells to serialize.
     * @return JSON string representation, or null if input is null.
     */
    public static String toJson(List<Cell> cells) {
        if (cells == null) {
            return null;
        }
        return gson.toJson(cells, CELL_LIST_TYPE);
    }

    /**
     * Deserializes a JSON string into a list of Cell objects.
     *
     * @param json The JSON string to deserialize.
     * @return List of Cell objects, or null if input is null or invalid JSON.
     */
    public static List<Cell> fromJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            return gson.fromJson(json, CELL_LIST_TYPE);
        } catch (Exception e) {
            // Log error or handle appropriately
            System.err.println("Error deserializing JSON: " + e.getMessage());
            return null;
        }
    }

    // Private constructor to prevent instantiation
    private JsonUtil() {}
} 