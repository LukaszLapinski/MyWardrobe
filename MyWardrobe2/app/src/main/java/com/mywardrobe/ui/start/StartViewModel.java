package com.mywardrobe.ui.start;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mywardrobe.data.db.entity.Wardrobe;
import com.mywardrobe.data.repository.WardrobeRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class StartViewModel extends ViewModel {

    private final WardrobeRepository wardrobeRepository;
    private final MutableLiveData<List<Wardrobe>> _allWardrobes = new MutableLiveData<>();
    public final LiveData<List<Wardrobe>> allWardrobes = _allWardrobes;
    
    private final CompositeDisposable disposables = new CompositeDisposable();

    // For navigation events
    private final MutableLiveData<Integer> _navigateToWardrobe = new MutableLiveData<>();
    public LiveData<Integer> navigateToWardrobe = _navigateToWardrobe;

    private final MutableLiveData<Boolean> _navigateToAddWardrobe = new MutableLiveData<>();
    public LiveData<Boolean> navigateToAddWardrobe = _navigateToAddWardrobe;

    @Inject
    public StartViewModel(WardrobeRepository wardrobeRepository) {
        this.wardrobeRepository = wardrobeRepository;
        loadWardrobes();
    }
    
    private void loadWardrobes() {
        disposables.add(
            wardrobeRepository.getAllWardrobes()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    wardrobes -> _allWardrobes.setValue(wardrobes),
                    error -> { /* Handle error */ }
                )
        );
    }

    public void onWardrobeSelected(Wardrobe wardrobe) {
        if (wardrobe != null) {
            _navigateToWardrobe.setValue(wardrobe.id);
        }
    }

    public void onAddWardrobeClicked() {
        _navigateToAddWardrobe.setValue(true);
    }

    // Call this after navigation has happened to prevent re-triggering
    public void doneNavigatingToWardrobe() {
        _navigateToWardrobe.setValue(null);
    }

    public void doneNavigatingToAddWardrobe() {
        _navigateToAddWardrobe.setValue(null);
    }
    
    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }
} 