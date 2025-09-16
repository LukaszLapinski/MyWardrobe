package com.mywardrobe.util;

/**
 * Used as a wrapper for data that is exposed via a LiveData that represents an event.
 * This is used for one-time events that shouldn't be triggered again if the observer
 * is reconfigured.
 */
public class Event<T> {

    private final T content;
    private boolean hasBeenHandled = false;

    public Event(T content) {
        this.content = content;
    }

    /**
     * Returns the content and prevents its use again.
     */
    public T getContentIfNotHandled() {
        if (hasBeenHandled) {
            return null;
        } else {
            hasBeenHandled = true;
            return content;
        }
    }

    /**
     * Returns the content, even if it's already been handled.
     */
    public T peekContent() {
        return content;
    }

    /**
     * Returns whether the event has been handled.
     */
    public boolean hasBeenHandled() {
        return hasBeenHandled;
    }
} 