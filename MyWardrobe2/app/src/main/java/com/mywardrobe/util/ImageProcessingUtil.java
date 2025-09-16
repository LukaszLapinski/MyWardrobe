package com.mywardrobe.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import androidx.exifinterface.media.ExifInterface;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class ImageProcessingUtil {

    private static final String TAG = "ImageProcessingUtil";
    private static final String FILENAME_FORMAT = "yyyy-MM-dd-HH-mm-ss-SSS";
    private static final float MASK_CONFIDENCE_THRESHOLD = 0.5f; // Adjust as needed

    // Callback interface for result
    public interface ProcessingCallback {
        void onSuccess(Uri processedImageUri);
        void onError(Exception e);
    }

    public static void removeBackground(Context context, Uri sourceImageUri, Segmenter segmenter, ProcessingCallback callback) {
        Log.d(TAG, "Starting background removal for: " + sourceImageUri);
        InputImage inputImage;
        try {
            inputImage = InputImage.fromFilePath(context, sourceImageUri);
        } catch (IOException e) {
            Log.e(TAG, "Failed to create InputImage from URI: " + sourceImageUri, e);
            callback.onError(e);
            return;
        }

        Task<SegmentationMask> result = segmenter.process(inputImage)
            .addOnSuccessListener(mask -> {
                Log.d(TAG, "Segmentation successful.");
                processMask(context, sourceImageUri, mask, callback);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Segmentation failed.", e);
                callback.onError(e);
            });
    }

    private static void processMask(Context context, Uri sourceImageUri, SegmentationMask mask, ProcessingCallback callback) {
        ByteBuffer maskBuffer = mask.getBuffer();
        int maskWidth = mask.getWidth();
        int maskHeight = mask.getHeight();
        Log.d(TAG, "Mask dimensions: " + maskWidth + "x" + maskHeight);

        // Load original bitmap, handling potential rotation
        Bitmap originalBitmap = loadAndRotateBitmap(context, sourceImageUri);
        if (originalBitmap == null) {
            callback.onError(new IOException("Failed to load original bitmap: " + sourceImageUri));
            return;
        }
        Log.d(TAG, "Original bitmap dimensions: " + originalBitmap.getWidth() + "x" + originalBitmap.getHeight());

        // Check if mask dimensions match bitmap dimensions
        if (maskWidth != originalBitmap.getWidth() || maskHeight != originalBitmap.getHeight()) {
             Log.w(TAG, "Mask dimensions do not match bitmap dimensions. Attempting resize/scaling if needed, or skipping.");
            // Basic check: if aspect ratios differ significantly, error out
            float maskAspect = (float)maskWidth / maskHeight;
            float bitmapAspect = (float)originalBitmap.getWidth() / originalBitmap.getHeight();
            if (Math.abs(maskAspect - bitmapAspect) > 0.1) {
                callback.onError(new IOException("Mask aspect ratio significantly differs from bitmap aspect ratio."));
                return;
            }
            // For simplicity, we assume they match here. Production code might need bitmap scaling.
        }

        // Create a new bitmap with transparency
        Bitmap processedBitmap = Bitmap.createBitmap(originalBitmap.getWidth(), originalBitmap.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(processedBitmap);
        canvas.drawColor(Color.TRANSPARENT); // Start with a transparent background

        // Iterate through mask and apply to bitmap
        maskBuffer.rewind(); // Ensure buffer position is at the beginning
        for (int y = 0; y < maskHeight; y++) {
            for (int x = 0; x < maskWidth; x++) {
                // The mask buffer contains float values from 0.0 to 1.0
                float confidence = maskBuffer.getFloat();
                if (confidence >= MASK_CONFIDENCE_THRESHOLD) {
                    // Copy pixel from original bitmap
                    processedBitmap.setPixel(x, y, originalBitmap.getPixel(x, y));
                } // Else: pixel remains transparent
            }
        }

        // Save the processed bitmap
        saveBitmap(context, processedBitmap, callback);

        // Recycle original bitmap if no longer needed
        originalBitmap.recycle();
    }

    private static Bitmap loadAndRotateBitmap(Context context, Uri photoUri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(photoUri)) {
            if (inputStream == null) return null;

            // First decode bounds to get dimensions
            BitmapFactory.Options options = new BitmapFactory.Options();
            // options.inJustDecodeBounds = true;
            // BitmapFactory.decodeStream(inputStream, null, options);
            // inputStream.close(); // Close and reopen to decode actual bitmap

            // // Calculate sample size if needed for large images
            // // options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);
            // options.inJustDecodeBounds = false;

            // Reopen stream to decode bitmap
            // try (InputStream inputStream2 = context.getContentResolver().openInputStream(photoUri)) { 
            // Need to use a fresh input stream for Exif and decoding
            try (InputStream exifInputStream = context.getContentResolver().openInputStream(photoUri)){

                Bitmap bitmap = BitmapFactory.decodeStream(inputStream); // Use original stream here
                if (bitmap == null) return null;

                // Read EXIF data for rotation
                ExifInterface exif = null;
                if (exifInputStream != null) {
                     exif = new ExifInterface(exifInputStream);
                }
                
                int rotation = 0;
                if (exif != null) {
                     int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                    switch (orientation) {
                        case ExifInterface.ORIENTATION_ROTATE_90: rotation = 90; break;
                        case ExifInterface.ORIENTATION_ROTATE_180: rotation = 180; break;
                        case ExifInterface.ORIENTATION_ROTATE_270: rotation = 270; break;
                    }
                }
                Log.d(TAG, "Bitmap rotation needed: " + rotation);

                if (rotation != 0) {
                    Matrix matrix = new Matrix();
                    matrix.postRotate(rotation);
                    Bitmap rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                    bitmap.recycle(); // Recycle the original non-rotated bitmap
                    return rotatedBitmap;
                } else {
                    return bitmap; // No rotation needed
                }
            }
        } catch (IOException e) {
            Log.e(TAG, "Error loading or rotating bitmap from URI: " + photoUri, e);
            return null;
        }
    }

    private static void saveBitmap(Context context, Bitmap bitmap, ProcessingCallback callback) {
        File outputDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (outputDir == null) {
             callback.onError(new IOException("External pictures directory not available."));
             return;
        }
         File processedFile = new File(
                outputDir,
                "PROC_" + new SimpleDateFormat(FILENAME_FORMAT, Locale.US).format(System.currentTimeMillis()) + ".png" // Save as PNG for transparency
        );
        Log.d(TAG, "Saving processed bitmap to: " + processedFile.getAbsolutePath());

        try (FileOutputStream out = new FileOutputStream(processedFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            // Get content URI using FileProvider
            Uri processedUri = androidx.core.content.FileProvider.getUriForFile(context, context.getPackageName() + ".provider", processedFile);
            Log.d(TAG, "Processed bitmap saved successfully. URI: " + processedUri);
            callback.onSuccess(processedUri);
        } catch (IOException e) {
            Log.e(TAG, "Error saving processed bitmap.", e);
            callback.onError(e);
        }
    }

    // Private constructor to prevent instantiation
    private ImageProcessingUtil() {}
} 