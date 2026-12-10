package com.example.vetcard.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.vetcard.R;
import com.example.vetcard.model.VacinaResumo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class PetFotoUtils {

    private static final int TAMANHO_FINAL = 256;
    private static final int MAX_DIMENSAO_RECORTE = 1280;
    private static final int CACHE_BYTES = 4 * 1024 * 1024;
    private static final LruCache<String, Bitmap> FOTO_CACHE = new LruCache<String, Bitmap>(CACHE_BYTES) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private PetFotoUtils() {
    }

    public static Bitmap decodificarBitmapParaRecorte(Context context, Uri uri) {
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
            while (maxDim / sampleSize > MAX_DIMENSAO_RECORTE) {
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
                Bitmap rotacionado = rotacionarBitmap(decoded, rotacao);
                if (rotacionado != decoded) {
                    decoded.recycle();
                }
                decoded = rotacionado;
            }
            return decoded;
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap rotacionarBitmap90Graus(Bitmap source) {
        if (source == null || source.isRecycled()) {
            return null;
        }
        return rotacionarBitmap(source, 90);
    }

    public static String salvarBitmapRecortado(Context context, Bitmap bitmapRecortado) {
        if (context == null || bitmapRecortado == null || bitmapRecortado.isRecycled()) {
            return null;
        }
        Bitmap escalado = null;
        try {
            Bitmap paraGravar = bitmapRecortado;
            if (bitmapRecortado.getWidth() != TAMANHO_FINAL || bitmapRecortado.getHeight() != TAMANHO_FINAL) {
                escalado = Bitmap.createScaledBitmap(bitmapRecortado, TAMANHO_FINAL, TAMANHO_FINAL, true);
                paraGravar = escalado;
            }
            return gravarJpegEmPets(context, paraGravar);
        } catch (Exception e) {
            return null;
        } finally {
            if (escalado != null && escalado != bitmapRecortado && !escalado.isRecycled()) {
                escalado.recycle();
            }
        }
    }

    public static String salvarFotoRecortada(Context context, Uri uri) {
        Bitmap decoded = decodificarBitmapParaRecorte(context, uri);
        if (decoded == null) return null;

        try {
            int lado = Math.min(decoded.getWidth(), decoded.getHeight());
            int x = (decoded.getWidth() - lado) / 2;
            int y = (decoded.getHeight() - lado) / 2;
            Bitmap quadrado = Bitmap.createBitmap(decoded, x, y, lado, lado);
            if (quadrado != decoded) {
                decoded.recycle();
            }

            String caminho = salvarBitmapRecortado(context, quadrado);
            quadrado.recycle();
            return caminho;
        } catch (Exception e) {
            if (!decoded.isRecycled()) {
                decoded.recycle();
            }
            return null;
        }
    }

    public static String rotacionarFoto90Graus(Context context, String fotoPath) {
        if (context == null || fotoPath == null || fotoPath.trim().isEmpty()) {
            return null;
        }
        File origem = new File(fotoPath);
        if (!origem.exists()) {
            return null;
        }
        Bitmap original = BitmapFactory.decodeFile(origem.getAbsolutePath());
        if (original == null) {
            return null;
        }
        Bitmap rotacionado = null;
        try {
            rotacionado = rotacionarBitmap(original, 90);
            return gravarJpegEmPets(context, rotacionado);
        } catch (Exception e) {
            return null;
        } finally {
            if (rotacionado != null && rotacionado != original) {
                rotacionado.recycle();
            }
            original.recycle();
        }
    }

    public static void excluirFotoSeExistir(Context context, String fotoPath) {
        if (context == null || fotoPath == null || fotoPath.trim().isEmpty()) {
            return;
        }
        FOTO_CACHE.remove(fotoPath);
        try {
            File pastaPets = new File(context.getFilesDir(), "pets").getCanonicalFile();
            File arquivo = new File(fotoPath).getCanonicalFile();
            String prefixo = pastaPets.getPath() + File.separator;
            if (arquivo.getPath().startsWith(prefixo) && arquivo.exists()) {
                //noinspection ResultOfMethodCallIgnored
                arquivo.delete();
            }
        } catch (IOException ignored) {
        }
    }

    public static void precarregarNoCache(List<VacinaResumo> itens) {
        if (itens == null || itens.isEmpty()) {
            return;
        }
        for (VacinaResumo item : itens) {
            String fotoPath = item.getFotoPath();
            if (fotoPath == null || fotoPath.trim().isEmpty()) {
                continue;
            }
            Bitmap cached = FOTO_CACHE.get(fotoPath);
            if (cached != null && !cached.isRecycled()) {
                continue;
            }
            File arquivo = new File(fotoPath);
            if (arquivo.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(arquivo.getAbsolutePath());
                if (bmp != null) {
                    FOTO_CACHE.put(fotoPath, bmp);
                }
            }
        }
    }

    private static Bitmap rotacionarBitmap(Bitmap source, int graus) {
        Matrix matrix = new Matrix();
        matrix.postRotate(graus);
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    private static String gravarJpegEmPets(Context context, Bitmap bitmap) throws IOException {
        File pasta = new File(context.getFilesDir(), "pets");
        if (!pasta.exists() && !pasta.mkdirs()) {
            return null;
        }
        File destino = new File(pasta, "pet_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(destino)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
        }
        return destino.getAbsolutePath();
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
            Bitmap cached = FOTO_CACHE.get(fotoPath);
            if (cached != null && !cached.isRecycled()) {
                imageView.setImageBitmap(cached);
                return;
            }
            File arquivo = new File(fotoPath);
            if (arquivo.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(arquivo.getAbsolutePath());
                if (bmp != null) {
                    FOTO_CACHE.put(fotoPath, bmp);
                    imageView.setImageBitmap(bmp);
                    return;
                }
            }
        }
        imageView.setImageResource(R.drawable.ic_pet_placeholder);
    }
}