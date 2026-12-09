package com.example.vetcard.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.widget.ImageView;

import com.example.vetcard.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public final class PetFotoUtils {

    private static final int TAMANHO_FINAL = 256;

    private PetFotoUtils() {
    }

    public static String salvarFotoRecortada(Context context, Uri uri) {
        if (context == null || uri == null) return null;

        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            int sampleSize = 1;
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            Bitmap decoded;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is, null, opts);
            }
            if (decoded == null) return null;

            int rotacao = obterRotacaoExif(context, uri);
            if (rotacao != 0) {
                Matrix matrix = new Matrix();
                matrix.postRotate(rotacao);
                Bitmap rotacionado = Bitmap.createBitmap(
                        decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
                if (rotacionado != decoded) {
                    decoded.recycle();
                }
                decoded = rotacionado;
            }

            int lado = Math.min(decoded.getWidth(), decoded.getHeight());
            int x = (decoded.getWidth() - lado) / 2;
            int y = (decoded.getHeight() - lado) / 2;
            Bitmap quadrado = Bitmap.createBitmap(decoded, x, y, lado, lado);
            if (quadrado != decoded) {
                decoded.recycle();
            }

            Bitmap finalBmp = Bitmap.createScaledBitmap(quadrado, TAMANHO_FINAL, TAMANHO_FINAL, true);
            if (finalBmp != quadrado) {
                quadrado.recycle();
            }

            File pasta = new File(context.getFilesDir(), "pets");
            if (!pasta.exists() && !pasta.mkdirs()) {
                finalBmp.recycle();
                return null;
            }

            File destino = new File(pasta, "pet_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(destino)) {
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            finalBmp.recycle();
            return destino.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static int obterRotacaoExif(Context context, Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return 0;
            ExifInterface exif = new ExifInterface(is);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) return 270;
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static void carregarFoto(ImageView imageView, String fotoPath) {
        if (fotoPath != null && !fotoPath.trim().isEmpty()) {
            File arquivo = new File(fotoPath);
            if (arquivo.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(arquivo.getAbsolutePath());
                if (bmp != null) {
                    imageView.setImageBitmap(bmp);
                    return;
                }
            }
        }
        imageView.setImageResource(R.drawable.ic_pet_placeholder);
    }
}