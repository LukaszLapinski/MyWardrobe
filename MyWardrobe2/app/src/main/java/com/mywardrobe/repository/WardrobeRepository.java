package com.mywardrobe.repository;

import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.Wardrobe;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;

/**
 * Compatibility interface for code that imports from the old package
 */
public interface WardrobeRepository extends com.mywardrobe.data.repository.WardrobeRepository {
    // This is just a compatibility interface that extends the actual interface
    // No additional methods needed
} 