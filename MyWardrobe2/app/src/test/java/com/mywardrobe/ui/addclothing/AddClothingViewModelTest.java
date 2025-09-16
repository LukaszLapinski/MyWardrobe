package com.mywardrobe.ui.addclothing;

import android.net.Uri;
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.mywardrobe.data.model.ClothingItem;
import com.mywardrobe.data.repository.ClothingRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.plugins.RxJavaPlugins;
import io.reactivex.rxjava3.schedulers.Schedulers;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

public class AddClothingViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private ClothingRepository mockClothingRepository;

    @Mock
    private Observer<AddClothingViewModel.AddClothingEvent> mockEventObserver;

    @Captor
    private ArgumentCaptor<ClothingItem> clothingItemCaptor;

    @Captor
    private ArgumentCaptor<AddClothingViewModel.AddClothingEvent> eventCaptor;

    private AddClothingViewModel viewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        // Set RxJava Schedulers for testing
        RxJavaPlugins.setIoSchedulerHandler(scheduler -> Schedulers.trampoline());
        RxAndroidPlugins.setMainThreadSchedulerHandler(scheduler -> Schedulers.trampoline());

        viewModel = new AddClothingViewModel(mockClothingRepository);
        viewModel.event.observeForever(mockEventObserver);
    }

    @After
    public void tearDown() {
        RxJavaPlugins.reset();
        RxAndroidPlugins.reset();
    }

    @Test
    public void saveClothing_emptyName_postsErrorEvent() {
        Uri mockUri = mock(Uri.class);
        viewModel.saveClothing("", mockUri);

        verify(mockEventObserver).onChanged(eventCaptor.capture());
        assertTrue(eventCaptor.getValue() instanceof AddClothingViewModel.AddClothingEvent.Error);
        assertEquals("Clothing name cannot be empty.", ((AddClothingViewModel.AddClothingEvent.Error)eventCaptor.getValue()).errorMessage);
        verify(mockClothingRepository, never()).addClothingItem(any());
    }

    @Test
    public void saveClothing_nullUri_postsErrorEvent() {
        viewModel.saveClothing("Shirt", null);

        verify(mockEventObserver).onChanged(eventCaptor.capture());
        assertTrue(eventCaptor.getValue() instanceof AddClothingViewModel.AddClothingEvent.Error);
        assertEquals("No processed image available to save.", ((AddClothingViewModel.AddClothingEvent.Error)eventCaptor.getValue()).errorMessage);
        verify(mockClothingRepository, never()).addClothingItem(any());
    }

    @Test
    public void saveClothing_validInput_callsRepositoryAndPostsSuccess() {
        String name = " Jeans ";
        String uriString = "content://processed/image.png";
        Uri mockUri = Uri.parse(uriString);

        // Mock repository success
        when(mockClothingRepository.addClothingItem(clothingItemCaptor.capture()))
            .thenReturn(Completable.complete());

        viewModel.saveClothing(name, mockUri);

        // Verify repository call
        verify(mockClothingRepository).addClothingItem(any(ClothingItem.class));
        ClothingItem capturedItem = clothingItemCaptor.getValue();
        assertEquals(name.trim(), capturedItem.name);
        assertEquals(uriString, capturedItem.imageUri);
        assertNull(capturedItem.assignedCellId);

        // Verify success event
        verify(mockEventObserver).onChanged(eventCaptor.capture());
        assertTrue(eventCaptor.getValue() instanceof AddClothingViewModel.AddClothingEvent.SaveSuccess);
        assertEquals("Item saved successfully!", ((AddClothingViewModel.AddClothingEvent.SaveSuccess)eventCaptor.getValue()).message);
    }

    @Test
    public void saveClothing_repositoryError_postsErrorEvent() {
         String name = "Jacket";
        Uri mockUri = mock(Uri.class);
        String errorMsg = "Database write failed";
        Throwable expectedError = new RuntimeException(errorMsg);

        // Mock repository failure
        when(mockClothingRepository.addClothingItem(any(ClothingItem.class)))
            .thenReturn(Completable.error(expectedError));

        viewModel.saveClothing(name, mockUri);

        // Verify repository call
        verify(mockClothingRepository).addClothingItem(any(ClothingItem.class));

        // Verify error event
        verify(mockEventObserver).onChanged(eventCaptor.capture());
        assertTrue(eventCaptor.getValue() instanceof AddClothingViewModel.AddClothingEvent.Error);
        assertTrue(((AddClothingViewModel.AddClothingEvent.Error)eventCaptor.getValue()).errorMessage.contains(errorMsg));
    }
} 