package com.mywardrobe.data.repository;

import com.mywardrobe.data.db.CellDao;
import com.mywardrobe.data.db.WardrobeDao;
import com.mywardrobe.data.db.entity.Cell;
import com.mywardrobe.data.db.entity.Wardrobe;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;

@Singleton // Scoped to the application lifecycle
public class WardrobeRepositoryImpl implements WardrobeRepository {

    private final CellDao cellDao;
    private final WardrobeDao wardrobeDao;

    @Inject
    public WardrobeRepositoryImpl(CellDao cellDao, WardrobeDao wardrobeDao) {
        this.cellDao = cellDao;
        this.wardrobeDao = wardrobeDao;
    }

    @Override
    public Flowable<List<Wardrobe>> getAllWardrobes() {
        return wardrobeDao.getAllWardrobes().subscribeOn(Schedulers.io());
    }

    @Override
    public Maybe<Wardrobe> getWardrobeById(int wardrobeId) {
        return wardrobeDao.getWardrobeById(wardrobeId).subscribeOn(Schedulers.io());
    }

    @Override
    public Single<Long> addWardrobe(Wardrobe wardrobe) {
        return wardrobeDao.insert(wardrobe).subscribeOn(Schedulers.io());
    }

    /**
     * Saves the grid state by clearing existing cells for the wardrobeId and inserting the new ones.
     * This operation is done within a transaction implicitly by Room if the DAO methods are complex,
     * but for simple clear + insertAll, it's usually handled correctly.
     * Consider adding @Transaction annotation if combining more operations.
     */
    @Override
    public Completable saveGridState(int wardrobeId, List<Cell> cells) {
        // Ensure all cells have the correct wardrobeId before saving
        for (Cell cell : cells) {
            cell.wardrobeId = wardrobeId;
        }
        // Clear existing cells for this wardrobe first, then insert the new state
        // Using andThen ensures clearGrid completes before insertAll starts
        return cellDao.clearGrid(wardrobeId)
                .subscribeOn(Schedulers.io())
                .andThen(cellDao.insertAll(cells).subscribeOn(Schedulers.io()));
    }

    @Override
    public Single<List<Cell>> loadGridState(int wardrobeId) {
        // Ensure read operation runs on a background thread
        // TODO: Verify CellDao has getCellsByWardrobeId method after Cell entity/DAO update
        return cellDao.getCellsByWardrobeId(wardrobeId)
                .subscribeOn(Schedulers.io());
    }

    @Override
    public Single<Cell> getCell(int cellId) {
        return cellDao.getCellById(cellId).subscribeOn(Schedulers.io());
    }

    @Override
    public Completable updateCell(Cell cell) {
        return cellDao.update(cell).subscribeOn(Schedulers.io());
    }

    @Override
    public Completable clearGrid(int wardrobeId) {
        return cellDao.clearGrid(wardrobeId).subscribeOn(Schedulers.io());
    }
} 