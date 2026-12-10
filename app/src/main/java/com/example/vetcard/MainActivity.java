package com.example.vetcard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Pet;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.ui.CadastroVacinaActivity;
import com.example.vetcard.ui.FotoCropView;
import com.example.vetcard.ui.VacinaAdapter;
import com.example.vetcard.util.BackupJsonUtils;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PassaportePdfGenerator;
import com.example.vetcard.util.PetFotoUtils;
import com.example.vetcard.util.ReforcoNotificationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements VacinaAdapter.OnVacinaActionListener {

    public static final String EXTRA_ABA_INICIAL = "extra_aba_inicial";
    public static final String EXTRA_FILTRO_STATUS = "extra_filtro_status";
    public static final int ABA_INICIO = 0;
    public static final int ABA_CARTEIRA = 1;

    private static final int TAMANHO_FOTO_FINAL = 256;
    private static final int CAT_TODAS = 0;
    private static final int CAT_VACINAS = 1;
    private static final int CAT_ANTIPARASITARIOS = 2;

    private View abaInicio;
    private View abaCarteira;
    private View abaPets;
    private View abaPassaporte;
    private ExtendedFloatingActionButton fabNovaDose;
    private BottomNavigationView bottomNav;

    // Aba Início
    private TextView tvCountEmDia;
    private TextView tvCountProximo;
    private TextView tvCountAtrasada;
    private LinearLayout llInicioPets;
    private TextView tvInicioSemPets;
    private LinearLayout llInicioProximosReforcos;
    private View cardInicioSemReforcos;

    // Aba Carteira
    private TextInputEditText etBusca;
    private ChipGroup chipGroupCategoria;
    private ChipGroup chipGroupFiltro;
    private HorizontalScrollView scrollPets;
    private ChipGroup chipGroupPets;
    private RecyclerView rvVacinas;
    private TextView tvEstadoVazio;

    // Aba Pets
    private ChipGroup chipGroupPerfilPets;
    private View cardPerfilPetSelecionado;
    private ShapeableImageView ivPerfilFoto;
    private TextView tvPerfilNome;
    private TextView tvPerfilEspecie;
    private TextView tvPerfilCreche;
    private TextView tvPerfilCrecheDetalhe;
    private TextView tvPerfilPeso;
    private TextView tvPerfilChip;
    private MaterialButton btnPerfilNovaDose;
    private View llPerfilAcoesSecundarias;
    private MaterialButton btnPerfilExcluir;
    private TextView tvPerfilSemPets;

    // Aba Passaporte
    private ChipGroup chipGroupPassaportePets;
    private View cardPassaportePreview;
    private TextView tvPassaporteNome;
    private ShapeableImageView ivPassaporteFoto;
    private TextView tvPassaporteEspecie;
    private TextView tvPassaportePeso;
    private View llPassaporteCreche;
    private ImageView ivPassaporteCrecheIcon;
    private TextView tvPassaporteCrecheTitulo;
    private TextView tvPassaporteCrecheSubtitulo;
    private LinearLayout llPassaporteDoses;
    private TextView tvPassaporteDataEmissao;
    private MaterialButton btnPassaportePdf;
    private MaterialButton btnPassaporteTexto;
    private TextView tvPassaporteVazio;

    private PetDao petDao;
    private VacinaDao vacinaDao;
    private VacinaAdapter carteiraAdapter;
    private ExecutorService executor;
    private Handler mainHandler;
    private Runnable buscaRunnable;

    private ActivityResultLauncher<String> exportarBackupLauncher;
    private ActivityResultLauncher<String[]> importarBackupLauncher;
    private ActivityResultLauncher<String> permissaoNotificacaoLauncher;
    private ActivityResultLauncher<String[]> seletorFotoPetDialogLauncher;

    private ShapeableImageView ivFotoDialogAtual;
    private String fotoPathDialogAtual = "";
    private final List<String> fotosTempDialog = new ArrayList<>();

    private int categoriaCarteira = CAT_TODAS;
    private int filtroStatusCarteira = DateSemaforoUtils.STATUS_TODOS;
    private long petIdFiltroCarteira = -1L;
    private String termoBuscaCarteira = "";
    private boolean atualizandoChips = false;

    private long petIdPerfilSelecionado = -1L;
    private long petIdPassaporteSelecionado = -1L;
    private final List<Pet> todosPetsCache = new ArrayList<>();
    private final List<VacinaResumo> dosesPassaporteAtual = new ArrayList<>();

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

        registrarLaunchers();
        inicializarViews();
        configurarNavegacao();
        configurarAcoesInicio();
        configurarFiltrosCarteira();
        configurarAcoesPets();
        configurarAcoesPassaporte();
        aplicarIntentNavegacao(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        aplicarIntentNavegacao(intent);
    }

    private void aplicarIntentNavegacao(Intent intent) {
        if (intent == null) return;
        int aba = intent.getIntExtra(EXTRA_ABA_INICIAL, ABA_INICIO);
        if (aba == ABA_CARTEIRA) {
            int filtro = intent.getIntExtra(EXTRA_FILTRO_STATUS, DateSemaforoUtils.STATUS_TODOS);
            irParaCarteiraComFiltro(filtro, -1L);
        }
    }

    private void registrarLaunchers() {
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

        seletorFotoPetDialogLauncher = registerForActivityResult(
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
                                abrirDialogPreviewFotoPet(bitmap);
                            } else {
                                Toast.makeText(this, "Não foi possível carregar a imagem.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permissaoNotificacaoLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void inicializarViews() {
        abaInicio = findViewById(R.id.abaInicio);
        abaCarteira = findViewById(R.id.abaCarteira);
        abaPets = findViewById(R.id.abaPets);
        abaPassaporte = findViewById(R.id.abaPassaporte);
        fabNovaDose = findViewById(R.id.fabNovaDose);
        bottomNav = findViewById(R.id.bottomNav);

        tvCountEmDia = findViewById(R.id.tvCountEmDia);
        tvCountProximo = findViewById(R.id.tvCountProximo);
        tvCountAtrasada = findViewById(R.id.tvCountAtrasada);
        llInicioPets = findViewById(R.id.llInicioPets);
        tvInicioSemPets = findViewById(R.id.tvInicioSemPets);
        llInicioProximosReforcos = findViewById(R.id.llInicioProximosReforcos);
        cardInicioSemReforcos = findViewById(R.id.cardInicioSemReforcos);

        etBusca = findViewById(R.id.etBusca);
        chipGroupCategoria = findViewById(R.id.chipGroupCategoria);
        chipGroupFiltro = findViewById(R.id.chipGroupFiltro);
        scrollPets = findViewById(R.id.scrollPets);
        chipGroupPets = findViewById(R.id.chipGroupPets);
        rvVacinas = findViewById(R.id.rvVacinas);
        rvVacinas.setLayoutManager(new LinearLayoutManager(this));
        tvEstadoVazio = findViewById(R.id.tvEstadoVazio);
        carteiraAdapter = new VacinaAdapter(this, this);
        rvVacinas.setAdapter(carteiraAdapter);

        chipGroupPerfilPets = findViewById(R.id.chipGroupPerfilPets);
        cardPerfilPetSelecionado = findViewById(R.id.cardPerfilPetSelecionado);
        ivPerfilFoto = findViewById(R.id.ivPerfilFoto);
        tvPerfilNome = findViewById(R.id.tvPerfilNome);
        tvPerfilEspecie = findViewById(R.id.tvPerfilEspecie);
        tvPerfilCreche = findViewById(R.id.tvPerfilCreche);
        tvPerfilCrecheDetalhe = findViewById(R.id.tvPerfilCrecheDetalhe);
        tvPerfilPeso = findViewById(R.id.tvPerfilPeso);
        tvPerfilChip = findViewById(R.id.tvPerfilChip);
        btnPerfilNovaDose = findViewById(R.id.btnPerfilNovaDose);
        llPerfilAcoesSecundarias = findViewById(R.id.llPerfilAcoesSecundarias);
        btnPerfilExcluir = findViewById(R.id.btnPerfilExcluir);
        tvPerfilSemPets = findViewById(R.id.tvPerfilSemPets);

        chipGroupPassaportePets = findViewById(R.id.chipGroupPassaportePets);
        cardPassaportePreview = findViewById(R.id.cardPassaportePreview);
        tvPassaporteNome = findViewById(R.id.tvPassaporteNome);
        ivPassaporteFoto = findViewById(R.id.ivPassaporteFoto);
        tvPassaporteEspecie = findViewById(R.id.tvPassaporteEspecie);
        tvPassaportePeso = findViewById(R.id.tvPassaportePeso);
        llPassaporteCreche = findViewById(R.id.llPassaporteCreche);
        ivPassaporteCrecheIcon = findViewById(R.id.ivPassaporteCrecheIcon);
        tvPassaporteCrecheTitulo = findViewById(R.id.tvPassaporteCrecheTitulo);
        tvPassaporteCrecheSubtitulo = findViewById(R.id.tvPassaporteCrecheSubtitulo);
        llPassaporteDoses = findViewById(R.id.llPassaporteDoses);
        tvPassaporteDataEmissao = findViewById(R.id.tvPassaporteDataEmissao);
        btnPassaportePdf = findViewById(R.id.btnPassaportePdf);
        btnPassaporteTexto = findViewById(R.id.btnPassaporteTexto);
        tvPassaporteVazio = findViewById(R.id.tvPassaporteVazio);
    }

    private void configurarNavegacao() {
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            abaInicio.setVisibility(id == R.id.nav_inicio ? View.VISIBLE : View.GONE);
            abaCarteira.setVisibility(id == R.id.nav_carteira ? View.VISIBLE : View.GONE);
            abaPets.setVisibility(id == R.id.nav_pets ? View.VISIBLE : View.GONE);
            abaPassaporte.setVisibility(id == R.id.nav_passaporte ? View.VISIBLE : View.GONE);

            boolean mostrarFab = (id == R.id.nav_inicio || id == R.id.nav_carteira);
            fabNovaDose.setVisibility(mostrarFab ? View.VISIBLE : View.GONE);
            return true;
        });

        fabNovaDose.setOnClickListener(v -> abrirCadastroNovaDose(-1L));
    }

    private void configurarAcoesInicio() {
        ImageButton btnMenuBackup = findViewById(R.id.btnMenuBackup);
        ImageButton btnMenuBackupCarteira = findViewById(R.id.btnMenuBackupCarteira);
        btnMenuBackup.setOnClickListener(this::abrirMenuBackup);
        btnMenuBackupCarteira.setOnClickListener(this::abrirMenuBackup);

        findViewById(R.id.cardEmDia).setOnClickListener(v -> irParaCarteiraComFiltro(DateSemaforoUtils.STATUS_EM_DIA, -1L));
        findViewById(R.id.cardProximo).setOnClickListener(v -> irParaCarteiraComFiltro(DateSemaforoUtils.STATUS_PROXIMO, -1L));
        findViewById(R.id.cardAtrasada).setOnClickListener(v -> irParaCarteiraComFiltro(DateSemaforoUtils.STATUS_ATRASADA, -1L));

        findViewById(R.id.tvInicioNovoPet).setOnClickListener(v -> abrirDialogCadastroPet(null));
        findViewById(R.id.tvInicioVerTodos).setOnClickListener(v -> irParaCarteiraComFiltro(DateSemaforoUtils.STATUS_TODOS, -1L));
    }

    private void configurarFiltrosCarteira() {
        chipGroupCategoria.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipCatVacinas) {
                categoriaCarteira = CAT_VACINAS;
            } else if (id == R.id.chipCatAntiparas) {
                categoriaCarteira = CAT_ANTIPARASITARIOS;
            } else {
                categoriaCarteira = CAT_TODAS;
            }
            carregarListaCarteira();
        });

        chipGroupFiltro.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipAtrasadas) {
                filtroStatusCarteira = DateSemaforoUtils.STATUS_ATRASADA;
            } else if (id == R.id.chipProximas) {
                filtroStatusCarteira = DateSemaforoUtils.STATUS_PROXIMO;
            } else if (id == R.id.chipEmDia) {
                filtroStatusCarteira = DateSemaforoUtils.STATUS_EM_DIA;
            } else if (id == R.id.chipHistorico) {
                filtroStatusCarteira = DateSemaforoUtils.STATUS_HISTORICO;
            } else {
                filtroStatusCarteira = DateSemaforoUtils.STATUS_TODOS;
            }
            carregarListaCarteira();
        });

        chipGroupPets.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (atualizandoChips || checkedIds.isEmpty()) return;
            Chip selecionado = group.findViewById(checkedIds.get(0));
            petIdFiltroCarteira = (selecionado != null && selecionado.getTag() instanceof Long)
                    ? (Long) selecionado.getTag() : -1L;
            carregarListaCarteira();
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
                termoBuscaCarteira = s != null ? s.toString() : "";
                buscaRunnable = MainActivity.this::carregarListaCarteira;
                mainHandler.postDelayed(buscaRunnable, 250);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void configurarAcoesPets() {
        findViewById(R.id.btnNovoPetAba).setOnClickListener(v -> abrirDialogCadastroPet(null));
        findViewById(R.id.btnPerfilEditar).setOnClickListener(v -> {
            Pet pet = buscarPetNoCache(petIdPerfilSelecionado);
            if (pet != null) {
                abrirDialogCadastroPet(pet);
            }
        });
        chipGroupPerfilPets.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (atualizandoChips || checkedIds.isEmpty()) return;
            Chip selecionado = group.findViewById(checkedIds.get(0));
            if (selecionado != null && selecionado.getTag() instanceof Long) {
                petIdPerfilSelecionado = (Long) selecionado.getTag();
                atualizarAbaPets();
            }
        });
        btnPerfilNovaDose.setOnClickListener(v -> abrirCadastroNovaDose(petIdPerfilSelecionado));
        findViewById(R.id.btnPerfilVerCarteira).setOnClickListener(v ->
                irParaCarteiraComFiltro(DateSemaforoUtils.STATUS_TODOS, petIdPerfilSelecionado));
        findViewById(R.id.btnPerfilPassaporte).setOnClickListener(v -> {
            petIdPassaporteSelecionado = petIdPerfilSelecionado;
            bottomNav.setSelectedItemId(R.id.nav_passaporte);
            atualizarAbaPassaporte();
        });
        btnPerfilExcluir.setOnClickListener(v -> {
            Pet pet = buscarPetNoCache(petIdPerfilSelecionado);
            if (pet != null) {
                confirmarExclusaoPetAbaPets(pet);
            }
        });
    }

    private void configurarAcoesPassaporte() {
        chipGroupPassaportePets.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (atualizandoChips || checkedIds.isEmpty()) return;
            Chip selecionado = group.findViewById(checkedIds.get(0));
            if (selecionado != null && selecionado.getTag() instanceof Long) {
                petIdPassaporteSelecionado = (Long) selecionado.getTag();
                atualizarAbaPassaporte();
            }
        });
        btnPassaportePdf.setOnClickListener(v -> {
            if (!dosesPassaporteAtual.isEmpty()) {
                compartilharPdf(dosesPassaporteAtual);
            }
        });
        btnPassaporteTexto.setOnClickListener(v -> {
            if (!dosesPassaporteAtual.isEmpty()) {
                compartilharTexto(dosesPassaporteAtual);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        recarregarTudo();
    }

    private void recarregarTudo() {
        executor.execute(() -> {
            int[] contadores = vacinaDao.contarPorStatus();
            List<Pet> pets = petDao.listarTodos();
            Map<Long, Boolean> aptidaoPorPet = vacinaDao.listarAptidaoCrechePorPet();
            List<VacinaResumo> todasDoses = vacinaDao.listarResumo("", DateSemaforoUtils.STATUS_TODOS, -1L);
            PetFotoUtils.precarregarNoCache(todasDoses);

            List<Pet> petsComDoses = new ArrayList<>();
            for (Pet pet : pets) {
                if (vacinaDao.contarPorPet(pet.getId()) > 0) {
                    petsComDoses.add(pet);
                }
            }

            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                todosPetsCache.clear();
                todosPetsCache.addAll(pets);

                tvCountEmDia.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_EM_DIA]));
                tvCountProximo.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_PROXIMO]));
                tvCountAtrasada.setText(String.valueOf(contadores[DateSemaforoUtils.STATUS_ATRASADA]));

                renderizarInicioPets(pets, aptidaoPorPet);
                renderizarInicioProximosReforcos(todasDoses);
                atualizarChipsCarteiraPets(petsComDoses);
                carregarListaCarteira();
                atualizarChipsPerfilEPassaporte(pets);
                atualizarAbaPets();
                atualizarAbaPassaporte();
            });
        });
    }

    private void renderizarInicioPets(List<Pet> pets, Map<Long, Boolean> aptidaoPorPet) {
        llInicioPets.removeAllViews();
        if (pets.isEmpty()) {
            tvInicioSemPets.setVisibility(View.VISIBLE);
            return;
        }
        tvInicioSemPets.setVisibility(View.GONE);
        float density = getResources().getDisplayMetrics().density;

        for (Pet pet : pets) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Math.round(188 * density), ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Math.round(10 * density);
            card.setLayoutParams(lp);
            card.setRadius(16 * density);
            card.setCardBackgroundColor(getColor(R.color.vet_surface));
            card.setStrokeColor(getColor(R.color.vet_border_subtle));
            card.setStrokeWidth(Math.round(1 * density));
            card.setCardElevation(density);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(12 * density);
            box.setPadding(pad, pad, pad, pad);

            LinearLayout topo = new LinearLayout(this);
            topo.setOrientation(LinearLayout.HORIZONTAL);
            topo.setGravity(Gravity.CENTER_VERTICAL);

            ShapeableImageView foto = new ShapeableImageView(this);
            int fotoPx = Math.round(42 * density);
            foto.setLayoutParams(new LinearLayout.LayoutParams(fotoPx, fotoPx));
            foto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            foto.setShapeAppearanceModel(ShapeAppearanceModel.builder(this, R.style.CircleImageView, 0).build());
            PetFotoUtils.carregarFoto(foto, pet.getFotoPath());
            topo.addView(foto);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            infoLp.leftMargin = Math.round(10 * density);
            info.setLayoutParams(infoLp);

            TextView tvNome = new TextView(this);
            tvNome.setText(pet.getNome());
            tvNome.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            tvNome.setTextColor(getColor(R.color.vet_text_primary));
            tvNome.setTypeface(null, android.graphics.Typeface.BOLD);
            tvNome.setMaxLines(1);
            info.addView(tvNome);

            TextView tvSub = new TextView(this);
            String sub = pet.getEspecieRaca() != null ? pet.getEspecieRaca() : "";
            if (pet.getPesoKg() != null && pet.getPesoKg() > 0) {
                sub += " • " + String.format(new Locale("pt", "BR"), "%.1f kg", pet.getPesoKg());
            }
            tvSub.setText(sub);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvSub.setTextColor(getColor(R.color.vet_text_secondary));
            tvSub.setMaxLines(1);
            info.addView(tvSub);

            topo.addView(info);
            box.addView(topo);

            boolean apto = Boolean.TRUE.equals(aptidaoPorPet.get(pet.getId()));
            TextView badge = new TextView(this);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = Math.round(10 * density);
            badge.setLayoutParams(bLp);
            badge.setPadding(Math.round(10 * density), Math.round(4 * density), Math.round(10 * density), Math.round(4 * density));
            badge.setText(apto ? R.string.selo_creche_apto : R.string.selo_creche_pendente);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            badge.setTextColor(apto ? getColor(R.color.status_ok) : getColor(R.color.status_warn));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(99 * density);
            bg.setColor(apto ? getColor(R.color.status_ok_bg) : getColor(R.color.status_warn_bg));
            badge.setBackground(bg);
            box.addView(badge);

            card.addView(box);
            card.setOnClickListener(v -> {
                petIdPerfilSelecionado = pet.getId();
                bottomNav.setSelectedItemId(R.id.nav_pets);
                atualizarAbaPets();
            });
            llInicioPets.addView(card);
        }
    }

    private void renderizarInicioProximosReforcos(List<VacinaResumo> todasDoses) {
        llInicioProximosReforcos.removeAllViews();
        if (todasDoses == null || todasDoses.isEmpty()) {
            cardInicioSemReforcos.setVisibility(View.VISIBLE);
            return;
        }
        cardInicioSemReforcos.setVisibility(View.GONE);
        float density = getResources().getDisplayMetrics().density;
        int limite = Math.min(3, todasDoses.size());

        for (int i = 0; i < limite; i++) {
            VacinaResumo dose = todasDoses.get(i);
            int status = DateSemaforoUtils.classificarSemaforo(dose.getDataReforcoIso());

            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(10 * density);
            card.setLayoutParams(lp);
            card.setRadius(16 * density);
            card.setCardBackgroundColor(getColor(R.color.vet_surface));
            card.setStrokeColor(getColor(R.color.vet_border_subtle));
            card.setStrokeWidth(Math.round(1 * density));
            card.setCardElevation(density);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(14 * density);
            box.setPadding(pad, pad, pad, pad);

            LinearLayout linhaTopo = new LinearLayout(this);
            linhaTopo.setOrientation(LinearLayout.HORIZONTAL);
            linhaTopo.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout titulos = new LinearLayout(this);
            titulos.setOrientation(LinearLayout.VERTICAL);
            titulos.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvVacina = new TextView(this);
            tvVacina.setText(dose.getNomeVacina());
            tvVacina.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            tvVacina.setTextColor(getColor(R.color.vet_text_primary));
            tvVacina.setTypeface(null, android.graphics.Typeface.BOLD);
            titulos.addView(tvVacina);

            TextView tvSub = new TextView(this);
            String lote = dose.getLoteClinica() != null && !dose.getLoteClinica().trim().isEmpty()
                    ? " • " + dose.getLoteClinica().trim() : "";
            tvSub.setText(dose.getNomePet() + lote);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvSub.setTextColor(getColor(R.color.vet_text_secondary));
            titulos.addView(tvSub);

            linhaTopo.addView(titulos);

            TextView badge = new TextView(this);
            badge.setPadding(Math.round(10 * density), Math.round(4 * density), Math.round(10 * density), Math.round(4 * density));
            badge.setText(DateSemaforoUtils.rotuloStatus(status));
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            badge.setTextColor(corTextoStatus(status));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(99 * density);
            bg.setColor(corFundoStatus(status));
            badge.setBackground(bg);
            linhaTopo.addView(badge);

            box.addView(linhaTopo);

            View div = new View(this);
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(1 * density));
            divLp.topMargin = Math.round(10 * density);
            divLp.bottomMargin = Math.round(10 * density);
            div.setLayoutParams(divLp);
            div.setBackgroundColor(getColor(R.color.vet_surface_low));
            box.addView(div);

            LinearLayout linhaBase = new LinearLayout(this);
            linhaBase.setOrientation(LinearLayout.HORIZONTAL);
            linhaBase.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvData = new TextView(this);
            tvData.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tvData.setText("Reforço: " + DateSemaforoUtils.isoParaBr(dose.getDataReforcoIso()));
            tvData.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvData.setTextColor(getColor(R.color.vet_text_primary));
            tvData.setFontFeatureSettings("tnum");
            linhaBase.addView(tvData);

            MaterialButton btnRenovar = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonTonalStyle);
            btnRenovar.setText(R.string.btn_renovar_hoje);
            btnRenovar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            btnRenovar.setCornerRadius(Math.round(18 * density));
            btnRenovar.setInsetTop(0);
            btnRenovar.setInsetBottom(0);
            btnRenovar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.vet_primary_light)));
            btnRenovar.setTextColor(getColor(R.color.vet_on_primary_light));
            btnRenovar.setOnClickListener(v -> onRenovarHoje(dose));
            linhaBase.addView(btnRenovar);

            box.addView(linhaBase);
            card.addView(box);
            llInicioProximosReforcos.addView(card);
        }
    }

    private void irParaCarteiraComFiltro(int statusFiltro, long petId) {
        filtroStatusCarteira = statusFiltro;
        petIdFiltroCarteira = petId;
        marcarChipStatusCarteira(statusFiltro);
        selecionarChipPorPetId(chipGroupPets, petId);
        bottomNav.setSelectedItemId(R.id.nav_carteira);
        carregarListaCarteira();
    }

    private void marcarChipStatusCarteira(int status) {
        if (status == DateSemaforoUtils.STATUS_ATRASADA) {
            chipGroupFiltro.check(R.id.chipAtrasadas);
        } else if (status == DateSemaforoUtils.STATUS_PROXIMO) {
            chipGroupFiltro.check(R.id.chipProximas);
        } else if (status == DateSemaforoUtils.STATUS_EM_DIA) {
            chipGroupFiltro.check(R.id.chipEmDia);
        } else if (status == DateSemaforoUtils.STATUS_HISTORICO) {
            chipGroupFiltro.check(R.id.chipHistorico);
        } else {
            chipGroupFiltro.check(R.id.chipTodas);
        }
    }

    private void atualizarChipsCarteiraPets(List<Pet> petsComDoses) {
        if (petsComDoses == null || petsComDoses.size() < 2) {
            scrollPets.setVisibility(View.GONE);
            if (petsComDoses == null || petsComDoses.isEmpty()) {
                petIdFiltroCarteira = -1L;
            }
            return;
        }
        scrollPets.setVisibility(View.VISIBLE);
        atualizandoChips = true;
        chipGroupPets.removeAllViews();
        Chip chipTodos = criarChipFiltro("Todos os pets", -1L);
        chipGroupPets.addView(chipTodos);

        int idMarcar = chipTodos.getId();
        boolean existe = false;
        for (Pet p : petsComDoses) {
            Chip c = criarChipFiltro(p.getNome(), p.getId());
            chipGroupPets.addView(c);
            if (p.getId() == petIdFiltroCarteira) {
                idMarcar = c.getId();
                existe = true;
            }
        }
        if (!existe) petIdFiltroCarteira = -1L;
        chipGroupPets.check(idMarcar);
        atualizandoChips = false;
    }

    private void atualizarChipsPerfilEPassaporte(List<Pet> pets) {
        atualizandoChips = true;
        chipGroupPerfilPets.removeAllViews();
        chipGroupPassaportePets.removeAllViews();

        if (!pets.isEmpty()) {
            if (buscarPetNoCache(petIdPerfilSelecionado) == null) {
                petIdPerfilSelecionado = pets.get(0).getId();
            }
            if (buscarPetNoCache(petIdPassaporteSelecionado) == null) {
                petIdPassaporteSelecionado = pets.get(0).getId();
            }

            int idPerfil = -1;
            int idPassaporte = -1;
            for (Pet p : pets) {
                Chip c1 = criarChipFiltro(p.getNome(), p.getId());
                chipGroupPerfilPets.addView(c1);
                if (p.getId() == petIdPerfilSelecionado) idPerfil = c1.getId();

                Chip c2 = criarChipFiltro(p.getNome(), p.getId());
                chipGroupPassaportePets.addView(c2);
                if (p.getId() == petIdPassaporteSelecionado) idPassaporte = c2.getId();
            }
            if (idPerfil != -1) chipGroupPerfilPets.check(idPerfil);
            if (idPassaporte != -1) chipGroupPassaportePets.check(idPassaporte);
        }
        atualizandoChips = false;
    }

    private Chip criarChipFiltro(String texto, long petIdTag) {
        Chip chip = new Chip(this);
        ChipDrawable drawable = ChipDrawable.createFromAttributes(
                this, null, 0, com.google.android.material.R.style.Widget_Material3_Chip_Filter);
        chip.setChipDrawable(drawable);
        chip.setId(View.generateViewId());
        chip.setText(texto);
        chip.setTag(petIdTag);
        return chip;
    }

    private void carregarListaCarteira() {
        final String termo = termoBuscaCarteira;
        final int filtro = filtroStatusCarteira;
        final long petId = petIdFiltroCarteira;
        final int cat = categoriaCarteira;

        executor.execute(() -> {
            List<VacinaResumo> bruta = vacinaDao.listarResumo(termo, filtro, petId);
            List<VacinaResumo> filtrada = new ArrayList<>();
            for (VacinaResumo item : bruta) {
                boolean antiparas = isAntiparasitario(item.getNomeVacina());
                if (cat == CAT_VACINAS && antiparas) continue;
                if (cat == CAT_ANTIPARASITARIOS && !antiparas) continue;
                filtrada.add(item);
            }
            Map<Long, Boolean> aptidaoPorPet = vacinaDao.listarAptidaoCrechePorPet();
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                carteiraAdapter.atualizarLista(filtrada, aptidaoPorPet);
                boolean vazia = filtrada.isEmpty();
                rvVacinas.setVisibility(vazia ? View.GONE : View.VISIBLE);
                tvEstadoVazio.setVisibility(vazia ? View.VISIBLE : View.GONE);
                if (vazia) {
                    tvEstadoVazio.setText(filtro == DateSemaforoUtils.STATUS_HISTORICO
                            ? "Nenhuma dose renovada no histórico ainda."
                            : getString(R.string.carteira_vazia));
                }
            });
        });
    }

    private void selecionarChipPorPetId(ChipGroup group, long petId) {
        if (group == null || group.getChildCount() == 0) return;
        atualizandoChips = true;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof Chip && child.getTag() instanceof Long && (Long) child.getTag() == petId) {
                group.check(child.getId());
                break;
            }
        }
        atualizandoChips = false;
    }

    private void atualizarAbaPets() {
        selecionarChipPorPetId(chipGroupPerfilPets, petIdPerfilSelecionado);
        Pet pet = buscarPetNoCache(petIdPerfilSelecionado);
        if (pet == null) {
            cardPerfilPetSelecionado.setVisibility(View.GONE);
            btnPerfilNovaDose.setVisibility(View.GONE);
            llPerfilAcoesSecundarias.setVisibility(View.GONE);
            btnPerfilExcluir.setVisibility(View.GONE);
            tvPerfilSemPets.setVisibility(View.VISIBLE);
            return;
        }
        cardPerfilPetSelecionado.setVisibility(View.VISIBLE);
        btnPerfilNovaDose.setVisibility(View.VISIBLE);
        llPerfilAcoesSecundarias.setVisibility(View.VISIBLE);
        btnPerfilExcluir.setVisibility(View.VISIBLE);
        tvPerfilSemPets.setVisibility(View.GONE);

        PetFotoUtils.carregarFoto(ivPerfilFoto, pet.getFotoPath());
        tvPerfilNome.setText(pet.getNome());
        tvPerfilEspecie.setText(pet.getEspecieRaca());
        tvPerfilPeso.setText(pet.getPesoKg() != null && pet.getPesoKg() > 0
                ? String.format(new Locale("pt", "BR"), "%.1f kg", pet.getPesoKg())
                : "Não informado");
        tvPerfilChip.setText(pet.getCodigoChip() != null && !pet.getCodigoChip().trim().isEmpty()
                ? pet.getCodigoChip().trim()
                : "Não informado");
        btnPerfilNovaDose.setText("+ Registrar dose para " + pet.getNome());

        executor.execute(() -> {
            List<VacinaResumo> doses = vacinaDao.listarAtivasPorPet(pet.getId());
            boolean apto = !doses.isEmpty() && DateSemaforoUtils.isAptoCrecheHotel(doses);
            String diagnostico = DateSemaforoUtils.diagnosticoCrecheHotel(doses);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                tvPerfilCreche.setText(apto ? R.string.selo_creche_apto : R.string.selo_creche_pendente);
                tvPerfilCreche.setTextColor(apto ? getColor(R.color.status_ok) : getColor(R.color.status_warn));
                GradientDrawable bg = (GradientDrawable) tvPerfilCreche.getBackground().mutate();
                bg.setColor(apto ? getColor(R.color.status_ok_bg) : getColor(R.color.status_warn_bg));
                tvPerfilCrecheDetalhe.setText(diagnostico);
            });
        });
    }

    private void atualizarAbaPassaporte() {
        selecionarChipPorPetId(chipGroupPassaportePets, petIdPassaporteSelecionado);
        Pet pet = buscarPetNoCache(petIdPassaporteSelecionado);
        if (pet == null) {
            cardPassaportePreview.setVisibility(View.GONE);
            btnPassaportePdf.setVisibility(View.GONE);
            btnPassaporteTexto.setVisibility(View.GONE);
            tvPassaporteVazio.setVisibility(View.VISIBLE);
            return;
        }
        executor.execute(() -> {
            List<VacinaResumo> doses = vacinaDao.listarPorPet(pet.getId());
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                dosesPassaporteAtual.clear();
                dosesPassaporteAtual.addAll(doses);

                if (doses.isEmpty()) {
                    cardPassaportePreview.setVisibility(View.GONE);
                    btnPassaportePdf.setVisibility(View.GONE);
                    btnPassaporteTexto.setVisibility(View.GONE);
                    tvPassaporteVazio.setVisibility(View.VISIBLE);
                    return;
                }

                cardPassaportePreview.setVisibility(View.VISIBLE);
                btnPassaportePdf.setVisibility(View.VISIBLE);
                btnPassaporteTexto.setVisibility(View.VISIBLE);
                tvPassaporteVazio.setVisibility(View.GONE);

                tvPassaporteNome.setText(pet.getNome());
                PetFotoUtils.carregarFoto(ivPassaporteFoto, pet.getFotoPath());
                tvPassaporteEspecie.setText(pet.getEspecieRaca());
                tvPassaportePeso.setText(pet.getPesoKg() != null && pet.getPesoKg() > 0
                        ? String.format(new Locale("pt", "BR"), "%.1f kg", pet.getPesoKg())
                        : "Não informado");
                tvPassaporteDataEmissao.setText(DateSemaforoUtils.hojeBr());

                boolean apto = DateSemaforoUtils.isAptoCrecheHotel(doses);
                String diagnostico = DateSemaforoUtils.diagnosticoCrecheHotel(doses);
                GradientDrawable bgCreche = (GradientDrawable) llPassaporteCreche.getBackground().mutate();
                bgCreche.setColor(apto ? getColor(R.color.status_ok_bg) : getColor(R.color.status_warn_bg));
                ivPassaporteCrecheIcon.setImageResource(apto ? R.drawable.ic_status_ok : R.drawable.ic_status_warn);
                ivPassaporteCrecheIcon.setColorFilter(apto ? getColor(R.color.status_ok) : getColor(R.color.status_warn));
                tvPassaporteCrecheTitulo.setText(apto
                        ? "Status Creche / Hotel: APTO"
                        : "Status Creche / Hotel: PENDENTE");
                tvPassaporteCrecheTitulo.setTextColor(apto ? getColor(R.color.status_ok) : getColor(R.color.status_warn));
                tvPassaporteCrecheSubtitulo.setText(diagnostico);
                tvPassaporteCrecheSubtitulo.setTextColor(apto ? getColor(R.color.status_ok) : getColor(R.color.status_warn));

                llPassaporteDoses.removeAllViews();
                float density = getResources().getDisplayMetrics().density;
                for (VacinaResumo dose : doses) {
                    int status = DateSemaforoUtils.classificarSemaforo(dose.getDataReforcoIso());
                    LinearLayout item = new LinearLayout(this);
                    item.setOrientation(LinearLayout.VERTICAL);
                    int pad = Math.round(10 * density);
                    item.setPadding(pad, pad, pad, pad);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = Math.round(8 * density);
                    item.setLayoutParams(lp);
                    GradientDrawable itemBg = new GradientDrawable();
                    itemBg.setCornerRadius(12 * density);
                    itemBg.setStroke(Math.round(1 * density), getColor(R.color.vet_border_subtle));
                    itemBg.setColor(getColor(R.color.vet_surface));
                    item.setBackground(itemBg);

                    LinearLayout topo = new LinearLayout(this);
                    topo.setOrientation(LinearLayout.HORIZONTAL);
                    topo.setGravity(Gravity.CENTER_VERTICAL);

                    TextView tvV = new TextView(this);
                    tvV.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    tvV.setText(dose.getNomeVacina());
                    tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                    tvV.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvV.setTextColor(getColor(R.color.vet_text_primary));
                    topo.addView(tvV);

                    TextView tvS = new TextView(this);
                    tvS.setText(DateSemaforoUtils.rotuloStatus(status));
                    tvS.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                    tvS.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvS.setTextColor(corTextoStatus(status));
                    tvS.setPadding(Math.round(8 * density), Math.round(3 * density), Math.round(8 * density), Math.round(3 * density));
                    GradientDrawable sBg = new GradientDrawable();
                    sBg.setCornerRadius(99 * density);
                    sBg.setColor(corFundoStatus(status));
                    tvS.setBackground(sBg);
                    topo.addView(tvS);
                    item.addView(topo);

                    TextView tvD = new TextView(this);
                    tvD.setText("Aplicada: " + DateSemaforoUtils.isoParaBr(dose.getDataAplicacaoIso())
                            + "  •  Reforço: " + DateSemaforoUtils.isoParaBr(dose.getDataReforcoIso()));
                    tvD.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    tvD.setTextColor(getColor(R.color.vet_text_secondary));
                    tvD.setFontFeatureSettings("tnum");
                    LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    dLp.topMargin = Math.round(4 * density);
                    tvD.setLayoutParams(dLp);
                    item.addView(tvD);

                    llPassaporteDoses.addView(item);
                }
            });
        });
    }

    private void abrirDialogCadastroPet(Pet petEdicao) {
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(18 * density);
        fotosTempDialog.clear();
        final String fotoOriginal = (petEdicao != null && petEdicao.getFotoPath() != null)
                ? petEdicao.getFotoPath() : "";
        fotoPathDialogAtual = fotoOriginal;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad / 2, pad, 0);

        LinearLayout fotoRow = new LinearLayout(this);
        fotoRow.setOrientation(LinearLayout.HORIZONTAL);
        fotoRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams fotoRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fotoRowLp.bottomMargin = Math.round(12 * density);
        fotoRow.setLayoutParams(fotoRowLp);

        ShapeableImageView ivFoto = new ShapeableImageView(this);
        int fotoSize = Math.round(58 * density);
        ivFoto.setLayoutParams(new LinearLayout.LayoutParams(fotoSize, fotoSize));
        ivFoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ivFoto.setShapeAppearanceModel(ShapeAppearanceModel.builder(this, R.style.CircleImageView, 0).build());
        PetFotoUtils.carregarFoto(ivFoto, fotoPathDialogAtual);
        ivFotoDialogAtual = ivFoto;
        fotoRow.addView(ivFoto);

        MaterialButton btnFoto = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnFoto.setText(fotoPathDialogAtual.isEmpty() ? "Adicionar foto" : "Alterar foto");
        LinearLayout.LayoutParams btnFotoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnFotoLp.leftMargin = Math.round(12 * density);
        btnFoto.setLayoutParams(btnFotoLp);
        btnFoto.setOnClickListener(v -> seletorFotoPetDialogLauncher.launch(new String[]{"image/*"}));
        fotoRow.addView(btnFoto);
        layout.addView(fotoRow);

        TextInputLayout tilNome = criarCampoMaterial(layout, "Nome do pet *");
        TextInputEditText etNome = (TextInputEditText) tilNome.getEditText();
        etNome.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        if (petEdicao != null) etNome.setText(petEdicao.getNome());

        TextInputLayout tilEspecie = criarCampoMaterial(layout, "Espécie e raça * (ex.: Gata - SRD)");
        TextInputEditText etEspecie = (TextInputEditText) tilEspecie.getEditText();
        etEspecie.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (petEdicao != null) etEspecie.setText(petEdicao.getEspecieRaca());

        TextInputLayout tilChip = criarCampoMaterial(layout, "Microchip / código (opcional)");
        TextInputEditText etChip = (TextInputEditText) tilChip.getEditText();
        if (petEdicao != null && petEdicao.getCodigoChip() != null) etChip.setText(petEdicao.getCodigoChip());

        TextInputLayout tilPeso = criarCampoMaterial(layout, "Peso kg (opcional)");
        TextInputEditText etPeso = (TextInputEditText) tilPeso.getEditText();
        etPeso.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (petEdicao != null && petEdicao.getPesoKg() != null && petEdicao.getPesoKg() > 0) {
            etPeso.setText(String.format(Locale.US, "%.1f", petEdicao.getPesoKg()).replace(".0", ""));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(petEdicao != null ? "Editar Pet" : "Novo Pet")
                .setView(layout)
                .setPositiveButton("Salvar", null)
                .setNegativeButton("Cancelar", (d, w) -> limparFotosTempDialog(fotoOriginal))
                .create();

        dialog.setOnDismissListener(d -> ivFotoDialogAtual = null);
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            tilNome.setError(null);
            tilEspecie.setError(null);
            tilPeso.setError(null);

            String nome = etNome.getText() != null ? etNome.getText().toString().trim() : "";
            String especie = etEspecie.getText() != null ? etEspecie.getText().toString().trim() : "";
            String chip = etChip.getText() != null ? etChip.getText().toString().trim() : "";
            String pesoTxt = etPeso.getText() != null ? etPeso.getText().toString().trim() : "";

            if (nome.isEmpty()) {
                tilNome.setError("Informe o nome do pet");
                etNome.requestFocus();
                return;
            }
            if (especie.isEmpty()) {
                tilEspecie.setError("Informe a espécie e raça");
                etEspecie.requestFocus();
                return;
            }
            Double peso = null;
            if (!pesoTxt.isEmpty()) {
                try {
                    peso = Double.parseDouble(pesoTxt.replace(",", "."));
                    if (peso <= 0 || peso > 250) {
                        tilPeso.setError("Informe um peso válido");
                        etPeso.requestFocus();
                        return;
                    }
                } catch (NumberFormatException e) {
                    tilPeso.setError("Peso inválido");
                    etPeso.requestFocus();
                    return;
                }
            }

            final Double pesoFinal = peso;
            final String fotoFinal = fotoPathDialogAtual;
            v.setEnabled(false);
            executor.execute(() -> {
                if (petEdicao != null) {
                    petDao.atualizarPet(petEdicao.getId(), nome, especie, chip, fotoFinal, pesoFinal);
                    petIdPerfilSelecionado = petEdicao.getId();
                } else {
                    petIdPerfilSelecionado = petDao.buscarOuCriar(nome, especie, chip, fotoFinal, pesoFinal);
                }
                for (String temp : fotosTempDialog) {
                    if (!temp.equals(fotoFinal)) {
                        PetFotoUtils.excluirFotoSeExistir(this, temp);
                    }
                }
                if (!fotoOriginal.isEmpty() && !fotoOriginal.equals(fotoFinal)
                        && petDao.contarReferenciasFoto(fotoOriginal) == 0) {
                    PetFotoUtils.excluirFotoSeExistir(this, fotoOriginal);
                }
                fotosTempDialog.clear();
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    dialog.dismiss();
                    recarregarTudo();
                });
            });
        });
    }

    private TextInputLayout criarCampoMaterial(LinearLayout parent, String hint) {
        float density = getResources().getDisplayMetrics().density;
        TextInputLayout til = new TextInputLayout(
                this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        til.setHint(hint);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(8 * density);
        til.setLayoutParams(lp);
        TextInputEditText et = new TextInputEditText(til.getContext());
        et.setSingleLine(true);
        til.addView(et);
        parent.addView(til);
        return til;
    }

    private void limparFotosTempDialog(String fotoOriginal) {
        for (String temp : fotosTempDialog) {
            if (!temp.equals(fotoOriginal)) {
                PetFotoUtils.excluirFotoSeExistir(this, temp);
            }
        }
        fotosTempDialog.clear();
    }

    private void abrirDialogPreviewFotoPet(Bitmap bitmapInicial) {
        float density = getResources().getDisplayMetrics().density;
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(Math.round(20 * density), Math.round(12 * density), Math.round(20 * density), 0);

        FotoCropView cropView = new FotoCropView(this);
        cropView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(280 * density)));
        cropView.setBitmap(bitmapInicial);
        container.addView(cropView);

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
            }
        });

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Bitmap recortado = cropView.gerarBitmapRecortado(TAMANHO_FOTO_FINAL);
            if (recortado == null) {
                Toast.makeText(this, "Não foi possível recortar a foto.", Toast.LENGTH_SHORT).show();
                return;
            }
            v.setEnabled(false);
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
                        fotosTempDialog.add(caminhoSalvo);
                        fotoPathDialogAtual = caminhoSalvo;
                        if (ivFotoDialogAtual != null) {
                            PetFotoUtils.carregarFoto(ivFotoDialogAtual, fotoPathDialogAtual);
                        }
                        dialog.dismiss();
                    } else {
                        v.setEnabled(true);
                        Toast.makeText(this, "Erro ao salvar a foto.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void confirmarExclusaoPetAbaPets(Pet pet) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir pet")
                .setMessage("Deseja excluir \"" + pet.getNome() + "\" e todas as suas doses registradas?")
                .setPositiveButton("Excluir", (d, w) -> executor.execute(() -> {
                    petDao.excluirPorId(pet.getId());
                    String foto = pet.getFotoPath();
                    if (foto != null && !foto.trim().isEmpty() && petDao.contarReferenciasFoto(foto) == 0) {
                        PetFotoUtils.excluirFotoSeExistir(this, foto);
                    }
                    petIdPerfilSelecionado = -1L;
                    if (petIdPassaporteSelecionado == pet.getId()) {
                        petIdPassaporteSelecionado = -1L;
                    }
                    if (petIdFiltroCarteira == pet.getId()) {
                        petIdFiltroCarteira = -1L;
                    }
                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(this, "Pet excluído.", Toast.LENGTH_SHORT).show();
                        recarregarTudo();
                    });
                }))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirCadastroNovaDose(long petId) {
        Intent intent = new Intent(this, CadastroVacinaActivity.class);
        if (petId > 0) {
            intent.putExtra(CadastroVacinaActivity.EXTRA_PET_ID, petId);
        }
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    private Pet buscarPetNoCache(long id) {
        for (Pet p : todosPetsCache) {
            if (p.getId() == id) return p;
        }
        return null;
    }

    private boolean isAntiparasitario(String nomeVacina) {
        if (nomeVacina == null) return false;
        String lower = nomeVacina.trim().toLowerCase(new Locale("pt", "BR"));
        return lower.contains("antipulga")
                || lower.contains("carrapaticida")
                || lower.contains("vermífugo")
                || lower.contains("vermifugo");
    }

    private int corTextoStatus(int status) {
        if (status == DateSemaforoUtils.STATUS_ATRASADA) return getColor(R.color.status_danger);
        if (status == DateSemaforoUtils.STATUS_PROXIMO) return getColor(R.color.status_warn);
        return getColor(R.color.status_ok);
    }

    private int corFundoStatus(int status) {
        if (status == DateSemaforoUtils.STATUS_ATRASADA) return getColor(R.color.status_danger_bg);
        if (status == DateSemaforoUtils.STATUS_PROXIMO) return getColor(R.color.status_warn_bg);
        return getColor(R.color.status_ok_bg);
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
                    new AlertDialog.Builder(this)
                            .setTitle("Backup restaurado")
                            .setMessage("Doses importadas: " + resultado[0]
                                    + "\nRegistros já existentes (ignorados): " + resultado[1]
                                    + "\n\nObservação: o arquivo .json restaura apenas dados de pets e vacinas (sem fotos).")
                            .setPositiveButton("OK", null)
                            .show();
                    recarregarTudo();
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
    public void onRenovarHoje(VacinaResumo item) {
        String hojeIso = DateSemaforoUtils.hojeIso();
        String[] datasReforco = {
                DateSemaforoUtils.adicionarDiasIso(hojeIso, 30),
                DateSemaforoUtils.adicionarDiasIso(hojeIso, 90),
                DateSemaforoUtils.adicionarMesesIso(hojeIso, 6),
                DateSemaforoUtils.adicionarUmAnoIso(hojeIso)
        };
        String[] opcoes = {
                "30 dias (" + DateSemaforoUtils.isoParaBr(datasReforco[0]) + ")",
                "90 dias (" + DateSemaforoUtils.isoParaBr(datasReforco[1]) + ")",
                "6 meses (" + DateSemaforoUtils.isoParaBr(datasReforco[2]) + ")",
                "1 ano (" + DateSemaforoUtils.isoParaBr(datasReforco[3]) + ")"
        };

        int indiceSugerido = DateSemaforoUtils.indiceIntervaloSugerido(
                item.getDataAplicacaoIso(), item.getDataReforcoIso(), item.getNomeVacina());
        final int[] escolhido = {indiceSugerido};

        new AlertDialog.Builder(this)
                .setTitle("Renovar: " + item.getNomeVacina() + " (" + item.getNomePet() + ")")
                .setSingleChoiceItems(opcoes, indiceSugerido, (dialog, which) -> escolhido[0] = which)
                .setPositiveButton("Renovar hoje", (dialog, which) -> {
                    String reforcoIso = datasReforco[escolhido[0]];
                    executor.execute(() -> {
                        Vacina novaDose = new Vacina();
                        novaDose.setPetId(item.getPetId());
                        novaDose.setNomeVacina(item.getNomeVacina());
                        novaDose.setDataAplicacaoIso(hojeIso);
                        novaDose.setDataReforcoIso(reforcoIso);
                        novaDose.setLoteClinica(item.getLoteClinica());
                        vacinaDao.renovarDose(item.getVacinaId(), novaDose);

                        mainHandler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            Toast.makeText(this, "Dose renovada! Dose anterior movida para o Histórico.", Toast.LENGTH_SHORT).show();
                            recarregarTudo();
                        });
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public void onEditar(VacinaResumo item) {
        Intent intent = new Intent(this, CadastroVacinaActivity.class);
        intent.putExtra(CadastroVacinaActivity.EXTRA_VACINA_ID, item.getVacinaId());
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    @Override
    public void onPassaporte(VacinaResumo item) {
        petIdPassaporteSelecionado = item.getPetId();
        bottomNav.setSelectedItemId(R.id.nav_passaporte);
        atualizarAbaPassaporte();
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
                    Toast.makeText(this, "Erro ao gerar PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
                    int restantes = vacinaDao.contarPorPet(item.getPetId());
                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(this, "Registro excluído.", Toast.LENGTH_SHORT).show();
                        recarregarTudo();
                        if (restantes == 0) {
                            new AlertDialog.Builder(this)
                                    .setTitle("Pet sem registros")
                                    .setMessage("Todas as doses de \"" + item.getNomePet() + "\" foram removidas. Deseja remover também o cadastro e a foto dele?")
                                    .setPositiveButton("Remover pet", (d, w) -> executor.execute(() -> {
                                        petDao.excluirPorId(item.getPetId());
                                        String foto = item.getFotoPath();
                                        if (foto != null && !foto.trim().isEmpty() && petDao.contarReferenciasFoto(foto) == 0) {
                                            PetFotoUtils.excluirFotoSeExistir(this, foto);
                                        }
                                        mainHandler.post(() -> {
                                            if (isFinishing() || isDestroyed()) return;
                                            Toast.makeText(this, "Cadastro do pet removido.", Toast.LENGTH_SHORT).show();
                                            recarregarTudo();
                                        });
                                    }))
                                    .setNegativeButton("Manter pet", null)
                                    .show();
                        }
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
            executor.shutdown();
        }
    }
}