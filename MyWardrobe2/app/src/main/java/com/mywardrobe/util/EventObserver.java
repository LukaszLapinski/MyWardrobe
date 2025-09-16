package com.mywardrobe.util;

import androidx.lifecycle.Observer;

// Import Event from the correct package
import com.mywardrobe.util.Event;

/**
 * An [Observer] for [Event]s, simplifying the pattern of checking if the [Event]'s content has
 * already been handled.
 *
 * [onEventUnhandledContent] is *only* called if the [Event]'s contents has not been handled.
 */
public class EventObserver<T> implements Observer<Event<T>> {
    private final OnEventUnhandledContent<T> onEventUnhandledContent;

    public interface OnEventUnhandledContent<T> {
        void onEventUnhandledContent(T t);
    }

    public EventObserver(OnEventUnhandledContent<T> onEventUnhandledContent) {
        this.onEventUnhandledContent = onEventUnhandledContent;
    }

    @Override
    public void onChanged(Event<T> event) {
        if (event != null) {
            T content = event.getContentIfNotHandled();
            if (content != null) {
                onEventUnhandledContent.onEventUnhandledContent(content);
            }
        }
    }
} 