package com.example.vetcard.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class FotoCropView extends View {

    private final Matrix drawMatrix = new Matrix();
    private final float[] matrixValues = new float[9];
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path overlayPath = new Path();
    private final RectF cropRect = new RectF();

    private Bitmap bitmap;
    private ScaleGestureDetector scaleDetector;

    private float minScale = 1f;
    private float maxScale = 5f;
    private float lastTouchX;
    private float lastTouchY;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private boolean matrizInicializada = false;

    public FotoCropView(Context context) {
        super(context);
        inicializar(context);
    }

    public FotoCropView(Context context, AttributeSet attrs) {
        super(context, attrs);
        inicializar(context);
    }

    public FotoCropView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        inicializar(context);
    }

    private void inicializar(Context context) {
        overlayPaint.setColor(0x99000000);
        overlayPaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f * context.getResources().getDisplayMetrics().density);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (bitmap == null) return false;
                float scaleAtual = obterScaleAtual();
                float fator = detector.getScaleFactor();
                float novoScale = scaleAtual * fator;

                if (novoScale < minScale) {
                    fator = minScale / scaleAtual;
                } else if (novoScale > maxScale) {
                    fator = maxScale / scaleAtual;
                }

                drawMatrix.postScale(fator, fator, detector.getFocusX(), detector.getFocusY());
                limitarBordas();
                invalidate();
                return true;
            }
        });
    }

    public void setBitmap(Bitmap novoBitmap) {
        this.bitmap = novoBitmap;
        this.matrizInicializada = false;
        ajustarMatrizInicial();
        invalidate();
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public void girar90Graus(Bitmap bitmapRotacionado) {
        if (bitmapRotacionado == null) return;
        Bitmap antigo = this.bitmap;
        this.bitmap = bitmapRotacionado;
        this.matrizInicializada = false;
        ajustarMatrizInicial();
        invalidate();
        if (antigo != null && antigo != bitmapRotacionado && !antigo.isRecycled()) {
            antigo.recycle();
        }
    }

    public void liberarBitmap() {
        if (bitmap != null && !bitmap.isRecycled()) {
            bitmap.recycle();
        }
        bitmap = null;
    }

    public Bitmap gerarBitmapRecortado(int tamanhoFinalPx) {
        if (bitmap == null || bitmap.isRecycled() || cropRect.width() <= 0f) {
            return null;
        }
        Bitmap saida = Bitmap.createBitmap(tamanhoFinalPx, tamanhoFinalPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(saida);
        canvas.drawColor(Color.WHITE);

        float fatorSaida = tamanhoFinalPx / cropRect.width();
        Matrix exportMatrix = new Matrix(drawMatrix);
        exportMatrix.postTranslate(-cropRect.left, -cropRect.top);
        exportMatrix.postScale(fatorSaida, fatorSaida);

        canvas.drawBitmap(bitmap, exportMatrix, bitmapPaint);
        return saida;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        atualizarAreaDeCorte(w, h);
        matrizInicializada = false;
        ajustarMatrizInicial();
    }

    private void atualizarAreaDeCorte(int w, int h) {
        if (w <= 0 || h <= 0) return;
        float margem = 16f * getResources().getDisplayMetrics().density;
        float diametro = Math.max(1f, Math.min(w, h) - (margem * 2f));
        float cx = w / 2f;
        float cy = h / 2f;
        float raio = diametro / 2f;
        cropRect.set(cx - raio, cy - raio, cx + raio, cy + raio);

        overlayPath.reset();
        overlayPath.setFillType(Path.FillType.EVEN_ODD);
        overlayPath.addRect(0f, 0f, w, h, Path.Direction.CW);
        overlayPath.addCircle(cx, cy, raio, Path.Direction.CW);
    }

    private void ajustarMatrizInicial() {
        if (bitmap == null || bitmap.isRecycled() || cropRect.width() <= 0f || matrizInicializada) {
            return;
        }
        float bw = bitmap.getWidth();
        float bh = bitmap.getHeight();
        float cw = cropRect.width();
        float ch = cropRect.height();

        minScale = Math.max(cw / bw, ch / bh);
        maxScale = minScale * 5f;

        float dx = cropRect.centerX() - (bw * minScale) / 2f;
        float dy = cropRect.centerY() - (bh * minScale) / 2f;

        drawMatrix.reset();
        drawMatrix.postScale(minScale, minScale);
        drawMatrix.postTranslate(dx, dy);
        matrizInicializada = true;
    }

    private float obterScaleAtual() {
        drawMatrix.getValues(matrixValues);
        float scaleX = matrixValues[Matrix.MSCALE_X];
        float skewY = matrixValues[Matrix.MSKEW_Y];
        return (float) Math.hypot(scaleX, skewY);
    }

    private void limitarBordas() {
        if (bitmap == null || cropRect.width() <= 0f) return;
        RectF limites = new RectF(0f, 0f, bitmap.getWidth(), bitmap.getHeight());
        drawMatrix.mapRect(limites);

        float dx = 0f;
        float dy = 0f;

        if (limites.width() >= cropRect.width()) {
            if (limites.left > cropRect.left) {
                dx = cropRect.left - limites.left;
            } else if (limites.right < cropRect.right) {
                dx = cropRect.right - limites.right;
            }
        } else {
            dx = cropRect.centerX() - limites.centerX();
        }

        if (limites.height() >= cropRect.height()) {
            if (limites.top > cropRect.top) {
                dy = cropRect.top - limites.top;
            } else if (limites.bottom < cropRect.bottom) {
                dy = cropRect.bottom - limites.bottom;
            }
        } else {
            dy = cropRect.centerY() - limites.centerY();
        }

        drawMatrix.postTranslate(dx, dy);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF1B1F1E);
        if (bitmap != null && !bitmap.isRecycled()) {
            canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint);
        }
        if (cropRect.width() > 0f) {
            canvas.drawPath(overlayPath, overlayPaint);
            canvas.drawCircle(cropRect.centerX(), cropRect.centerY(), cropRect.width() / 2f, borderPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }

        scaleDetector.onTouchEvent(event);

        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = event.getPointerId(0);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                break;

            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress()) {
                    int pointerIndex = event.findPointerIndex(activePointerId);
                    if (pointerIndex >= 0) {
                        float x = event.getX(pointerIndex);
                        float y = event.getY(pointerIndex);
                        drawMatrix.postTranslate(x - lastTouchX, y - lastTouchY);
                        limitarBordas();
                        invalidate();
                        lastTouchX = x;
                        lastTouchY = y;
                    }
                }
                break;

            case MotionEvent.ACTION_POINTER_UP:
                int pointerIndex = event.getActionIndex();
                int pointerId = event.getPointerId(pointerIndex);
                if (pointerId == activePointerId) {
                    int novoIndex = pointerIndex == 0 ? 1 : 0;
                    if (novoIndex < event.getPointerCount()) {
                        activePointerId = event.getPointerId(novoIndex);
                        lastTouchX = event.getX(novoIndex);
                        lastTouchY = event.getY(novoIndex);
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                break;
        }
        return true;
    }
}