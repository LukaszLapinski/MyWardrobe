package com.mywardrobe.util;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class FileUtil {

    private static final String TAG = "FileUtil";

    /**
     * Copies the content from a source Uri (e.g., from gallery or camera temp file)
     * to a new file in the app's internal files directory.
     *
     * @param context Context to access ContentResolver and files directory.
     * @param sourceUri The Uri of the source image.
     * @param targetFilename The desired filename for the internal copy (e.g., "image.jpg").
     * @return The Uri of the newly created internal file, or null if copying failed.
     */
    public static Uri copyImageToInternalStorage(Context context, Uri sourceUri, String targetFilename) {
        if (sourceUri == null || targetFilename == null) {
            Log.w(TAG, "Source URI or target filename is null");
            return null;
        }

        ContentResolver resolver = context.getContentResolver();
        File internalFile = new File(context.getFilesDir(), targetFilename);

        try (InputStream inputStream = resolver.openInputStream(sourceUri);
             OutputStream outputStream = new FileOutputStream(internalFile)) {

            if (inputStream == null) {
                Log.e(TAG, "Could not open input stream for source URI: " + sourceUri);
                return null;
            }

            byte[] buffer = new byte[4096]; // 4KB buffer
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();

            Log.i(TAG, "Successfully copied image to internal storage: " + internalFile.getAbsolutePath());
            return Uri.fromFile(internalFile); // Return Uri of the internal file

        } catch (IOException | SecurityException e) {
            Log.e(TAG, "Error copying image to internal storage", e);
            // Attempt to delete partially created file on error
            if (internalFile.exists()) {
                internalFile.delete();
            }
            return null;
        }
    }

    // Add other file utility methods if needed
} 