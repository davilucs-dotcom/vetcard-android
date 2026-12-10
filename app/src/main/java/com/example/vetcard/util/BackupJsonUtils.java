package com.example.vetcard.util;

import android.content.Context;
import android.net.Uri;

import com.example.vetcard.data.PetDao;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.Pet;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BackupJsonUtils {

    private BackupJsonUtils() {
    }

    public static int exportarParaUri(Context context, Uri uri, PetDao petDao, VacinaDao vacinaDao)
            throws IOException, JSONException {
        List<Pet> pets = petDao.listarTodos();
        List<VacinaResumo> vacinas = vacinaDao.listarTodasParaBackup();

        JSONObject root = new JSONObject();
        root.put("versao", 2);
        root.put("exportado_em", DateSemaforoUtils.hojeIso());

        JSONArray arrPets = new JSONArray();
        for (Pet pet : pets) {
            JSONObject obj = new JSONObject();
            obj.put("id", pet.getId());
            obj.put("nome", pet.getNome());
            obj.put("especie_raca", pet.getEspecieRaca());
            obj.put("codigo_chip", pet.getCodigoChip() != null ? pet.getCodigoChip() : "");
            if (pet.getPesoKg() != null && pet.getPesoKg() > 0) {
                obj.put("peso_kg", pet.getPesoKg());
            }
            arrPets.put(obj);
        }
        root.put("pets", arrPets);

        JSONArray arrVacinas = new JSONArray();
        for (VacinaResumo v : vacinas) {
            JSONObject obj = new JSONObject();
            obj.put("pet_id", v.getPetId());
            obj.put("nome_vacina", v.getNomeVacina());
            obj.put("data_aplicacao", v.getDataAplicacaoIso());
            obj.put("data_reforco", v.getDataReforcoIso());
            obj.put("lote_clinica", v.getLoteClinica() != null ? v.getLoteClinica() : "");
            obj.put("ativa", v.isAtiva());
            arrVacinas.put(obj);
        }
        root.put("vacinas", arrVacinas);

        try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
            if (os == null) {
                throw new IOException("Não foi possível gravar o arquivo selecionado.");
            }
            os.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            os.flush();
        }
        return vacinas.size();
    }

    public static int[] importarDeUri(Context context, Uri uri, PetDao petDao, VacinaDao vacinaDao)
            throws IOException, JSONException {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Não foi possível abrir o arquivo selecionado.");
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String linha;
                while ((linha = reader.readLine()) != null) {
                    sb.append(linha).append('\n');
                }
            }
        }

        JSONObject root = new JSONObject(sb.toString());
        JSONArray arrPets = root.optJSONArray("pets");
        JSONArray arrVacinas = root.optJSONArray("vacinas");

        final int[] contadores = {0, 0};
        final JSONException[] erroJson = {null};

        vacinaDao.executarEmTransacao(() -> {
            try {
                Map<Long, Long> mapaPetIds = new HashMap<>();
                if (arrPets != null) {
                    for (int i = 0; i < arrPets.length(); i++) {
                        JSONObject p = arrPets.getJSONObject(i);
                        long idAntigo = p.optLong("id", -1L);
                        String nome = p.optString("nome", "").trim();
                        String especieRaca = p.optString("especie_raca", "").trim();
                        String chip = p.optString("codigo_chip", "").trim();
                        Double pesoKg = null;
                        if (p.has("peso_kg") && !p.isNull("peso_kg")) {
                            double valorPeso = p.optDouble("peso_kg", -1.0);
                            if (valorPeso > 0 && valorPeso <= 250) {
                                pesoKg = valorPeso;
                            }
                        }
                        if (!nome.isEmpty() && !especieRaca.isEmpty()) {
                            long novoId = petDao.buscarOuCriar(nome, especieRaca, chip, null, pesoKg);
                            if (idAntigo > 0) {
                                mapaPetIds.put(idAntigo, novoId);
                            }
                        }
                    }
                }

                if (arrVacinas != null) {
                    for (int i = 0; i < arrVacinas.length(); i++) {
                        JSONObject v = arrVacinas.getJSONObject(i);
                        long idPetAntigo = v.optLong("pet_id", -1L);
                        Long novoPetId = mapaPetIds.get(idPetAntigo);
                        String nomeVacina = v.optString("nome_vacina", "").trim();
                        String aplicacao = v.optString("data_aplicacao", "").trim();
                        String reforco = v.optString("data_reforco", "").trim();
                        String lote = v.optString("lote_clinica", "").trim();
                        boolean ativa = v.optBoolean("ativa", true);

                        if (novoPetId == null
                                || nomeVacina.isEmpty()
                                || !DateSemaforoUtils.isDataIsoValida(aplicacao)
                                || !DateSemaforoUtils.isDataIsoValida(reforco)
                                || !DateSemaforoUtils.isReforcoValido(aplicacao, reforco)) {
                            contadores[1]++;
                            continue;
                        }

                        if (vacinaDao.existeDose(novoPetId, nomeVacina, aplicacao, reforco)) {
                            contadores[1]++;
                            continue;
                        }

                        Vacina vacina = new Vacina();
                        vacina.setPetId(novoPetId);
                        vacina.setNomeVacina(nomeVacina);
                        vacina.setDataAplicacaoIso(aplicacao);
                        vacina.setDataReforcoIso(reforco);
                        vacina.setLoteClinica(lote);
                        vacina.setAtiva(ativa);
                        vacinaDao.inserir(vacina);
                        contadores[0]++;
                    }
                }
            } catch (JSONException e) {
                erroJson[0] = e;
            }
        });

        if (erroJson[0] != null) {
            throw erroJson[0];
        }
        return contadores;
    }
}