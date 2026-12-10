package com.example.vetcard.ui;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vetcard.R;
import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Pet;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PetFotoUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CadastroVacinaActivity extends AppCompatActivity {

    public static final String EXTRA_VACINA_ID = "extra_vacina_id";

    private static final String[] VACINAS_COMUNS = {
            "Antirrábica",
            "V10 (Polivalente)",
            "V8 (Polivalente)",
            "Gripe Canina",
            "Giárdia",
            "Leishmaniose",
            "Quádrupla Felina (V4)",
            "Quíntupla Felina (V5)",
            "Vermífugo",
            "Antipulgas / Carrapaticida"
    };

    private TextView tvTituloCadastro;
    private ShapeableImageView ivFotoPet;
    private TextInputLayout tilNomePet;
    private TextInputLayout tilEspecieRaca;
    private TextInputLayout tilPesoKg;
    private TextInputLayout tilNomeVacina;
    private TextInputLayout tilDataAplicacao;
    private TextInputLayout tilDataReforco;
    private MaterialAutoCompleteTextView actvNomePet;
    private TextInputEditText etEspecieRaca;
    private TextInputEditText etCodigoChip;
    private TextInputEditText etPesoKg;
    private MaterialAutoCompleteTextView actvNomeVacina;
    private TextInputEditText etDataAplicacao;
    private TextInputEditText etDataReforco;
    private TextInputEditText etLoteClinica;
    private ChipGroup chipGroupIntervalo;
    private MaterialButton btnSalvar;
    private MaterialButton btnLimpar;
    private MaterialButton btnAgendarCalendario;

    private PetDao petDao;
    private VacinaDao vacinaDao;
    private ExecutorService executor;
    private Handler mainHandler;
    private ActivityResultLauncher<String[]> seletorFotoLauncher;

    private long vacinaIdEdicao = -1L;
    private long petIdEdicao = -1L;
    private String dataAplicacaoIso = "";
    private String dataReforcoIso = "";
    private String fotoPathAtual = "";
    private String fotoPathOriginalBanco = "";
    private final List<String> fotosTemporariasCriadas = new ArrayList<>();
    private boolean salvoComSucesso = false;
    private boolean atualizandoChipInternamente = false;
    private boolean carregandoFormulario = false;
    private boolean reforcoManualmenteEditado = false;
    private int ultimoChipSugeridoPorVacina = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cadastro_vacina);

        findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());

        petDao = new PetDao(this);
        vacinaDao = new VacinaDao(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        seletorFotoLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    executor.execute(() -> {
                        String caminho = PetFotoUtils.salvarFotoRecortada(this, uri);
                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) {
                                if (caminho != null) {
                                    PetFotoUtils.excluirFotoSeExistir(this, caminho);
                                }
                                return;
                            }
                            if (caminho != null) {
                                fotosTemporariasCriadas.add(caminho);
                                abrirDialogPreviewFoto(caminho);
                            } else {
                                Toast.makeText(this, "Não foi possível carregar a imagem.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
        );

        inicializarViews();
        configurarSugestoes();
        configurarSeletoresDeData();
        configurarChipsIntervalo();
        configurarLimpezaErros();

        vacinaIdEdicao = getIntent().getLongExtra(EXTRA_VACINA_ID, -1L);
        if (vacinaIdEdicao > 0) {
            tvTituloCadastro.setText(R.string.cadastro_titulo_editar);
            btnSalvar.setText(R.string.btn_atualizar);
            carregarParaEdicao(vacinaIdEdicao);
        }

        findViewById(R.id.btnEscolherFoto).setOnClickListener(v ->
                seletorFotoLauncher.launch(new String[]{"image/*"}));
        btnSalvar.setOnClickListener(v -> salvarRegistro());
        btnLimpar.setOnClickListener(v -> limparFormulario());
        btnAgendarCalendario.setOnClickListener(v -> agendarNoCalendario());
    }

    private void inicializarViews() {
        tvTituloCadastro = findViewById(R.id.tvTituloCadastro);
        ivFotoPet = findViewById(R.id.ivFotoPet);
        tilNomePet = findViewById(R.id.tilNomePet);
        tilEspecieRaca = findViewById(R.id.tilEspecieRaca);
        tilPesoKg = findViewById(R.id.tilPesoKg);
        tilNomeVacina = findViewById(R.id.tilNomeVacina);
        tilDataAplicacao = findViewById(R.id.tilDataAplicacao);
        tilDataReforco = findViewById(R.id.tilDataReforco);
        actvNomePet = findViewById(R.id.actvNomePet);
        etEspecieRaca = findViewById(R.id.etEspecieRaca);
        etCodigoChip = findViewById(R.id.etCodigoChip);
        etPesoKg = findViewById(R.id.etPesoKg);
        actvNomeVacina = findViewById(R.id.actvNomeVacina);
        etDataAplicacao = findViewById(R.id.etDataAplicacao);
        etDataReforco = findViewById(R.id.etDataReforco);
        etLoteClinica = findViewById(R.id.etLoteClinica);
        chipGroupIntervalo = findViewById(R.id.chipGroupIntervalo);
        btnSalvar = findViewById(R.id.btnSalvar);
        btnLimpar = findViewById(R.id.btnLimpar);
        btnAgendarCalendario = findViewById(R.id.btnAgendarCalendario);
    }

    private void configurarLimpezaErros() {
        adicionarLimpezaErro(actvNomePet, tilNomePet);
        adicionarLimpezaErro(etEspecieRaca, tilEspecieRaca);
        adicionarLimpezaErro(etPesoKg, tilPesoKg);
        adicionarLimpezaErro(actvNomeVacina, tilNomeVacina);
    }

    private void adicionarLimpezaErro(TextView campo, TextInputLayout layout) {
        campo.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void configurarSugestoes() {
        ArrayAdapter<String> vacinaAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, VACINAS_COMUNS
        );
        actvNomeVacina.setAdapter(vacinaAdapter);
        actvNomeVacina.setOnItemClickListener((parent, view, position, id) -> {
            if (!carregandoFormulario) {
                aplicarSugestaoPorVacina(textoDe(actvNomeVacina), true);
            }
        });
        actvNomeVacina.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!carregandoFormulario) {
                    aplicarSugestaoPorVacina(s != null ? s.toString().trim() : "", false);
                }
            }
        });

        executor.execute(() -> {
            List<Pet> pets = petDao.listarTodos();
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                ArrayAdapter<Pet> petAdapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_dropdown_item_1line, pets
                );
                actvNomePet.setAdapter(petAdapter);
                actvNomePet.setOnItemClickListener((parent, view, position, id) -> {
                    Pet selecionado = (Pet) parent.getItemAtPosition(position);
                    actvNomePet.setText(selecionado.getNome(), false);
                    etEspecieRaca.setText(selecionado.getEspecieRaca());
                    etCodigoChip.setText(selecionado.getCodigoChip() != null ? selecionado.getCodigoChip() : "");
                    etPesoKg.setText(formatarPesoParaInput(selecionado.getPesoKg()));
                    fotoPathAtual = selecionado.getFotoPath() != null ? selecionado.getFotoPath() : "";
                    if (vacinaIdEdicao <= 0) {
                        fotoPathOriginalBanco = fotoPathAtual;
                    }
                    PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
                    limparErros();
                });
            });
        });
    }

    private void aplicarSugestaoPorVacina(String nomeVacina, boolean forcarRecalculo) {
        int chipSugerido = chipSugeridoParaVacina(nomeVacina);
        if (chipSugerido == -1) {
            ultimoChipSugeridoPorVacina = -1;
            return;
        }
        if (!forcarRecalculo && chipSugerido == ultimoChipSugeridoPorVacina) {
            return;
        }
        ultimoChipSugeridoPorVacina = chipSugerido;
        reforcoManualmenteEditado = false;

        atualizandoChipInternamente = true;
        chipGroupIntervalo.check(chipSugerido);
        atualizandoChipInternamente = false;

        if (!dataAplicacaoIso.isEmpty()) {
            aplicarIntervaloSelecionado(chipSugerido);
            tilDataReforco.setError(null);
        }
    }

    private int chipSugeridoParaVacina(String nomeVacina) {
        if (nomeVacina == null || nomeVacina.trim().isEmpty()) {
            return -1;
        }
        String lower = nomeVacina.trim().toLowerCase(new Locale("pt", "BR"));
        if (lower.contains("antipulga") || lower.contains("carrapaticida")) {
            return R.id.chip30Dias;
        }
        if (lower.contains("vermífugo") || lower.contains("vermifugo")) {
            return R.id.chip90Dias;
        }
        return R.id.chip1Ano;
    }

    private void configurarSeletoresDeData() {
        etDataAplicacao.setOnClickListener(v -> abrirDatePicker(true));
        etDataReforco.setOnClickListener(v -> abrirDatePicker(false));
    }

    private void configurarChipsIntervalo() {
        chipGroupIntervalo.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (atualizandoChipInternamente || checkedIds.isEmpty()) {
                return;
            }
            reforcoManualmenteEditado = false;
            if (dataAplicacaoIso.isEmpty()) {
                dataAplicacaoIso = DateSemaforoUtils.hojeIso();
                etDataAplicacao.setText(DateSemaforoUtils.isoParaBr(dataAplicacaoIso));
                tilDataAplicacao.setError(null);
            }
            aplicarIntervaloSelecionado(checkedIds.get(0));
            tilDataReforco.setError(null);
        });
    }

    private void aplicarIntervaloSelecionado(int chipId) {
        if (dataAplicacaoIso.isEmpty()) {
            return;
        }
        if (chipId == R.id.chip30Dias) {
            dataReforcoIso = DateSemaforoUtils.adicionarDiasIso(dataAplicacaoIso, 30);
        } else if (chipId == R.id.chip90Dias) {
            dataReforcoIso = DateSemaforoUtils.adicionarDiasIso(dataAplicacaoIso, 90);
        } else if (chipId == R.id.chip6Meses) {
            dataReforcoIso = DateSemaforoUtils.adicionarMesesIso(dataAplicacaoIso, 6);
        } else {
            dataReforcoIso = DateSemaforoUtils.adicionarUmAnoIso(dataAplicacaoIso);
        }
        etDataReforco.setText(DateSemaforoUtils.isoParaBr(dataReforcoIso));
    }

    private void abrirDatePicker(boolean isAplicacao) {
        Calendar cal = calendarParaIso(isAplicacao ? dataAplicacaoIso : dataReforcoIso);
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String iso = DateSemaforoUtils.formatarIso(year, month, dayOfMonth);
                    if (isAplicacao) {
                        dataAplicacaoIso = iso;
                        etDataAplicacao.setText(DateSemaforoUtils.isoParaBr(iso));
                        tilDataAplicacao.setError(null);
                        int chipMarcado = chipGroupIntervalo.getCheckedChipId();
                        if (chipMarcado != -1) {
                            aplicarIntervaloSelecionado(chipMarcado);
                            tilDataReforco.setError(null);
                        } else if (!reforcoManualmenteEditado) {
                            int chipSugerido = chipSugeridoParaVacina(textoDe(actvNomeVacina));
                            if (chipSugerido == -1) {
                                chipSugerido = R.id.chip1Ano;
                            }
                            ultimoChipSugeridoPorVacina = chipSugerido;
                            atualizandoChipInternamente = true;
                            chipGroupIntervalo.check(chipSugerido);
                            atualizandoChipInternamente = false;
                            aplicarIntervaloSelecionado(chipSugerido);
                            tilDataReforco.setError(null);
                        }
                    } else {
                        reforcoManualmenteEditado = true;
                        dataReforcoIso = iso;
                        etDataReforco.setText(DateSemaforoUtils.isoParaBr(iso));
                        tilDataReforco.setError(null);
                        atualizandoChipInternamente = true;
                        chipGroupIntervalo.clearCheck();
                        atualizandoChipInternamente = false;
                    }
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private Calendar calendarParaIso(String dataIso) {
        Calendar cal = Calendar.getInstance();
        if (dataIso != null && dataIso.matches("\\d{4}-\\d{2}-\\d{2}")) {
            String[] partes = dataIso.split("-");
            try {
                int ano = Integer.parseInt(partes[0]);
                int mes = Integer.parseInt(partes[1]) - 1;
                int dia = Integer.parseInt(partes[2]);
                cal.set(ano, mes, dia);
            } catch (NumberFormatException ignored) {
            }
        }
        return cal;
    }

    private void abrirDialogPreviewFoto(String caminhoInicial) {
        final String[] caminhoEmPreview = {caminhoInicial};

        ShapeableImageView ivPreview = new ShapeableImageView(this);
        int sizePx = Math.round(180 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER);
        int marginPx = Math.round(20 * getResources().getDisplayMetrics().density);
        lp.setMargins(marginPx, marginPx, marginPx, marginPx);
        ivPreview.setLayoutParams(lp);
        ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivPreview.setShapeAppearanceModel(
                ShapeAppearanceModel.builder(this, R.style.CircleImageView, 0).build()
        );
        PetFotoUtils.carregarFoto(ivPreview, caminhoEmPreview[0]);

        FrameLayout container = new FrameLayout(this);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        container.addView(ivPreview);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.foto_preview_titulo)
                .setView(container)
                .setPositiveButton(R.string.foto_preview_usar, (d, w) -> {
                    fotoPathAtual = caminhoEmPreview[0];
                    PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
                })
                .setNeutralButton(R.string.foto_preview_girar, null)
                .setNegativeButton(android.R.string.cancel, (d, w) ->
                        PetFotoUtils.excluirFotoSeExistir(this, caminhoEmPreview[0]))
                .setCancelable(false)
                .create();

        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            v.setEnabled(false);
            String origem = caminhoEmPreview[0];
            executor.execute(() -> {
                String rotacionada = PetFotoUtils.rotacionarFoto90Graus(this, origem);
                mainHandler.post(() -> {
                    v.setEnabled(true);
                    if (isFinishing() || isDestroyed() || !dialog.isShowing()) {
                        if (rotacionada != null) {
                            PetFotoUtils.excluirFotoSeExistir(this, rotacionada);
                        }
                        return;
                    }
                    if (rotacionada != null) {
                        fotosTemporariasCriadas.add(rotacionada);
                        PetFotoUtils.excluirFotoSeExistir(this, origem);
                        caminhoEmPreview[0] = rotacionada;
                        PetFotoUtils.carregarFoto(ivPreview, rotacionada);
                    } else {
                        Toast.makeText(this, "Não foi possível girar a foto.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void carregarParaEdicao(long vacinaId) {
        executor.execute(() -> {
            VacinaResumo resumo = vacinaDao.buscarPorId(vacinaId);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (resumo == null) {
                    Toast.makeText(this, "Registro não encontrado.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                carregandoFormulario = true;
                petIdEdicao = resumo.getPetId();
                actvNomePet.setText(resumo.getNomePet(), false);
                etEspecieRaca.setText(resumo.getEspecieRaca());
                if (resumo.getCodigoChip() != null) {
                    etCodigoChip.setText(resumo.getCodigoChip());
                }
                etPesoKg.setText(formatarPesoParaInput(resumo.getPesoKg()));
                actvNomeVacina.setText(resumo.getNomeVacina(), false);
                ultimoChipSugeridoPorVacina = chipSugeridoParaVacina(resumo.getNomeVacina());
                reforcoManualmenteEditado = false;
                dataAplicacaoIso = resumo.getDataAplicacaoIso();
                dataReforcoIso = resumo.getDataReforcoIso();
                etDataAplicacao.setText(DateSemaforoUtils.isoParaBr(dataAplicacaoIso));
                etDataReforco.setText(DateSemaforoUtils.isoParaBr(dataReforcoIso));
                if (resumo.getLoteClinica() != null) {
                    etLoteClinica.setText(resumo.getLoteClinica());
                }
                fotoPathAtual = resumo.getFotoPath() != null ? resumo.getFotoPath() : "";
                fotoPathOriginalBanco = fotoPathAtual;
                PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
                carregandoFormulario = false;
            });
        });
    }

    private void salvarRegistro() {
        limparErros();

        String nomePet = textoDe(actvNomePet);
        String especieRaca = textoDe(etEspecieRaca);
        String codigoChip = textoDe(etCodigoChip);
        String pesoTexto = textoDe(etPesoKg);
        String nomeVacina = textoDe(actvNomeVacina);
        String loteClinica = textoDe(etLoteClinica);

        if (nomePet.isEmpty()) {
            tilNomePet.setError("Informe o nome do pet");
            actvNomePet.requestFocus();
            return;
        }
        if (especieRaca.isEmpty()) {
            tilEspecieRaca.setError("Informe a espécie e raça");
            etEspecieRaca.requestFocus();
            return;
        }

        Double pesoKg = null;
        if (!pesoTexto.isEmpty()) {
            try {
                pesoKg = Double.parseDouble(pesoTexto.replace(",", "."));
                if (pesoKg <= 0 || pesoKg > 250) {
                    tilPesoKg.setError("Informe um peso válido");
                    etPesoKg.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                tilPesoKg.setError("Peso inválido");
                etPesoKg.requestFocus();
                return;
            }
        }

        if (nomeVacina.isEmpty()) {
            tilNomeVacina.setError("Informe a vacina ou procedimento");
            actvNomeVacina.requestFocus();
            return;
        }
        if (dataAplicacaoIso.isEmpty()) {
            tilDataAplicacao.setError("Selecione a data da aplicação");
            return;
        }
        if (dataReforcoIso.isEmpty()) {
            tilDataReforco.setError("Selecione a data do próximo reforço");
            return;
        }
        if (!DateSemaforoUtils.isReforcoValido(dataAplicacaoIso, dataReforcoIso)) {
            tilDataReforco.setError("O reforço não pode ser anterior à aplicação");
            return;
        }

        final Double pesoFinal = pesoKg;
        btnSalvar.setEnabled(false);
        executor.execute(() -> {
            long petId;
            if (vacinaIdEdicao > 0 && petIdEdicao > 0) {
                petId = petIdEdicao;
                petDao.atualizarPet(petId, nomePet, especieRaca, codigoChip, fotoPathAtual, pesoFinal);
            } else {
                petId = petDao.buscarOuCriar(nomePet, especieRaca, codigoChip, fotoPathAtual, pesoFinal);
            }

            Vacina vacina = new Vacina();
            vacina.setPetId(petId);
            vacina.setNomeVacina(nomeVacina);
            vacina.setDataAplicacaoIso(dataAplicacaoIso);
            vacina.setDataReforcoIso(dataReforcoIso);
            vacina.setLoteClinica(loteClinica);

            if (vacinaIdEdicao > 0) {
                vacina.setId(vacinaIdEdicao);
                vacinaDao.atualizar(vacina);
            } else {
                vacinaDao.inserir(vacina);
            }

            salvoComSucesso = true;
            limparFotosNaoUtilizadasAposSalvar();

            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(
                        this,
                        vacinaIdEdicao > 0 ? "Vacina atualizada!" : "Vacina registrada!",
                        Toast.LENGTH_SHORT
                ).show();
                finish();
            });
        });
    }

    private String formatarPesoParaInput(Double pesoKg) {
        if (pesoKg == null || pesoKg <= 0) {
            return "";
        }
        return String.format(Locale.US, "%.1f", pesoKg).replace(".0", "");
    }

    private void limparFotosNaoUtilizadasAposSalvar() {
        for (String temp : fotosTemporariasCriadas) {
            if (!temp.equals(fotoPathAtual)) {
                PetFotoUtils.excluirFotoSeExistir(this, temp);
            }
        }
        if (!fotoPathOriginalBanco.isEmpty()
                && !fotoPathOriginalBanco.equals(fotoPathAtual)
                && petDao.contarReferenciasFoto(fotoPathOriginalBanco) == 0) {
            PetFotoUtils.excluirFotoSeExistir(this, fotoPathOriginalBanco);
        }
    }

    private void limparErros() {
        tilNomePet.setError(null);
        tilEspecieRaca.setError(null);
        tilPesoKg.setError(null);
        tilNomeVacina.setError(null);
        tilDataAplicacao.setError(null);
        tilDataReforco.setError(null);
    }

    private void limparFormulario() {
        limparErros();
        carregandoFormulario = true;
        actvNomePet.setText("");
        etEspecieRaca.setText("");
        etCodigoChip.setText("");
        etPesoKg.setText("");
        actvNomeVacina.setText("");
        etDataAplicacao.setText("");
        etDataReforco.setText("");
        etLoteClinica.setText("");
        carregandoFormulario = false;

        dataAplicacaoIso = "";
        dataReforcoIso = "";
        reforcoManualmenteEditado = false;
        ultimoChipSugeridoPorVacina = -1;
        fotoPathAtual = "";
        if (vacinaIdEdicao <= 0) {
            fotoPathOriginalBanco = "";
            petIdEdicao = -1L;
        }
        atualizandoChipInternamente = true;
        chipGroupIntervalo.clearCheck();
        atualizandoChipInternamente = false;
        PetFotoUtils.carregarFoto(ivFotoPet, null);
        actvNomePet.requestFocus();
    }

    private void agendarNoCalendario() {
        String nomePet = textoDe(actvNomePet);
        String nomeVacina = textoDe(actvNomeVacina);
        if (nomePet.isEmpty() || nomeVacina.isEmpty() || dataReforcoIso.isEmpty()) {
            Toast.makeText(this, "Preencha pet, vacina e data de reforço antes de agendar.", Toast.LENGTH_SHORT).show();
            return;
        }

        long inicioMillis = DateSemaforoUtils.paraTimestampCalendario(dataReforcoIso);
        Intent intent = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, inicioMillis)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, inicioMillis + 3_600_000L)
                .putExtra(CalendarContract.Events.TITLE, "Reforço VetCard: " + nomeVacina + " (" + nomePet + ")")
                .putExtra(CalendarContract.Events.DESCRIPTION, "Lembrete de reforço vacinal registrado no VetCard.");

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Nenhum aplicativo de calendário encontrado no aparelho.", Toast.LENGTH_SHORT).show();
        }
    }

    private String textoDe(TextView tv) {
        return tv.getText() != null ? tv.getText().toString().trim() : "";
    }

    @Override
    protected void onDestroy() {
        if (!salvoComSucesso && isFinishing()) {
            for (String temp : fotosTemporariasCriadas) {
                PetFotoUtils.excluirFotoSeExistir(this, temp);
            }
        }
        super.onDestroy();
        if (executor != null) {
            executor.shutdown();
        }
    }
}