package com.example.vetcard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.vetcard.data.VetCardContract.PetEntry;
import com.example.vetcard.data.VetCardContract.VacinaEntry;
import com.example.vetcard.model.Vacina;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VacinaDao {

    private final VetCardDbHelper dbHelper;

    public VacinaDao(Context context) {
        this.dbHelper = VetCardDbHelper.getInstance(context);
    }

    public long inserir(Vacina vacina) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = paraContentValues(vacina);
        return db.insertOrThrow(VacinaEntry.TABLE_NAME, null, cv);
    }

    public int atualizar(Vacina vacina) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = paraContentValues(vacina);
        return db.update(
                VacinaEntry.TABLE_NAME,
                cv,
                VacinaEntry.COL_ID + " = ?",
                new String[]{String.valueOf(vacina.getId())}
        );
    }

    public int excluir(long vacinaId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                VacinaEntry.TABLE_NAME,
                VacinaEntry.COL_ID + " = ?",
                new String[]{String.valueOf(vacinaId)}
        );
    }

    public int contarPorPet(long petId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + VacinaEntry.TABLE_NAME +
                " WHERE " + VacinaEntry.COL_PET_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(petId)})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public boolean existeDose(long petId, String nomeVacina, String dataAplicacaoIso, String dataReforcoIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT 1 FROM " + VacinaEntry.TABLE_NAME +
                " WHERE " + VacinaEntry.COL_PET_ID + " = ?" +
                " AND LOWER(" + VacinaEntry.COL_NOME_VACINA + ") = LOWER(?)" +
                " AND " + VacinaEntry.COL_DATA_APLICACAO + " = ?" +
                " AND " + VacinaEntry.COL_DATA_REFORCO + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{
                String.valueOf(petId),
                nomeVacina.trim(),
                dataAplicacaoIso,
                dataReforcoIso
        })) {
            return c.moveToFirst();
        }
    }

    public VacinaResumo buscarPorId(long vacinaId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectJoin() + " WHERE v." + VacinaEntry.COL_ID + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(vacinaId)})) {
            if (c.moveToFirst()) {
                return mapearResumo(c);
            }
        }
        return null;
    }

    public List<VacinaResumo> listarResumo(String termoBusca, int filtroStatus) {
        return listarResumo(termoBusca, filtroStatus, -1L);
    }

    public List<VacinaResumo> listarResumo(String termoBusca, int filtroStatus, long petIdFiltro) {
        List<VacinaResumo> resultado = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        StringBuilder sql = new StringBuilder(baseSelectJoin());
        List<String> args = new ArrayList<>();
        List<String> condicoes = new ArrayList<>();

        if (petIdFiltro > 0) {
            condicoes.add("v." + VacinaEntry.COL_PET_ID + " = ?");
            args.add(String.valueOf(petIdFiltro));
        }

        if (termoBusca != null && !termoBusca.trim().isEmpty()) {
            String like = "%" + termoBusca.trim() + "%";
            condicoes.add("(p." + PetEntry.COL_NOME + " LIKE ? COLLATE NOCASE"
                    + " OR v." + VacinaEntry.COL_NOME_VACINA + " LIKE ? COLLATE NOCASE)");
            args.add(like);
            args.add(like);
        }

        if (!condicoes.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", condicoes));
        }
        sql.append(" ORDER BY v.").append(VacinaEntry.COL_DATA_REFORCO).append(" ASC");

        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                VacinaResumo item = mapearResumo(c);
                if (filtroStatus == DateSemaforoUtils.STATUS_TODOS
                        || DateSemaforoUtils.classificarSemaforo(item.getDataReforcoIso()) == filtroStatus) {
                    resultado.add(item);
                }
            }
        }
        return resultado;
    }

    public List<VacinaResumo> listarPorPet(long petId) {
        List<VacinaResumo> resultado = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectJoin() +
                " WHERE v." + VacinaEntry.COL_PET_ID + " = ?" +
                " ORDER BY v." + VacinaEntry.COL_DATA_REFORCO + " ASC";

        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(petId)})) {
            while (c.moveToNext()) {
                resultado.add(mapearResumo(c));
            }
        }
        return resultado;
    }

    public VacinaResumo buscarProximoReforco() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String hoje = DateSemaforoUtils.hojeIso();

        String sqlProximo = baseSelectJoin() +
                " WHERE v." + VacinaEntry.COL_DATA_REFORCO + " >= ?" +
                " ORDER BY v." + VacinaEntry.COL_DATA_REFORCO + " ASC LIMIT 1";
        try (Cursor c = db.rawQuery(sqlProximo, new String[]{hoje})) {
            if (c.moveToFirst()) {
                return mapearResumo(c);
            }
        }

        String sqlFallback = baseSelectJoin() +
                " ORDER BY v." + VacinaEntry.COL_DATA_REFORCO + " ASC LIMIT 1";
        try (Cursor c = db.rawQuery(sqlFallback, null)) {
            if (c.moveToFirst()) {
                return mapearResumo(c);
            }
        }
        return null;
    }

    public int[] contarPorStatus() {
        int[] contadores = new int[3];
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + VacinaEntry.COL_DATA_REFORCO + " FROM " + VacinaEntry.TABLE_NAME;

        try (Cursor c = db.rawQuery(sql, null)) {
            int idxReforco = c.getColumnIndexOrThrow(VacinaEntry.COL_DATA_REFORCO);
            while (c.moveToNext()) {
                int status = DateSemaforoUtils.classificarSemaforo(c.getString(idxReforco));
                contadores[status]++;
            }
        }
        return contadores;
    }

    public Map<Long, Boolean> listarAptidaoCrechePorPet() {
        Map<Long, List<VacinaResumo>> dosesPorPet = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + VacinaEntry.COL_PET_ID + ", " +
                VacinaEntry.COL_NOME_VACINA + ", " +
                VacinaEntry.COL_DATA_REFORCO +
                " FROM " + VacinaEntry.TABLE_NAME;

        try (Cursor c = db.rawQuery(sql, null)) {
            int idxPetId = c.getColumnIndexOrThrow(VacinaEntry.COL_PET_ID);
            int idxNome = c.getColumnIndexOrThrow(VacinaEntry.COL_NOME_VACINA);
            int idxReforco = c.getColumnIndexOrThrow(VacinaEntry.COL_DATA_REFORCO);
            while (c.moveToNext()) {
                long petId = c.getLong(idxPetId);
                VacinaResumo resumo = new VacinaResumo();
                resumo.setPetId(petId);
                resumo.setNomeVacina(c.getString(idxNome));
                resumo.setDataReforcoIso(c.getString(idxReforco));

                List<VacinaResumo> lista = dosesPorPet.get(petId);
                if (lista == null) {
                    lista = new ArrayList<>();
                    dosesPorPet.put(petId, lista);
                }
                lista.add(resumo);
            }
        }

        Map<Long, Boolean> aptidao = new HashMap<>();
        for (Map.Entry<Long, List<VacinaResumo>> entry : dosesPorPet.entrySet()) {
            aptidao.put(entry.getKey(), DateSemaforoUtils.isAptoCrecheHotel(entry.getValue()));
        }
        return aptidao;
    }

    private ContentValues paraContentValues(Vacina v) {
        ContentValues cv = new ContentValues();
        cv.put(VacinaEntry.COL_PET_ID, v.getPetId());
        cv.put(VacinaEntry.COL_NOME_VACINA, v.getNomeVacina().trim());
        cv.put(VacinaEntry.COL_DATA_APLICACAO, v.getDataAplicacaoIso());
        cv.put(VacinaEntry.COL_DATA_REFORCO, v.getDataReforcoIso());
        if (v.getLoteClinica() != null && !v.getLoteClinica().trim().isEmpty()) {
            cv.put(VacinaEntry.COL_LOTE_CLINICA, v.getLoteClinica().trim());
        } else {
            cv.putNull(VacinaEntry.COL_LOTE_CLINICA);
        }
        return cv;
    }

    private String baseSelectJoin() {
        return "SELECT v." + VacinaEntry.COL_ID + " AS vacina_id, " +
                "v." + VacinaEntry.COL_PET_ID + " AS pet_id, " +
                "p." + PetEntry.COL_NOME + " AS nome_pet, " +
                "p." + PetEntry.COL_ESPECIE_RACA + " AS especie_raca, " +
                "p." + PetEntry.COL_CODIGO_CHIP + " AS codigo_chip, " +
                "p." + PetEntry.COL_FOTO_PATH + " AS foto_path, " +
                "p." + PetEntry.COL_PESO_KG + " AS peso_kg, " +
                "v." + VacinaEntry.COL_NOME_VACINA + " AS nome_vacina, " +
                "v." + VacinaEntry.COL_DATA_APLICACAO + " AS data_aplicacao, " +
                "v." + VacinaEntry.COL_DATA_REFORCO + " AS data_reforco, " +
                "v." + VacinaEntry.COL_LOTE_CLINICA + " AS lote_clinica " +
                "FROM " + VacinaEntry.TABLE_NAME + " v " +
                "INNER JOIN " + PetEntry.TABLE_NAME + " p ON v." + VacinaEntry.COL_PET_ID + " = p." + PetEntry.COL_ID;
    }

    private VacinaResumo mapearResumo(Cursor c) {
        VacinaResumo r = new VacinaResumo();
        r.setVacinaId(c.getLong(c.getColumnIndexOrThrow("vacina_id")));
        r.setPetId(c.getLong(c.getColumnIndexOrThrow("pet_id")));
        r.setNomePet(c.getString(c.getColumnIndexOrThrow("nome_pet")));
        r.setEspecieRaca(c.getString(c.getColumnIndexOrThrow("especie_raca")));
        r.setCodigoChip(c.getString(c.getColumnIndexOrThrow("codigo_chip")));
        int idxFoto = c.getColumnIndex("foto_path");
        if (idxFoto != -1) {
            r.setFotoPath(c.getString(idxFoto));
        }
        int idxPeso = c.getColumnIndex("peso_kg");
        if (idxPeso != -1 && !c.isNull(idxPeso)) {
            r.setPesoKg(c.getDouble(idxPeso));
        }
        r.setNomeVacina(c.getString(c.getColumnIndexOrThrow("nome_vacina")));
        r.setDataAplicacaoIso(c.getString(c.getColumnIndexOrThrow("data_aplicacao")));
        r.setDataReforcoIso(c.getString(c.getColumnIndexOrThrow("data_reforco")));
        r.setLoteClinica(c.getString(c.getColumnIndexOrThrow("lote_clinica")));
        return r;
    }
}