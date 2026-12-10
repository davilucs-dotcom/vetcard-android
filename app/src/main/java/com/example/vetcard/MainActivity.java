package com.example.vetcard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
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
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Pet;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.ui.CadastroVacinaActivity;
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

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements VacinaAdapter.OnVacinaActionListener {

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
    private ListView lvVacinas;
    private TextView tvEstadoVazio;

    // Aba Pets
    private ChipGroup chipGroupPerfilPets;
    private View cardPerfilPetSelecionado;
    private ShapeableImageView ivPerfilFoto;
    private TextView tvPerfilNome;
    private TextView tvPerfilEspecie;
    private TextView tvPerfilCreche;
    private TextView tvPerfilPeso;
    private TextView tvPerfilChip;
    private MaterialButton btnPerfilNovaDose;
    private View llPerfilAcoesSecundarias;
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
        lvVacinas = findViewById(R.id.lvVacinas);
        tvEstadoVazio = findViewById(R.id.tvEstadoVazio);
        carteiraAdapter = new VacinaAdapter(this, this);
        lvVacinas.setAdapter(carteiraAdapter);

        chipGroupPerfilPets = findViewById(R.id.chipGroupPerfilPets);
        cardPerfilPetSelecionado = findViewById(R.id.cardPerfilPetSelecionado);
        ivPerfilFoto = findViewById(R.id.ivPerfilFoto);
        tvPerfilNome = findViewById(R.id.tvPerfilNome);
        tvPerfilEspecie = findViewById(R.id.tvPerfilEspecie);
        tvPerfilCreche = findViewById(R.id.tvPerfilCreche);
        tvPerfilPeso = findViewById(R.id.tvPerfilPeso);
        tvPerfilChip = findViewById(R.id.tvPerfilChip);
        btnPerfilNovaDose = findViewById(R.id.btnPerfilNovaDose);
        llPerfilAcoesSecundarias = findViewById(R.id.llPerfilAcoesSecundarias);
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
            btnRenovar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.vet