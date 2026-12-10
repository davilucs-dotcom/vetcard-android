package com.example.vetcard;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.ui.CadastroVacinaActivity;
import com.example.vetcard.ui.CarteiraDigitalActivity;
import com.example.vetcard.util.DateSemaforoUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView tvCountEmDia;
    private TextView tvCountProximo;
    private TextView tvCountAtrasada;
    private TextView tvDestaqueTitulo;
    private TextView tvDestaqueSubtitulo;

    private VacinaDao vacinaDao;
    private ExecutorService executor;
    private Handler mainHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        vacinaDao = new VacinaDao(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        tvCountEmDia = findViewById(R.id.tvCountEmDia);
        tvCountProximo = findViewById(R.id.tvCountProximo);
        tvCountAtrasada = findViewById(R.id.tvCountAtrasada);
        tvDestaqueTitulo = findViewById(R.id.tvDestaqueTitulo);
        tvDestaqueSubtitulo = findViewById(R.id.tvDestaqueSubtitulo);

        MaterialCardView cardEmDia = findViewById(R.id.cardEmDia);
        MaterialCardView cardProximo = findViewById(R.id.cardProximo);
        MaterialCardView cardAtrasada = findViewById(R.id.cardAtrasada);
        MaterialButton btnNovaVacina = findViewById(R.id.btnNovaVacina);
        MaterialButton btnAbrirCarteira = findViewById(R.id.btnAbrirCarteira);

        cardEmDia.setOnClickListener(v -> abrirCarteiraComFiltro(DateSemaforoUtils.STATUS_EM_DIA));
        cardProximo.setOnClickListener(v -> abrirCarteiraComFiltro(DateSemaforoUtils.STATUS_PROXIMO));
        cardAtrasada.setOnClickListener(v -> abrirCarteiraComFiltro(DateSemaforoUtils.STATUS_ATRASADA));

        btnNovaVacina.setOnClickListener(v ->
                startActivity(new Intent(this, CadastroVacinaActivity.class)));

        btnAbrirCarteira.setOnClickListener(v ->
                abrirCarteiraComFiltro(DateSemaforoUtils.STATUS_TODOS));
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarPainel();
    }

    private void abrirCarteiraComFiltro(int statusFiltro) {
        Intent intent = new Intent(this, CarteiraDigitalActivity.class);
        intent.putExtra(CarteiraDigitalActivity.EXTRA_FILTRO_STATUS, statusFiltro);
        startActivity(intent);
    }

    private void atualizarPainel() {
        executor.execute(() -> {
            int[] contadores = vacinaDao.contarPorStatus();
            VacinaResumo proximo = vacinaDao.buscarProximoReforco();

            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                tvCountEmDia.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_EM_DIA]));
                tvCountProximo.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_PROXIMO]));
                tvCountAtrasada.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_ATRASADA]));

                if (proximo == null) {
                    tvDestaqueTitulo.setText(R.string.proximo_reforco_vazio);
                    tvDestaqueSubtitulo.setVisibility(View.GONE);
                } else {
                    int status = DateSemaforoUtils.classificarSemaforo(proximo.getDataReforcoIso());
                    tvDestaqueTitulo.setText(proximo.getNomePet() + " — " + proximo.getNomeVacina());
                    tvDestaqueSubtitulo.setVisibility(View.VISIBLE);
                    tvDestaqueSubtitulo.setText(
                            "Reforço: " + DateSemaforoUtils.isoParaBr(proximo.getDataReforcoIso())
                                    + " (" + DateSemaforoUtils.rotuloStatus(status) + ")"
                    );
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}