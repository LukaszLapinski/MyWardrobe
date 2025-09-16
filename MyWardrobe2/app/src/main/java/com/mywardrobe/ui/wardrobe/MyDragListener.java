package com.mywardrobe.ui.wardrobe;

import android.util.Log;
import android.view.DragEvent;
import android.view.View;

/**
 * Custom drag listener implementation for handling drag and drop of clothing items
 */
public class MyDragListener implements View.OnDragListener {
    private static final String TAG = "MyDragListener";

    @Override
    public boolean onDrag(View v, DragEvent event) {
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                // Log the start of drag operation
                Log.d(TAG, "Drag started on view: " + v.getId());
                return true;
            case DragEvent.ACTION_DRAG_ENTERED:
                // Handle visual feedback when drag enters a view
                v.setAlpha(0.7f);
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                // Reset visual feedback when drag exits a view
                v.setAlpha(1.0f);
                return true;
            case DragEvent.ACTION_DROP:
                // Handle drop event - this is a placeholder implementation
                Log.d(TAG, "Item dropped on view: " + v.getId());
                v.setAlpha(1.0f);
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                // Clean up after drag ends
                v.setAlpha(1.0f);
                return true;
            default:
                return false;
        }
    }
} 