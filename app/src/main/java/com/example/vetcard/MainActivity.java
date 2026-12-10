package com.example.vetcard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.example.vetcard.ui.CarteiraDigitalActivity;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.ui.CadastroVacinaActivity;
import com.example.vetcard.util.BackupJsonUtils;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.ReforcoNotificationHelper;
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

    private PetDao petDao;
    private VacinaDao vacinaDao;
    private ExecutorService executor;
    private Handler mainHandler;

    private ActivityResultLauncher<String> exportarBackupLauncher;
    private ActivityResultLauncher<String[]> importarBackupLauncher;
    private ActivityResultLauncher<String> permissaoNotificacaoLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ReforcoNotificationHelper.criarCanal(this);
        ReforcoNotificationHelper.agendarVerificacaoDiaria(this);

        petDao = new PetDao(this);
        vacinaDao = new VacinaDao(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        permissaoNotificacaoLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                concedida -> {
                    if (concedida) {
                        ReforcoNotificationHelper.agendarVerificacaoDiaria(this);
                    }
                }
        );

        exportarBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                this::executarExportacaoBackup
        );

        importarBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::executarImportacaoBackup
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permissaoNotificacaoLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        tvCountEmDia = findViewById(R.id.tvCountEmDia);
        tvCountProximo = findViewById(R.id.tvCountProximo);
        tvCountAtrasada = findViewById(R.id.tvCountAtrasada);
        tvDestaqueTitulo = findViewById(R.id.tvDestaqueTitulo);
        tvDestaqueSubtitulo = findViewById(R.id.tvDestaqueSubtitulo);

        ImageButton btnMenuBackup = findViewById(R.id.btnMenuBackup);
        btnMenuBackup.setOnClickListener(this::abrirMenuBackup);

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

    private void abrirMenuBackup(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "Exportar backup (.json)");
        popup.getMenu().add(0, 2, 1, "Restaurar backup (.json)");
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                String nomeArquivo = "vetcard_backup_" + DateSemaforoUtils.hojeIso() + ".json";
                exportarBackupLauncher.launch(nomeArquivo);
                return true;
            } else if (item.getItemId() == 2) {
                importarBackupLauncher.launch(new String[]{"application/json", "text/plain", "*/*"});
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void executarExportacaoBackup(Uri uri) {
        if (uri == null) return;
        executor.execute(() -> {
            try {
                int total = BackupJsonUtils.exportarParaUri(this, uri, petDao, vacinaDao);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(this, "Backup salvo com " + total + " registro(s).", Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(this, "Erro ao exportar backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void executarImportacaoBackup(Uri uri) {
        if (uri == null) return;
        executor.execute(() -> {
            try {
                int[] resultado = BackupJsonUtils.importarDeUri(this, uri, petDao, vacinaDao);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(
                            this,
                            "Backup restaurado: " + resultado[0] + " dose(s) importada(s), "
                                    + resultado[1] + " ignorada(s)/já existente(s).",
                            Toast.LENGTH_LONG
                    ).show();
                    atualizarPainel();
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(this, "Erro ao restaurar backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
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
            executor.shutdown();
        }
    }
}