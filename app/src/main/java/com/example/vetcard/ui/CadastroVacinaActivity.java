package com.example.vetcard.ui;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.vetcard.R;
import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Pet;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PetFotoUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.imageview.ShapeableImageView;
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
    public static final String EXTRA_PET_ID = "extra_pet_id";

    private static final int TAMANHO_FOTO_FINAL = 256;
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
    private TextView tvPetSelecionadoNome;
    private TextView tvPetSelecionadoInfo;
    private MaterialButton btnTrocarPet;
    private LinearLayout llDadosPetExpandido;
    private TextInputLayout tilNomePet;
    private TextInputLayout tilEspecieRaca;
    private TextInputLayout tilPesoKg;
    private TextInputLayout tilNomeVacina;
    private TextInputLayout tilDataAplicacao;
    private TextInputLayout tilDataReforco;
    private TextInputEditText etNomePet;
    private TextInputEditText etEspecieRaca;
    private TextInputEditText etCodigoChip;
    private TextInputEditText etPesoKg;
    private TextInputEditText etNomeVacina;
    private TextInputEditText etDataAplicacao;
    private TextInputEditText etDataReforco;
    private TextInputEditText etLoteClinica;
    private ChipGroup chipGroupIntervalo;
    private SwitchCompat switchCalendario;
    private MaterialButton btnSalvar;
    private MaterialButton btnLimpar;

    private PetDao petDao;
    private VacinaDao vacinaDao;
    private ExecutorService executor;
    private Handler mainHandler;
    private ActivityResultLauncher<String[]> seletorFotoLauncher;

    private final List<Pet> petsCadastrados = new ArrayList<>();
    private long vacinaIdEdicao = -1L;
    private boolean vacinaAtivaEdicao = true;
    private long petIdEdicao = -1L;
    private long petIdPreSelecionado = -1L;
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
                        Bitmap bitmap = PetFotoUtils.decodificarBitmapParaRecorte(this, uri);
                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) {
                                if (bitmap != null && !bitmap.isRecycled()) {
                                    bitmap.recycle();
                                }
                                return;
                            }
                            if (bitmap != null) {
                                abrirDialogPreviewFoto(bitmap);
                            } else {
                                Toast.makeText(this, "Não foi possível carregar a imagem.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
        );

        inicializarViews();
        configurarSeletores();
        configurarChipsIntervalo();
        configurarLimpezaErros();

        vacinaIdEdicao = getIntent().getLongExtra(EXTRA_VACINA_ID, -1L);
        petIdPreSelecionado = getIntent().getLongExtra(EXTRA_PET_ID, -1L);

        if (vacinaIdEdicao > 0) {
            tvTituloCadastro.setText(R.string.cadastro_titulo_editar);
            btnSalvar.setText(R.string.btn_atualizar);
            carregarPetsECadastroParaEdicao(vacinaIdEdicao);
        } else {
            carregarPetsCadastrados();
        }

        findViewById(R.id.btnEscolherFoto).setOnClickListener(v ->
                seletorFotoLauncher.launch(new String[]{"image/*"}));
        btnTrocarPet.setOnClickListener(v -> abrirSeletorDePet());
        findViewById(R.id.cardPetSelecionado).setOnClickListener(v -> {
            if (petIdEdicao > 0) {
                boolean visivel = llDadosPetExpandido.getVisibility() == View.VISIBLE;
                llDadosPetExpandido.setVisibility(visivel ? View.GONE : View.VISIBLE);
            }
        });
        btnSalvar.setOnClickListener(v -> salvarRegistro());
        btnLimpar.setOnClickListener(v -> limparFormulario());
    }

    private void inicializarViews() {
        tvTituloCadastro = findViewById(R.id.tvTituloCadastro);
        ivFotoPet = findViewById(R.id.ivFotoPet);
        tvPetSelecionadoNome = findViewById(R.id.tvPetSelecionadoNome);
        tvPetSelecionadoInfo = findViewById(R.id.tvPetSelecionadoInfo);
        btnTrocarPet = findViewById(R.id.btnTrocarPet);
        llDadosPetExpandido = findViewById(R.id.llDadosPetExpandido);
        tilNomePet = findViewById(R.id.tilNomePet);
        tilEspecieRaca = findViewById(R.id.tilEspecieRaca);
        tilPesoKg = findViewById(R.id.tilPesoKg);
        tilNomeVacina = findViewById(R.id.tilNomeVacina);
        tilDataAplicacao = findViewById(R.id.tilDataAplicacao);
        tilDataReforco = findViewById(R.id.tilDataReforco);
        etNomePet = findViewById(R.id.etNomePet);
        etEspecieRaca = findViewById(R.id.etEspecieRaca);
        etCodigoChip = findViewById(R.id.etCodigoChip);
        etPesoKg = findViewById(R.id.etPesoKg);
        etNomeVacina = findViewById(R.id.etNomeVacina);
        etDataAplicacao = findViewById(R.id.etDataAplicacao);
        etDataReforco = findViewById(R.id.etDataReforco);
        etLoteClinica = findViewById(R.id.etLoteClinica);
        chipGroupIntervalo = findViewById(R.id.chipGroupIntervalo);
        switchCalendario = findViewById(R.id.switchCalendario);
        btnSalvar = findViewById(R.id.btnSalvar);
        btnLimpar = findViewById(R.id.btnLimpar);
    }

    private void configurarLimpezaErros() {
        adicionarLimpezaErro(etNomePet, tilNomePet);
        adicionarLimpezaErro(etEspecieRaca, tilEspecieRaca);
        adicionarLimpezaErro(etPesoKg, tilPesoKg);
        adicionarLimpezaErro(etNomeVacina, tilNomeVacina);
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

    private void configurarSeletores() {
        etDataAplicacao.setOnClickListener(v -> abrirDatePicker(true));
        etDataReforco.setOnClickListener(v -> abrirDatePicker(false));
        etNomeVacina.setOnClickListener(v -> abrirBottomSheetVacina());
        tilNomeVacina.setEndIconOnClickListener(v -> abrirBottomSheetVacina());
    }

    private void carregarPetsCadastrados() {
        executor.execute(() -> {
            List<Pet> lista = petDao.listarTodos();
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                petsCadastrados.clear();
                petsCadastrados.addAll(lista);

                if (petsCadastrados.isEmpty()) {
                    prepararNovoPet();
                    return;
                }

                Pet escolhido = petsCadastrados.get(0);
                if (petIdPreSelecionado > 0) {
                    for (Pet p : petsCadastrados) {
                        if (p.getId() == petIdPreSelecionado) {
                            escolhido = p;
                            break;
                        }
                    }
                }
                selecionarPetExistente(escolhido);
            });
        });
    }

    private void carregarPetsECadastroParaEdicao(long vacinaId) {
        executor.execute(() -> {
            List<Pet> lista = petDao.listarTodos();
            VacinaResumo resumo = vacinaDao.buscarPorId(vacinaId);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                petsCadastrados.clear();
                petsCadastrados.addAll(lista);

                if (resumo == null) {
                    Toast.makeText(this, "Registro não encontrado.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                carregandoFormulario = true;
                vacinaAtivaEdicao = resumo.isAtiva();
                petIdEdicao = resumo.getPetId();
                etNomePet.setText(resumo.getNomePet());
                etEspecieRaca.setText(resumo.getEspecieRaca());
                etCodigoChip.setText(resumo.getCodigoChip() != null ? resumo.getCodigoChip() : "");
                etPesoKg.setText(formatarPesoParaInput(resumo.getPesoKg()));
                fotoPathAtual = resumo.getFotoPath() != null ? resumo.getFotoPath() : "";
                fotoPathOriginalBanco = fotoPathAtual;
                PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
                atualizarCartaoPetSelecionado(
                        resumo.getNomePet(),
                        resumo.getEspecieRaca(),
                        resumo.getPesoKg()
                );
                llDadosPetExpandido.setVisibility(View.GONE);

                etNomeVacina.setText(resumo.getNomeVacina());
                ultimoChipSugeridoPorVacina = chipSugeridoParaVacina(resumo.getNomeVacina());
                reforcoManualmenteEditado = false;
                dataAplicacaoIso = resumo.getDataAplicacaoIso();
                dataReforcoIso = resumo.getDataReforcoIso();
                etDataAplicacao.setText(DateSemaforoUtils.isoParaBr(dataAplicacaoIso));
                etDataReforco.setText(DateSemaforoUtils.isoParaBr(dataReforcoIso));
                if (resumo.getLoteClinica() != null) {
                    etLoteClinica.setText(resumo.getLoteClinica());
                }

                int chipIntervalo = chipCorrespondenteAoIntervalo(dataAplicacaoIso, dataReforcoIso);
                atualizandoChipInternamente = true;
                if (chipIntervalo != -1) {
                    chipGroupIntervalo.check(chipIntervalo);
                } else {
                    chipGroupIntervalo.clearCheck();
                }
                atualizandoChipInternamente = false;
                carregandoFormulario = false;
            });
        });
    }

    private void selecionarPetExistente(Pet pet) {
        petIdEdicao = pet.getId();
        etNomePet.setText(pet.getNome());
        etEspecieRaca.setText(pet.getEspecieRaca());
        etCodigoChip.setText(pet.getCodigoChip() != null ? pet.getCodigoChip() : "");
        etPesoKg.setText(formatarPesoParaInput(pet.getPesoKg()));
        fotoPathAtual = pet.getFotoPath() != null ? pet.getFotoPath() : "";
        if (vacinaIdEdicao <= 0) {
            fotoPathOriginalBanco = fotoPathAtual;
        }
        PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
        atualizarCartaoPetSelecionado(pet.getNome(), pet.getEspecieRaca(), pet.getPesoKg());
        llDadosPetExpandido.setVisibility(View.GONE);
        limparErros();
    }

    private void prepararNovoPet() {
        petIdEdicao = -1L;
        etNomePet.setText("");
        etEspecieRaca.setText("");
        etCodigoChip.setText("");
        etPesoKg.setText("");
        fotoPathAtual = "";
        if (vacinaIdEdicao <= 0) {
            fotoPathOriginalBanco = "";
        }
        PetFotoUtils.carregarFoto(ivFotoPet, null);
        tvPetSelecionadoNome.setText("Novo Pet");
        tvPetSelecionadoInfo.setText("Preencha os dados do animal abaixo");
        llDadosPetExpandido.setVisibility(View.VISIBLE);
        etNomePet.requestFocus();
    }

    private void atualizarCartaoPetSelecionado(String nome, String especieRaca, Double pesoKg) {
        tvPetSelecionadoNome.setText(nome != null && !nome.isEmpty() ? nome : "Pet");
        StringBuilder info = new StringBuilder();
        if (especieRaca != null && !especieRaca.trim().isEmpty()) {
            info.append(especieRaca.trim());
        }
        if (pesoKg != null && pesoKg > 0) {
            if (info.length() > 0) info.append(" • ");
            info.append(String.format(new Locale("pt", "BR"), "%.1f kg", pesoKg));
        }
        if (info.length() == 0) {
            info.append("Toque aqui para editar dados do pet");
        } else {
            info.append(" • Toque para editar");
        }
        tvPetSelecionadoInfo.setText(info.toString());
    }

    private void abrirSeletorDePet() {
        if (petsCadastrados.isEmpty()) {
            prepararNovoPet();
            return;
        }
        String[] opcoes = new String[petsCadastrados.size() + 1];
        for (int i = 0; i < petsCadastrados.size(); i++) {
            Pet p = petsCadastrados.get(i);
            opcoes[i] = p.getNome() + " (" + p.getEspecieRaca() + ")";
        }
        opcoes[petsCadastrados.size()] = "+ Cadastrar novo pet";

        new AlertDialog.Builder(this)
                .setTitle("Selecionar pet")
                .setItems(opcoes, (dialog, which) -> {
                    if (which == petsCadastrados.size()) {
                        prepararNovoPet();
                    } else {
                        selecionarPetExistente(petsCadastrados.get(which));
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirBottomSheetVacina() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(18 * density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView titulo = new TextView(this);
        titulo.setText("Vacina ou procedimento");
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        titulo.setTextColor(getColor(R.color.vet_primary));
        titulo.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(titulo);

        EditText etFiltro = new EditText(this);
        etFiltro.setHint("Buscar ou digitar nome personalizado...");
        etFiltro.setSingleLine(true);
        LinearLayout.LayoutParams filtroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        filtroLp.topMargin = Math.round(10 * density);
        etFiltro.setLayoutParams(filtroLp);
        root.addView(etFiltro);

        ListView lvOpcoes = new ListView(this);
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(280 * density));
        lvLp.topMargin = Math.round(8 * density);
        lvOpcoes.setLayoutParams(lvLp);
        root.addView(lvOpcoes);

        MaterialButton btnUsarDigitado = new MaterialButton(this);
        btnUsarDigitado.setText("Usar nome digitado");
        btnUsarDigitado.setVisibility(View.GONE);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = Math.round(8 * density);
        btnUsarDigitado.setLayoutParams(btnLp);
        root.addView(btnUsarDigitado);

        List<String> filtradas = new ArrayList<>();
        for (String v : VACINAS_COMUNS) {
            filtradas.add(v);
        }
        ArrayAdapter<String> listAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, filtradas);
        lvOpcoes.setAdapter(listAdapter);

        etFiltro.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String termo = s != null ? s.toString().trim() : "";
                filtradas.clear();
                String lower = termo.toLowerCase(new Locale("pt", "BR"));
                for (String item : VACINAS_COMUNS) {
                    if (termo.isEmpty() || item.toLowerCase(new Locale("pt", "BR")).contains(lower)) {
                        filtradas.add(item);
                    }
                }
                listAdapter.notifyDataSetChanged();
                boolean mostrarCustom = !termo.isEmpty();
                btnUsarDigitado.setVisibility(mostrarCustom ? View.VISIBLE : View.GONE);
                if (mostrarCustom) {
                    btnUsarDigitado.setText("Usar \"" + termo + "\"");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        lvOpcoes.setOnItemClickListener((parent, view, position, id) -> {
            String escolhida = filtradas.get(position);
            etNomeVacina.setText(escolhida);
            tilNomeVacina.setError(null);
            aplicarSugestaoPorVacina(escolhida, true);
            sheet.dismiss();
        });

        btnUsarDigitado.setOnClickListener(v -> {
            String custom = etFiltro.getText() != null ? etFiltro.getText().toString().trim() : "";
            if (!custom.isEmpty()) {
                etNomeVacina.setText(custom);
                tilNomeVacina.setError(null);
                aplicarSugestaoPorVacina(custom, true);
                sheet.dismiss();
            }
        });

        sheet.setContentView(root);
        sheet.show();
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

    private int chipCorrespondenteAoIntervalo(String aplicacaoIso, String reforcoIso) {
        if (aplicacaoIso == null || reforcoIso == null || aplicacaoIso.isEmpty() || reforcoIso.isEmpty()) {
            return -1;
        }
        if (reforcoIso.equals(DateSemaforoUtils.adicionarDiasIso(aplicacaoIso, 30))) {
            return R.id.chip30Dias;
        }
        if (reforcoIso.equals(DateSemaforoUtils.adicionarDiasIso(aplicacaoIso, 90))) {
            return R.id.chip90Dias;
        }
        if (reforcoIso.equals(DateSemaforoUtils.adicionarMesesIso(aplicacaoIso, 6))) {
            return R.id.chip6Meses;
        }
        if (reforcoIso.equals(DateSemaforoUtils.adicionarUmAnoIso(aplicacaoIso))) {
            return R.id.chip1Ano;
        }
        return -1;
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
                            int chipSugerido = chipSugeridoParaVacina(textoDe(etNomeVacina));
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

    private void abrirDialogPreviewFoto(Bitmap bitmapInicial) {
        float density = getResources().getDisplayMetrics().density;
        int cropHeightPx = Math.round(280 * density);
        int paddingH = Math.round(20 * density);
        int paddingTop = Math.round(12 * density);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(paddingH, paddingTop, paddingH, 0);

        FotoCropView cropView = new FotoCropView(this);
        LinearLayout.LayoutParams cropLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                cropHeightPx
        );
        cropView.setLayoutParams(cropLp);
        cropView.setBitmap(bitmapInicial);
        container.addView(cropView);

        TextView tvDica = new TextView(this);
        tvDica.setText("Arraste para posicionar e faça pinça para aproximar.");
        tvDica.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvDica.setTextColor(0xFF5A6562);
        tvDica.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dicaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        dicaLp.topMargin = Math.round(10 * density);
        tvDica.setLayoutParams(dicaLp);
        container.addView(tvDica);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.foto_preview_titulo)
                .setView(container)
                .setPositiveButton(R.string.foto_preview_usar, null)
                .setNeutralButton(R.string.foto_preview_girar, null)
                .setNegativeButton(android.R.string.cancel, (d, w) -> cropView.liberarBitmap())
                .setCancelable(false)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            Bitmap atual = cropView.getBitmap();
            if (atual == null) return;
            Bitmap rotacionado = PetFotoUtils.rotacionarBitmap90Graus(atual);
            if (rotacionado != null) {
                cropView.girar90Graus(rotacionado);
            } else {
                Toast.makeText(this, "Não foi possível girar a foto.", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Bitmap recortado = cropView.gerarBitmapRecortado(TAMANHO_FOTO_FINAL);
            if (recortado == null) {
                Toast.makeText(this, "Não foi possível recortar a foto.", Toast.LENGTH_SHORT).show();
                return;
            }
            v.setEnabled(false);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
            executor.execute(() -> {
                String caminhoSalvo = PetFotoUtils.salvarBitmapRecortado(this, recortado);
                recortado.recycle();
                mainHandler.post(() -> {
                    cropView.liberarBitmap();
                    if (isFinishing() || isDestroyed()) {
                        if (caminhoSalvo != null) {
                            PetFotoUtils.excluirFotoSeExistir(this, caminhoSalvo);
                        }
                        return;
                    }
                    if (caminhoSalvo != null) {
                        fotosTemporariasCriadas.add(caminhoSalvo);
                        fotoPathAtual = caminhoSalvo;
                        PetFotoUtils.carregarFoto(ivFotoPet, fotoPathAtual);
                        dialog.dismiss();
                    } else {
                        v.setEnabled(true);
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                        Toast.makeText(this, "Erro ao salvar a foto.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void salvarRegistro() {
        limparErros();

        String nomePet = textoDe(etNomePet);
        String especieRaca = textoDe(etEspecieRaca);
        String codigoChip = textoDe(etCodigoChip);
        String pesoTexto = textoDe(etPesoKg);
        String nomeVacina = textoDe(etNomeVacina);
        String loteClinica = textoDe(etLoteClinica);

        if (nomePet.isEmpty()) {
            llDadosPetExpandido.setVisibility(View.VISIBLE);
            tilNomePet.setError("Informe o nome do pet");
            etNomePet.requestFocus();
            return;
        }
        if (especieRaca.isEmpty()) {
            llDadosPetExpandido.setVisibility(View.VISIBLE);
            tilEspecieRaca.setError("Informe a espécie e raça");
            etEspecieRaca.requestFocus();
            return;
        }

        Double pesoKg = null;
        if (!pesoTexto.isEmpty()) {
            try {
                pesoKg = Double.parseDouble(pesoTexto.replace(",", "."));
                if (pesoKg <= 0 || pesoKg > 250) {
                    llDadosPetExpandido.setVisibility(View.VISIBLE);
                    tilPesoKg.setError("Informe um peso válido");
                    etPesoKg.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                llDadosPetExpandido.setVisibility(View.VISIBLE);
                tilPesoKg.setError("Peso inválido");
                etPesoKg.requestFocus();
                return;
            }
        }

        if (nomeVacina.isEmpty()) {
            tilNomeVacina.setError("Informe a vacina ou procedimento");
            abrirBottomSheetVacina();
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
        final boolean abrirAgenda = switchCalendario.isChecked();
        btnSalvar.setEnabled(false);
        executor.execute(() -> {
            long petId;
            if (petIdEdicao > 0) {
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
                vacina.setAtiva(vacinaAtivaEdicao);
                vacinaDao.atualizar(vacina);
            } else {
                vacina.setAtiva(true);
                vacinaDao.inserir(vacina);
            }

            salvoComSucesso = true;
            limparFotosNaoUtilizadasAposSalvar();

            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(
                        this,
                        vacinaIdEdicao > 0 ? "Dose atualizada!" : "Dose registrada!",
                        Toast.LENGTH_SHORT
                ).show();
                if (abrirAgenda) {
                    agendarNoCalendario(nomePet, nomeVacina);
                }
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
        etNomeVacina.setText("");
        etDataAplicacao.setText("");
        etDataReforco.setText("");
        etLoteClinica.setText("");
        carregandoFormulario = false;

        dataAplicacaoIso = "";
        dataReforcoIso = "";
        reforcoManualmenteEditado = false;
        ultimoChipSugeridoPorVacina = -1;
        switchCalendario.setChecked(false);

        atualizandoChipInternamente = true;
        chipGroupIntervalo.clearCheck();
        atualizandoChipInternamente = false;
    }

    private void agendarNoCalendario(String nomePet, String nomeVacina) {
        if (nomePet.isEmpty() || nomeVacina.isEmpty() || dataReforcoIso.isEmpty()) {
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
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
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