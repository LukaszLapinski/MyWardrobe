package com.mywardrobe.util;

import com.mywardrobe.data.model.Cell;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

public class JsonUtilTest {

    @Test
    public void toJson_nullInput_returnsNull() {
        assertNull(JsonUtil.toJson(null));
    }

    @Test
    public void toJson_emptyList_returnsEmptyJsonArray() {
        List<Cell> cells = new ArrayList<>();
        assertEquals("[]", JsonUtil.toJson(cells));
    }

    @Test
    public void toJson_validList_returnsCorrectJson() {
        List<Cell> cells = new ArrayList<>();
        Cell cell1 = new Cell(1, 0, 0);
        cell1.id = 10; // Gson includes all fields by default
        Cell cell2 = new Cell(1, 1, 2);
        cell2.id = 11;
        cell2.rowSpan = 2;
        cell2.colSpan = 3;
        cells.add(cell1);
        cells.add(cell2);

        String expectedJson = "[{\"id\":10,\"gridId\":1,\"row_index\":0,\"col_index\":0,\"rowSpan\":1,\"colSpan\":1},{\"id\":11,\"gridId\":1,\"row_index\":1,\"col_index\":2,\"rowSpan\":2,\"colSpan\":3}]";
        assertEquals(expectedJson, JsonUtil.toJson(cells));
    }

    @Test
    public void fromJson_nullInput_returnsNull() {
        assertNull(JsonUtil.fromJson(null));
    }

    @Test
    public void fromJson_emptyJsonArray_returnsEmptyList() {
        List<Cell> cells = JsonUtil.fromJson("[]");
        assertNotNull(cells);
        assertTrue(cells.isEmpty());
    }

    @Test
    public void fromJson_invalidJson_returnsNull() {
        assertNull(JsonUtil.fromJson("{"));
        assertNull(JsonUtil.fromJson("[{\"id\":1}]")); // Missing fields might cause issues depending on strictness
    }

    @Test
    public void fromJson_validJson_returnsCorrectList() {
        String json = "[{\"id\":10,\"gridId\":1,\"row_index\":0,\"col_index\":0,\"rowSpan\":1,\"colSpan\":1},{\"id\":11,\"gridId\":1,\"row_index\":1,\"col_index\":2,\"rowSpan\":2,\"colSpan\":3}]";

        List<Cell> cells = JsonUtil.fromJson(json);
        assertNotNull(cells);
        assertEquals(2, cells.size());

        Cell cell1 = cells.get(0);
        assertEquals(10, cell1.id);
        assertEquals(1, cell1.gridId);
        assertEquals(0, cell1.row);
        assertEquals(0, cell1.col);
        assertEquals(1, cell1.rowSpan);
        assertEquals(1, cell1.colSpan);

        Cell cell2 = cells.get(1);
        assertEquals(11, cell2.id);
        assertEquals(1, cell2.gridId);
        assertEquals(1, cell2.row);
        assertEquals(2, cell2.col);
        assertEquals(2, cell2.rowSpan);
        assertEquals(3, cell2.colSpan);
    }
} 