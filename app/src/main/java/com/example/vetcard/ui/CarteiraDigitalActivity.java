package com.example.vetcard.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.vetcard.R;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PassaportePdfGenerator;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CarteiraDigitalActivity extends AppCompatActivity implements VacinaAdapter.OnVacinaActionListener {

    public static final String EXTRA_FILTRO_STATUS = "extra_filtro_status";

    private TextInputEditText etBusca;
    private ChipGroup chipGroupFiltro;
    private ListView lvVacinas;
    private TextView tvEstadoVazio;

    private VacinaDao vacinaDao;
    private VacinaAdapter adapter;
    private ExecutorService executor;
    private Handler mainHandler;
    private Runnable buscaRunnable;

    private int filtroAtual = DateSemaforoUtils.STATUS_TODOS;
    private String termoAtual = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carteira_digital);

        findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());

        vacinaDao = new VacinaDao(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        etBusca = findViewById(R.id.etBusca);
        chipGroupFiltro = findViewById(R.id.chipGroupFiltro);
        lvVacinas = findViewById(R.id.lvVacinas);
        tvEstadoVazio = findViewById(R.id.tvEstadoVazio);

        adapter = new VacinaAdapter(this, this);
        lvVacinas.setAdapter(adapter);

        filtroAtual = getIntent().getIntExtra(EXTRA_FILTRO_STATUS, DateSemaforoUtils.STATUS_TODOS);
        marcarChipInicial(filtroAtual);
        configurarFiltros();
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarLista();
    }

    private void marcarChipInicial(int status) {
        if (status == DateSemaforoUtils.STATUS_ATRASADA) {
            chipGroupFiltro.check(R.id.chipAtrasadas);
        } else if (status == DateSemaforoUtils.STATUS_PROXIMO) {
            chipGroupFiltro.check(R.id.chipProximas);
        } else if (status == DateSemaforoUtils.STATUS_EM_DIA) {
            chipGroupFiltro.check(R.id.chipEmDia);
        } else {
            chipGroupFiltro.check(R.id.chipTodas);
        }
    }

    private void configurarFiltros() {
        chipGroupFiltro.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipAtrasadas) {
                filtroAtual = DateSemaforoUtils.STATUS_ATRASADA;
            } else if (id == R.id.chipProximas) {
                filtroAtual = DateSemaforoUtils.STATUS_PROXIMO;
            } else if (id == R.id.chipEmDia) {
                filtroAtual = DateSemaforoUtils.STATUS_EM_DIA;
            } else {
                filtroAtual = DateSemaforoUtils.STATUS_TODOS;
            }
            carregarLista();
        });

        etBusca.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (buscaRunnable != null) {
                    mainHandler.removeCallbacks(buscaRunnable);
                }
                termoAtual = s != null ? s.toString() : "";
                buscaRunnable = CarteiraDigitalActivity.this::carregarLista;
                mainHandler.postDelayed(buscaRunnable, 250);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void carregarLista() {
        final String termo = termoAtual;
        final int filtro = filtroAtual;

        executor.execute(() -> {
            List<VacinaResumo> lista = vacinaDao.listarResumo(termo, filtro);
            Map<Long, Boolean> aptidaoPorPet = vacinaDao.listarAptidaoCrechePorPet();
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.atualizarLista(lista, aptidaoPorPet);
                boolean vazia = lista.isEmpty();
                lvVacinas.setVisibility(vazia ? View.GONE : View.VISIBLE);
                tvEstadoVazio.setVisibility(vazia ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onRenovarHoje(VacinaResumo item) {
        String hojeIso = DateSemaforoUtils.hojeIso();
        String reforcoIso = DateSemaforoUtils.adicionarUmAnoIso(hojeIso);

        new AlertDialog.Builder(this)
                .setTitle("Renovar dose hoje")
                .setMessage("Registrar nova dose de \"" + item.getNomeVacina() + "\" para "
                        + item.getNomePet() + " hoje (" + DateSemaforoUtils.isoParaBr(hojeIso)
                        + ") com próximo reforço em " + DateSemaforoUtils.isoParaBr(reforcoIso) + "?")
                .setPositiveButton("Renovar", (dialog, which) -> executor.execute(() -> {
                    Vacina novaDose = new Vacina();
                    novaDose.setPetId(item.getPetId());
                    novaDose.setNomeVacina(item.getNomeVacina());
                    novaDose.setDataAplicacaoIso(hojeIso);
                    novaDose.setDataReforcoIso(reforcoIso);
                    novaDose.setLoteClinica(item.getLoteClinica());
                    vacinaDao.inserir(novaDose);

                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(this, "Dose renovada! Histórico preservado.", Toast.LENGTH_SHORT).show();
                        carregarLista();
                    });
                }))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public void onEditar(VacinaResumo item) {
        Intent intent = new Intent(this, CadastroVacinaActivity.class);
        intent.putExtra(CadastroVacinaActivity.EXTRA_VACINA_ID, item.getVacinaId());
        startActivity(intent);
    }

    @Override
    public void onPassaporte(VacinaResumo item) {
        executor.execute(() -> {
            List<VacinaResumo> dosesPet = vacinaDao.listarPorPet(item.getPetId());
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (dosesPet.isEmpty()) {
                    Toast.makeText(this, "Nenhuma dose encontrada para este pet.", Toast.LENGTH_SHORT).show();
                    return;
                }
                new AlertDialog.Builder(this)
                        .setTitle("Modo Passaporte: " + item.getNomePet())
                        .setMessage("Escolha como deseja compartilhar o histórico completo de vacinação:")
                        .setPositiveButton("Enviar PDF", (d, w) -> compartilharPdf(dosesPet))
                        .setNegativeButton("Enviar Texto", (d, w) -> compartilharTexto(dosesPet))
                        .setNeutralButton("Cancelar", null)
                        .show();
            });
        });
    }

    private void compartilharTexto(List<VacinaResumo> dosesPet) {
        String texto = DateSemaforoUtils.gerarTextoPassaporte(dosesPet);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "Passaporte VetCard - " + dosesPet.get(0).getNomePet());
        intent.putExtra(Intent.EXTRA_TEXT, texto);
        startActivity(Intent.createChooser(intent, "Compartilhar Passaporte"));
    }

    private void compartilharPdf(List<VacinaResumo> dosesPet) {
        executor.execute(() -> {
            try {
                File pdf = PassaportePdfGenerator.gerarPdfPassaporte(this, dosesPet);
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pdf);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("application/pdf");
                    intent.putExtra(Intent.EXTRA_STREAM, uri);
                    intent.putExtra(Intent.EXTRA_SUBJECT, "Passaporte VetCard - " + dosesPet.get(0).getNomePet());
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(intent, "Compartilhar Passaporte em PDF"));
                });
            } catch (IOException e) {
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(
                            this, "Erro ao gerar PDF: " + e.getMessage(), Toast.LENGTH_SHORT
                    ).show();
                });
            }
        });
    }

    @Override
    public void onExcluir(VacinaResumo item) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir registro")
                .setMessage("Deseja remover a vacina \"" + item.getNomeVacina() + "\" de " + item.getNomePet() + "?")
                .setPositiveButton("Excluir", (dialog, which) -> executor.execute(() -> {
                    vacinaDao.excluir(item.getVacinaId());
                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(this, "Registro excluído.", Toast.LENGTH_SHORT).show();
                        carregarLista();
                    });
                }))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (buscaRunnable != null) {
            mainHandler.removeCallbacks(buscaRunnable);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}